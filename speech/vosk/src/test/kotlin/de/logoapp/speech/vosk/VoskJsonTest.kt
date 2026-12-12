package de.logoapp.speech.vosk

import de.logoapp.core.speech.HeardWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoskJsonTest {
    @Test
    fun grammarIsPlainUtf8WithUnknown() {
        assertEquals("""["schildkröte","kanne","[unk]"]""", VoskJson.grammar(listOf("Schildkröte", "Kanne", "kanne")))
    }

    @Test
    fun parsesWordsWithConfidence() {
        val r = """{"result":[{"conf":0.64,"end":1.0,"start":0.5,"word":"[unk]"},{"conf":1.0,"end":1.5,"start":1.0,"word":"rose"}],"text":"[unk] rose"}"""
        assertEquals(listOf(HeardWord("[unk]", 0.64f), HeardWord("rose", 1f)), VoskJson.words(r))
    }

    @Test
    fun parsesEmptyAndPlainText() {
        assertEquals(emptyList<HeardWord>(), VoskJson.words("""{"text":""}"""))
        assertEquals(listOf(HeardWord("kanne", 1f)), VoskJson.words("""{"text":"kanne"}"""))
        assertEquals(emptyList<HeardWord>(), VoskJson.words("not json"))
    }

    @Test
    fun detectsPartialSpeech() {
        assertTrue(VoskJson.hasSpeech("""{"partial":"kan"}"""))
        assertFalse(VoskJson.hasSpeech("""{"partial":""}"""))
    }
}
