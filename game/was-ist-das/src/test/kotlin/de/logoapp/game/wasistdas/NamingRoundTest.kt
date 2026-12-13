package de.logoapp.game.wasistdas

import de.logoapp.core.game.JudgingMode
import de.logoapp.core.game.PhraseBook
import de.logoapp.core.model.Article
import de.logoapp.core.model.Item
import de.logoapp.core.speech.HeardWord
import de.logoapp.core.speech.Listener
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.speech.RecognitionResult
import de.logoapp.core.speech.Speaker
import de.logoapp.core.speech.SpeakerStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NamingRoundTest {
    private fun item(word: String) = Item(word.lowercase(), word, Article.DIE, listOf(word), "x.png", "test")
    private val kanne = item("Kanne")
    private val tanne = item("Tanne")

    private class FakeSpeaker : Speaker {
        val said = mutableListOf<String>()
        override val status = MutableStateFlow(SpeakerStatus.READY)
        override var rate = 1f
        override suspend fun say(text: String) { said += text }
        override fun stop() = Unit
        override fun shutdown() = Unit
    }

    private class FakeListener(vararg results: RecognitionResult, status: ListenerStatus = ListenerStatus.READY) : Listener {
        private val queue = ArrayDeque(results.toList())
        val expectedLists = mutableListOf<List<String>>()
        override val status = MutableStateFlow(status)
        override val listening = MutableStateFlow(false)
        override suspend fun listen(expected: List<String>, timeoutMs: Long): RecognitionResult {
            expectedLists += expected
            return queue.removeFirstOrNull() ?: RecognitionResult.Silence
        }
        override fun refresh() = Unit
    }

    private class FakeUi(vararg answers: AdultAnswer) : RoundUi {
        private val queue = ArrayDeque(answers.toList())
        val phases = mutableListOf<Phase>()
        var asked = 0
        override fun show(phase: Phase, heard: String?) { phases += phase }
        override suspend fun awaitAdult(allowAgain: Boolean): AdultAnswer {
            asked++
            return queue.removeFirst()
        }
    }

    private fun words(vararg w: String) = RecognitionResult.Words(w.map { HeardWord(it, 1f) })

    @Test
    fun correctOnFirstTry() = runTest {
        val speaker = FakeSpeaker()
        val listener = FakeListener(words("kanne"))
        val result = NamingRound(speaker, listener, JudgingMode.AUTOMATIC, FakeUi(), PhraseBook(random = Random(1)))
            .play(kanne, listOf(tanne), emptyList(), firstRound = true)
        assertTrue(result.solved)
        assertEquals(1, result.attempts)
        assertEquals(listOf("Kanne", "Tanne"), listener.expectedLists.single())
        assertTrue(speaker.said.last().endsWith("Das ist die Kanne."))
    }

    @Test
    fun confusionGetsContrastThenSuccess() = runTest {
        val speaker = FakeSpeaker()
        val listener = FakeListener(words("tanne"), words("kanne"))
        val result = NamingRound(speaker, listener, JudgingMode.AUTOMATIC, FakeUi(), PhraseBook(random = Random(1)))
            .play(kanne, listOf(tanne), emptyList(), firstRound = false)
        assertTrue(result.solved)
        assertEquals(2, result.attempts)
        assertTrue(speaker.said.any { "Das klang wie Tanne. Hör mal: Kanne." in it })
    }

    @Test
    fun afterTwoMissesTheWordIsModelledAndSaidAgain() = runTest {
        val speaker = FakeSpeaker()
        val listener = FakeListener(words("[unk]"), words("[unk]"), words("[unk]"))
        val ui = FakeUi()
        val result = NamingRound(speaker, listener, JudgingMode.AUTOMATIC, ui, PhraseBook(random = Random(1)))
            .play(kanne, listOf(tanne), emptyList(), firstRound = false)
        assertFalse(result.solved)
        assertEquals(3, listener.expectedLists.size)
        assertTrue(speaker.said.any { it.startsWith("Das ist die Kanne. Sag mal: Kanne!") })
        assertEquals("Das ist die Kanne.", speaker.said.last())
        assertFalse(speaker.said.any { "Gut gemacht" in it })
        assertFalse(Phase.DONE in ui.phases)
    }

    @Test
    fun repeatingAfterTheModelIsAcknowledgedButNotSolved() = runTest {
        val speaker = FakeSpeaker()
        val listener = FakeListener(words("[unk]"), words("[unk]"), words("kanne"))
        val result = NamingRound(speaker, listener, JudgingMode.AUTOMATIC, FakeUi(), PhraseBook(random = Random(1)))
            .play(kanne, listOf(tanne), emptyList(), firstRound = false)
        assertFalse(result.solved)
        assertEquals("Genau. Das ist die Kanne.", speaker.said.last())
    }

    @Test
    fun adultModeAfterTwoMissesSaysTheWordAgain() = runTest {
        val speaker = FakeSpeaker()
        val ui = FakeUi(AdultAnswer.AGAIN, AdultAnswer.AGAIN, AdultAnswer.AGAIN)
        val result = NamingRound(speaker, null, JudgingMode.ADULT, ui, PhraseBook(random = Random(1)))
            .play(kanne, emptyList(), emptyList(), firstRound = false)
        assertFalse(result.solved)
        assertEquals(3, ui.asked)
        assertEquals("Das ist die Kanne.", speaker.said.last())
        assertFalse(Phase.DONE in ui.phases)
    }

    @Test
    fun firstSilenceIsForgiven() = runTest {
        val listener = FakeListener(RecognitionResult.Silence, words("kanne"))
        val speaker = FakeSpeaker()
        val result = NamingRound(speaker, listener, JudgingMode.AUTOMATIC, FakeUi(), PhraseBook(random = Random(1)))
            .play(kanne, emptyList(), emptyList(), firstRound = false)
        assertTrue(result.solved)
        assertEquals(1, result.attempts)
        assertTrue("Sag es ruhig laut!" in speaker.said)
    }

    @Test
    fun withoutWorkingMicrophoneTheAdultJudges() = runTest {
        val listener = FakeListener(status = ListenerStatus.NO_PERMISSION)
        val ui = FakeUi(AdultAnswer.AGAIN, AdultAnswer.RIGHT)
        val result = NamingRound(FakeSpeaker(), listener, JudgingMode.AUTOMATIC, ui, PhraseBook(random = Random(1)))
            .play(kanne, emptyList(), emptyList(), firstRound = false)
        assertTrue(result.solved)
        assertEquals(2, ui.asked)
        assertTrue(listener.expectedLists.isEmpty())
    }

    @Test
    fun practiceModeRewardsEveryTry() = runTest {
        val ui = FakeUi(AdultAnswer.RIGHT)
        val result = NamingRound(FakeSpeaker(), null, JudgingMode.PRACTICE, ui, PhraseBook(random = Random(1)))
            .play(kanne, emptyList(), emptyList(), firstRound = false)
        assertTrue(result.solved)
        assertEquals(Phase.DONE, ui.phases.last())
    }
}
