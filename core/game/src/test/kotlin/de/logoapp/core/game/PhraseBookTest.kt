package de.logoapp.core.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PhraseBookTest {
    @Test
    fun defaultsFillPlaceholders() {
        val book = PhraseBook(random = Random(1))
        assertEquals("Zeig mir: Kanne!", book.text(Phrases.HOER_ASK, Phrases.WORD to "Kanne"))
        val right = book.text(Phrases.HOER_RIGHT, Phrases.WORD to "Kanne", Phrases.WORD_ARTICLE to "die Kanne")!!
        assertTrue(right, right.endsWith(" Das ist die Kanne."))
        assertTrue(right, Phrases.PRAISE.default.any { right.startsWith(it) })
    }

    @Test
    fun ownTextAndSwitchedOff() {
        val book = PhraseBook(
            mapOf(
                Phrases.WELCOME.id to PhraseChoice(lines = listOf("Hallo Mia!", "  ")),
                Phrases.HOER_INTRO.id to PhraseChoice(on = false),
            ),
        )
        assertEquals("Hallo Mia!", book.text(Phrases.WELCOME))
        assertNull(book.text(Phrases.HOER_INTRO))
        assertNull("an empty text says nothing", PhraseBook(mapOf("start" to PhraseChoice(lines = listOf("")))).text(Phrases.WELCOME))
    }

    @Test
    fun praiseSwitchedOffLeavesTheRest() {
        val book = PhraseBook(mapOf(Phrases.PRAISE.id to PhraseChoice(on = false)))
        assertEquals("Das ist die Kanne.", book.text(Phrases.WAS_RIGHT, Phrases.WORD_ARTICLE to "die Kanne"))
        assertNull("„[Lob]“ alone says nothing", book.text(Phrases.SILBEN_RIGHT))
        val own = PhraseBook(mapOf(Phrases.PRAISE.id to PhraseChoice(lines = listOf("Wow!"))))
        assertEquals("Wow!", own.text(Phrases.SILBEN_RIGHT))
    }

    @Test
    fun everyPhraseHasAUniqueIdAndOnlyKnownPlaceholders() {
        assertEquals(Phrases.ALL.size, Phrases.ALL.map { it.id }.toSet().size)
        for (p in Phrases.ALL) for (line in p.default) {
            val used = Regex("\\[([^]]+)]").findAll(line).map { it.groupValues[1] }.toSet()
            assertTrue("${p.id}: $used", (used - p.placeholders.toSet() - setOf("Lob", "Mutmacher")).isEmpty())
        }
        assertEquals("Zwei Silben", Phrases.syllables(2))
        assertEquals("einen Stern", Phrases.stars(1))
    }
}
