package de.logoapp.game.wasistdas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.Phrases
import de.logoapp.core.game.Practice
import de.logoapp.core.game.PracticePlanner
import de.logoapp.core.game.RoundResult
import de.logoapp.core.game.say
import de.logoapp.core.model.Item
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class WasIstDasState(
    val item: Item? = null,
    val phase: Phase = Phase.TALKING,
    /** For the adult: what the speech recognition heard last. */
    val heard: String? = null,
    val allowAgain: Boolean = true,
    /** The picture is shown as solved (green frame). */
    val correct: Boolean = false,
    val stars: Int = 0,
    val totalRounds: Int = 0,
    val finished: Boolean = false,
)

class WasIstDasViewModel(private val session: GameSession) : ViewModel(), RoundUi {

    private val pack = session.content.pack
    private val items = plan(pack.itemsOf(session.wordSet), session.rounds, session.practice)

    private val _state = MutableStateFlow(WasIstDasState(totalRounds = items.size))
    val state: StateFlow<WasIstDasState> = _state.asStateFlow()

    val results = mutableListOf<RoundResult>()
    private var adultAnswer: CompletableDeferred<AdultAnswer>? = null

    init {
        viewModelScope.launch {
            val round = NamingRound(session.speaker, session.listener, session.judging, this@WasIstDasViewModel, session.phrases)
            items.forEachIndexed { index, item ->
                _state.update { it.copy(item = item, heard = null, correct = false) }
                delay(400)
                val others = pack.itemsOf(session.wordSet) - item
                val result = round.play(
                    item = item,
                    partners = pack.partnersOf(item.id),
                    distractors = others.shuffled().take(DISTRACTORS),
                    firstRound = index == 0,
                )
                results += result
                if (result.solved) _state.update { it.copy(stars = it.stars + 1) }
                delay(500)
            }
            _state.update { it.copy(finished = true) }
        }
    }

    override fun show(phase: Phase, heard: String?) {
        _state.update {
            it.copy(phase = phase, heard = heard ?: it.heard, correct = it.correct || phase == Phase.DONE)
        }
    }

    override suspend fun awaitAdult(allowAgain: Boolean): AdultAnswer {
        _state.update { it.copy(allowAgain = allowAgain) }
        val deferred = CompletableDeferred<AdultAnswer>()
        adultAnswer = deferred
        return deferred.await()
    }

    fun answer(answer: AdultAnswer) {
        adultAnswer?.complete(answer)
        adultAnswer = null
    }

    fun repeatQuestion() {
        if (_state.value.phase != Phase.WAITING_FOR_ADULT) return
        viewModelScope.launch { session.speaker.say(session.phrases, Phrases.WAS_ASK) }
    }

    override fun onCleared() {
        session.speaker.stop()
    }

    companion object {
        /** Other words the recogniser may choose from, so that it does not hear the target in every noise. */
        const val DISTRACTORS = 3

        fun plan(items: List<Item>, count: Int, practice: Practice = Practice.NONE, random: Random = Random): List<Item> =
            PracticePlanner.plan(items.map { PracticePlanner.Candidate(it, it.id) }, count, practice, random)
    }
}
