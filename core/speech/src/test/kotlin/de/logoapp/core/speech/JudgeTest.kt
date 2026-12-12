package de.logoapp.core.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class JudgeTest {
    private fun words(vararg w: Pair<String, Float>) = RecognitionResult.Words(w.map { HeardWord(it.first, it.second) })

    @Test
    fun targetAnywhereCounts() {
        assertEquals(Judgement.Correct, Judge.judge(words("[unk]" to 0.7f, "kanne" to 1f), "Kanne", listOf("Tanne")))
    }

    @Test
    fun confusionIsReported() {
        assertEquals(Judgement.Confused("tanne"), Judge.judge(words("tanne" to 0.9f), "Kanne", listOf("Tanne")))
    }

    @Test
    fun targetWinsOverConfusion() {
        assertEquals(Judgement.Correct, Judge.judge(words("tanne" to 0.9f, "kanne" to 0.8f), "Kanne", listOf("Tanne")))
    }

    @Test
    fun lowConfidenceAndUnknownAreUnclear() {
        assertEquals(Judgement.Unclear, Judge.judge(words("kanne" to 0.2f), "Kanne"))
        assertEquals(Judgement.Unclear, Judge.judge(words("[unk]" to 1f), "Kanne"))
    }

    @Test
    fun silenceAndFailure() {
        assertEquals(Judgement.Silence, Judge.judge(RecognitionResult.Silence, "Kanne"))
        assertEquals(Judgement.Silence, Judge.judge(words(), "Kanne"))
        assertEquals(Judgement.Failed, Judge.judge(RecognitionResult.Failed("x"), "Kanne"))
    }

    @Test
    fun caseAndUmlautsAreHandled() {
        assertEquals(Judgement.Correct, Judge.judge(words("schildkröte" to 1f), "Schildkröte"))
    }
}
