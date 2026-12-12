package de.logoapp.game.silbentrommel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.Phrases
import de.logoapp.core.game.RoundResult
import de.logoapp.core.model.Item
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Feedback { NONE, CORRECT, RETRY }

data class SilbenState(
    val item: Item? = null,
    /** How often the child has drummed in this attempt. */
    val beats: Int = 0,
    /** During the demonstration: index of the syllable being spoken, else -1. */
    val highlighted: Int = -1,
    /** True while the demonstration shows all syllables (dots instead of beats). */
    val showSyllables: Boolean = false,
    val feedback: Feedback = Feedback.NONE,
    val busy: Boolean = true,
    val stars: Int = 0,
    val totalRounds: Int = 0,
    val finished: Boolean = false,
)

class SilbenTrommelViewModel(private val session: GameSession) : ViewModel() {

    private val words = SilbenLogic.plan(session.content.pack.itemsOf(session.wordSet), session.rounds, session.practice)
    private val speaker = session.speaker

    private val _state = MutableStateFlow(SilbenState(totalRounds = words.size))
    val state: StateFlow<SilbenState> = _state.asStateFlow()

    val results = mutableListOf<RoundResult>()
    private var index = 0
    private var attempts = 0
    private var job: Job? = null
    private var evaluation: Job? = null

    init {
        launchStep {
            speaker.say("Silben-Trommel! Ich sage ein Wort. Trommle für jede Silbe einmal.")
            startRound()
        }
    }

    private fun launchStep(block: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            block()
            _state.update { it.copy(busy = false) }
        }
    }

    private suspend fun startRound() {
        attempts = 0
        _state.update {
            it.copy(item = words[index], beats = 0, highlighted = -1, showSyllables = false, feedback = Feedback.NONE)
        }
        delay(400)
        speaker.say(words[index].word)
    }

    fun repeat() {
        val item = _state.value.item ?: return
        if (_state.value.busy) return
        evaluation?.cancel()
        _state.update { it.copy(beats = 0) }
        launchStep { speaker.say(item.word) }
    }

    /** The child hit the drum. The attempt is judged once the child has stopped drumming for a moment. */
    fun beat() {
        val s = _state.value
        if (s.busy || s.finished || s.item == null) return
        _state.update { it.copy(beats = (it.beats + 1).coerceAtMost(MAX_BEATS)) }
        evaluation?.cancel()
        evaluation = viewModelScope.launch {
            delay(PAUSE_BEFORE_EVALUATION_MS)
            launchStep { evaluate() }
        }
    }

    private suspend fun evaluate() {
        val item = _state.value.item ?: return
        attempts++
        val beats = _state.value.beats
        if (beats == item.syllableCount) {
            _state.update { it.copy(feedback = Feedback.CORRECT) }
            results += RoundResult(item.id, attempts, solved = true)
            _state.update { it.copy(stars = it.stars + 1) }
            speaker.say(Phrases.praise())
            demonstrate(item)
            speaker.say(syllableCountPhrase(item.syllableCount))
            delay(500)
            next()
        } else if (attempts < 2) {
            _state.update { it.copy(feedback = Feedback.RETRY) }
            speaker.say("${Phrases.encourage()} Hör mal:")
            demonstrate(item)
            speaker.say("Jetzt du!")
            _state.update { it.copy(beats = 0, showSyllables = false, highlighted = -1, feedback = Feedback.NONE) }
        } else {
            _state.update { it.copy(feedback = Feedback.RETRY) }
            results += RoundResult(item.id, attempts, solved = false)
            _state.update { it.copy(stars = it.stars + 1) }
            speaker.say("Gut probiert! So geht es:")
            demonstrate(item)
            delay(500)
            next()
        }
    }

    /** Speaks the word syllable by syllable while the matching dot lights up. */
    private suspend fun demonstrate(item: Item) {
        _state.update { it.copy(showSyllables = true, highlighted = -1) }
        SilbenLogic.spokenSyllables(item).forEachIndexed { i, syllable ->
            _state.update { it.copy(highlighted = i) }
            speaker.say(syllable)
            delay(250)
        }
        _state.update { it.copy(highlighted = -1) }
    }

    private suspend fun next() {
        index++
        if (index < words.size) startRound() else _state.update { it.copy(finished = true) }
    }

    override fun onCleared() {
        speaker.stop()
    }

    private fun syllableCountPhrase(n: Int): String =
        if (n == 1) "Eine Silbe." else "${Phrases.number(n).replaceFirstChar { it.uppercase() }} Silben."

    companion object {
        const val PAUSE_BEFORE_EVALUATION_MS = 2_000L
        const val MAX_BEATS = 8
    }
}
