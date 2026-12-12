package de.logoapp.game.wasistdas

import de.logoapp.core.game.JudgingMode
import de.logoapp.core.game.Phrases
import de.logoapp.core.game.RoundResult
import de.logoapp.core.model.Item
import de.logoapp.core.speech.Judge
import de.logoapp.core.speech.Judgement
import de.logoapp.core.speech.Listener
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.speech.RecognitionResult
import de.logoapp.core.speech.Speaker
import kotlin.random.Random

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
    private val random: Random = Random,
) {
    private var attempts = 0
    private var solved = false

    /** Plays the round for [item]; [partners] are likely confusions, [distractors] other words. */
    suspend fun play(item: Item, partners: List<Item>, distractors: List<Item>, firstRound: Boolean): RoundResult {
        attempts = 0
        solved = false
        say(if (firstRound) "Was ist das? Sag es ganz laut!" else "Was ist das?")
        when (effectiveMode(item)) {
            JudgingMode.AUTOMATIC -> automatic(item, partners, distractors)
            JudgingMode.ADULT -> adult(item)
            JudgingMode.PRACTICE -> practice(item)
        }
        ui.show(Phase.DONE)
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
        val confusions = partners.map { it.word }
        val expected = listOf(item.word) + confusions + distractors.map { it.word }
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
                        say("Sag es ruhig laut!")
                        continue
                    }
                    attempts++
                }
                is Judgement.Confused -> {
                    attempts++
                    if (attempts < MAX_ATTEMPTS) {
                        say("${Phrases.encourage()} Das klang wie ${judgement.heard.replaceFirstChar { it.uppercase() }}. Hör mal: ${item.word}.")
                        continue
                    }
                }
                Judgement.Unclear -> {
                    attempts++
                    if (attempts < MAX_ATTEMPTS) {
                        say("Sag es noch einmal!")
                        continue
                    }
                }
            }
            // Out of attempts: say the word and let the child repeat it once.
            say("Das ist ${item.withArticle}. Sag mal: ${item.word}!")
            ui.show(Phase.LISTENING)
            val last = listener.listen(expected)
            ui.show(Phase.TALKING, heard = describe(last))
            if (Judge.judge(last, item.word, confusions) == Judgement.Correct) {
                solved = true
                say("${Phrases.praise()} ${item.word}!")
            } else {
                say("Gut gemacht!")
            }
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
                say("Hör mal: ${item.word}. Jetzt du!")
            } else {
                say("Das ist ${item.withArticle}. Sag mal: ${item.word}! Gut gemacht!")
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
        say("${Phrases.praise(random)} Das ist ${item.withArticle}.")
    }

    private suspend fun success(item: Item) {
        solved = true
        ui.show(Phase.DONE)
        say("${Phrases.praise(random)} Das ist ${item.withArticle}.")
    }

    private suspend fun say(text: String) {
        ui.show(Phase.TALKING)
        speaker.say(text)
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
