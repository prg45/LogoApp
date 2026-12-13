package de.logoapp.game.wasistdas

import de.logoapp.core.game.JudgingMode
import de.logoapp.core.game.Phrase
import de.logoapp.core.game.PhraseBook
import de.logoapp.core.game.Phrases
import de.logoapp.core.game.RoundResult
import de.logoapp.core.model.Item
import de.logoapp.core.speech.Judge
import de.logoapp.core.speech.Judgement
import de.logoapp.core.speech.Listener
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.speech.RecognitionResult
import de.logoapp.core.speech.Speaker

/** What the screen shows during a round. */
enum class Phase {
    /** The app is talking. */
    TALKING,

    /** The microphone is open. */
    LISTENING,

    /** Waiting for the adult to tap ✓ or ↻ (or only ✓ in practice mode). */
    WAITING_FOR_ADULT,

    /** The word was said correctly (or the round is over). */
    DONE,
}

enum class AdultAnswer { RIGHT, AGAIN }

/** Hooks between a round and the screen. */
interface RoundUi {
    fun show(phase: Phase, heard: String? = null)
    suspend fun awaitAdult(allowAgain: Boolean): AdultAnswer
}

/**
 * One round of „Was ist das?“: the child names a picture. Kept free of Android classes so the
 * flow can be unit-tested with a scripted speaker and microphone.
 */
class NamingRound(
    private val speaker: Speaker,
    private val listener: Listener?,
    private val mode: JudgingMode,
    private val ui: RoundUi,
    private val phrases: PhraseBook = PhraseBook(),
) {
    private var attempts = 0
    private var solved = false

    /** Plays the round for [item]; [partners] are likely confusions, [distractors] other words. */
    suspend fun play(item: Item, partners: List<Item>, distractors: List<Item>, firstRound: Boolean): RoundResult {
        attempts = 0
        solved = false
        say(if (firstRound) Phrases.WAS_FIRST else Phrases.WAS_ASK)
        when (effectiveMode(item)) {
            JudgingMode.AUTOMATIC -> automatic(item, partners, distractors)
            JudgingMode.ADULT -> adult(item)
            JudgingMode.PRACTICE -> practice(item)
        }
        // Only a solved round ends with the green frame; otherwise the picture just changes.
        ui.show(if (solved) Phase.DONE else Phase.TALKING)
        return RoundResult(item.id, attempts.coerceAtLeast(1), solved)
    }

    /**
     * Automatic judging needs a working microphone and a word the recogniser knows
     * (own words added by the adults may be missing); otherwise the adult judges.
     */
    private fun effectiveMode(item: Item): JudgingMode {
        if (mode != JudgingMode.AUTOMATIC) return mode
        val listener = listener ?: return JudgingMode.ADULT
        return if (listener.status.value == ListenerStatus.READY && listener.knows(item.word)) mode else JudgingMode.ADULT
    }

    private suspend fun automatic(item: Item, partners: List<Item>, distractors: List<Item>) {
        val listener = listener ?: return adult(item)
        // Own words may be missing from the recogniser's vocabulary; it can only listen for known ones.
        val confusions = partners.map { it.word }.filter(listener::knows)
        val expected = listOf(item.word) + confusions + distractors.map { it.word }.filter(listener::knows)
        var silences = 0
        while (true) {
            ui.show(Phase.LISTENING)
            val result = listener.listen(expected)
            val judgement = Judge.judge(result, item.word, confusions)
            ui.show(Phase.TALKING, heard = describe(result))
            when (judgement) {
                Judgement.Correct -> {
                    attempts++
                    return success(item)
                }
                Judgement.Failed -> return adult(item)
                Judgement.Silence -> {
                    silences++
                    if (silences < 2) {
                        say(Phrases.WAS_LOUDER)
                        continue
                    }
                    attempts++
                }
                is Judgement.Confused -> {
                    attempts++
                    if (attempts < MAX_ATTEMPTS) {
                        say(Phrases.WAS_CONFUSED, Phrases.WORD to item.word, Phrases.HEARD to judgement.heard.replaceFirstChar { it.uppercase() })
                        continue
                    }
                }
                Judgement.Unclear -> {
                    attempts++
                    if (attempts < MAX_ATTEMPTS) {
                        say(Phrases.WAS_AGAIN)
                        continue
                    }
                }
            }
            // Out of attempts: say the word and let the child repeat it once. Repeating is
            // acknowledged, but the round counts as not solved (no star, no green frame).
            say(Phrases.WAS_MODEL, Phrases.WORD to item.word, Phrases.WORD_ARTICLE to item.withArticle)
            ui.show(Phase.LISTENING)
            val last = listener.listen(expected)
            ui.show(Phase.TALKING, heard = describe(last))
            close(item, repeated = Judge.judge(last, item.word, confusions) == Judgement.Correct)
            return
        }
    }

    private suspend fun adult(item: Item) {
        while (true) {
            ui.show(Phase.WAITING_FOR_ADULT)
            val answer = ui.awaitAdult(allowAgain = true)
            attempts++
            ui.show(Phase.TALKING)
            if (answer == AdultAnswer.RIGHT) return success(item)
            if (attempts < MAX_ATTEMPTS) {
                say(Phrases.WAS_ADULT_AGAIN, Phrases.WORD to item.word)
            } else {
                // As in automatic mode: say the word, the child repeats, the adult taps
                // ✓ (repeated) or ↻ (not this time).
                say(Phrases.WAS_MODEL, Phrases.WORD to item.word, Phrases.WORD_ARTICLE to item.withArticle)
                ui.show(Phase.WAITING_FOR_ADULT)
                val repeated = ui.awaitAdult(allowAgain = true) == AdultAnswer.RIGHT
                ui.show(Phase.TALKING)
                close(item, repeated)
                return
            }
        }
    }

    private suspend fun practice(item: Item) {
        ui.show(Phase.WAITING_FOR_ADULT)
        ui.awaitAdult(allowAgain = false)
        attempts = 1
        solved = true
        ui.show(Phase.TALKING)
        say(Phrases.WAS_RIGHT, Phrases.WORD to item.word, Phrases.WORD_ARTICLE to item.withArticle)
    }

    private suspend fun success(item: Item) {
        solved = true
        ui.show(Phase.DONE)
        say(Phrases.WAS_RIGHT, Phrases.WORD to item.word, Phrases.WORD_ARTICLE to item.withArticle)
    }

    /** End of a round the child did not solve: the answer is said once more, calmly. */
    private suspend fun close(item: Item, repeated: Boolean) {
        say(if (repeated) Phrases.WAS_REPEATED else Phrases.WAS_NOT_REPEATED, Phrases.WORD to item.word, Phrases.WORD_ARTICLE to item.withArticle)
    }

    private suspend fun say(phrase: Phrase, vararg values: Pair<String, String>) {
        ui.show(Phase.TALKING)
        phrases.text(phrase, *values)?.let { speaker.say(it) }
    }

    /** Short text for the adult: what the app heard. */
    private fun describe(result: RecognitionResult): String = when (result) {
        is RecognitionResult.Words -> result.words.joinToString(" ") {
            if (it.word == "[unk]") "?" else "${it.word} (${(it.confidence * 100).toInt()} %)"
        }
        RecognitionResult.Silence -> "(nichts gehört)"
        is RecognitionResult.Failed -> "(Fehler: ${result.reason})"
    }

    companion object {
        const val MAX_ATTEMPTS = 2
    }
}
