package de.logoapp.game.hoergenau

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.Phrases
import de.logoapp.core.game.RoundResult
import de.logoapp.core.game.say
import de.logoapp.core.model.Item
import de.logoapp.core.ui.CardState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HoerGenauState(
    val round: Round? = null,
    val leftState: CardState = CardState.NORMAL,
    val rightState: CardState = CardState.NORMAL,
    val busy: Boolean = true,
    val stars: Int = 0,
    val totalRounds: Int = 0,
    val finished: Boolean = false,
)

class HoerGenauViewModel(private val session: GameSession) : ViewModel() {

    private val pack = session.content.pack
    private val rounds = RoundPlanner.plan(pack.pairsOf(session.wordSet), session.rounds, session.practice)
    private val speaker = session.speaker
    private val phrases = session.phrases

    private val _state = MutableStateFlow(HoerGenauState(totalRounds = rounds.size))
    val state: StateFlow<HoerGenauState> = _state.asStateFlow()

    val results = mutableListOf<RoundResult>()
    private var index = 0
    private var attempts = 0
    private var job: Job? = null

    init {
        launchStep {
            speaker.say(phrases, Phrases.HOER_INTRO)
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
        val round = rounds[index]
        attempts = 0
        _state.update {
            it.copy(round = round, leftState = CardState.NORMAL, rightState = CardState.NORMAL)
        }
        delay(400)
        speaker.say(phrases, Phrases.HOER_ASK, Phrases.WORD to round.target.word)
    }

    fun repeat() {
        val round = _state.value.round ?: return
        if (_state.value.busy) return
        launchStep { speaker.say(round.target.word) }
    }

    fun tap(item: Item) {
        val s = _state.value
        val round = s.round ?: return
        if (s.busy || s.finished) return
        attempts++
        if (item == round.target) {
            launchStep { onCorrect(round) }
        } else {
            launchStep { onWrong(round) }
        }
    }

    private suspend fun onCorrect(round: Round) {
        mark(round, round.target, CardState.CORRECT, others = CardState.DIMMED)
        results += RoundResult(round.target.id, attempts, solved = true)
        _state.update { it.copy(stars = it.stars + 1) }
        speaker.say(phrases, Phrases.HOER_RIGHT, Phrases.WORD to round.target.word, Phrases.WORD_ARTICLE to round.target.withArticle)
        delay(600)
        next()
    }

    private suspend fun onWrong(round: Round) {
        mark(round, round.other, CardState.WRONG, others = CardState.NORMAL)
        if (attempts < 2) {
            speaker.say(phrases, Phrases.HOER_WRONG, Phrases.WORD to round.target.word, Phrases.OTHER_ARTICLE to round.other.withArticle)
            mark(round, round.other, CardState.NORMAL, others = CardState.NORMAL)
        } else {
            // Show the answer instead of letting the child guess on and on.
            mark(round, round.target, CardState.CORRECT, others = CardState.DIMMED)
            results += RoundResult(round.target.id, attempts, solved = false)
            speaker.say(phrases, Phrases.HOER_SHOWN, Phrases.WORD to round.target.word, Phrases.WORD_ARTICLE to round.target.withArticle)
            delay(600)
            next()
        }
    }

    private suspend fun next() {
        index++
        if (index < rounds.size) {
            startRound()
        } else {
            _state.update { it.copy(finished = true) }
        }
    }

    private fun mark(round: Round, item: Item, state: CardState, others: CardState) {
        _state.update {
            it.copy(
                leftState = if (round.left == item) state else others,
                rightState = if (round.right == item) state else others,
            )
        }
    }

    override fun onCleared() {
        speaker.stop()
    }
}
