package de.logoapp.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentPackParserTest {

    private val sample = """
        {
          "items": [
            {"id": "kanne", "word": "Kanne", "article": "die", "syllables": ["Kan", "ne"],
             "image": "images/kanne.png", "category": "dinge",
             "sounds": [{"sound": "k", "position": "initial"}]},
            {"id": "tanne", "word": "Tanne", "article": "die", "syllables": ["Tan", "ne"],
             "image": "images/tanne.png", "category": "natur"}
          ],
          "minimalPairs": [{"id": "kanne-tanne", "a": "kanne", "b": "tanne", "contrast": "k–t"}],
          "wordSets": [{"id": "kt", "title": "k – t", "pairs": ["kanne-tanne"]}]
        }
    """.trimIndent()

    @Test
    fun parsesSample() {
        val pack = ContentPackParser.parse(sample)
        assertEquals(2, pack.items.size)
        assertEquals("die Kanne", pack.item("kanne").withArticle)
        assertEquals(SoundPosition.INITIAL, pack.item("kanne").sounds.single().position)
        val (a, b) = pack.pairsOf(pack.wordSets.single()).single()
        assertEquals("Kanne", a.word)
        assertEquals("Tanne", b.word)
        assertTrue(ContentPackParser.validate(pack).isEmpty())
    }

    @Test
    fun reportsBrokenReferencesAndSyllables() {
        val pack = ContentPack(
            items = listOf(
                Item("hund", "Hund", Article.DER, listOf("Hu"), "images/hund.png", "tiere"),
            ),
            minimalPairs = listOf(MinimalPair("p", "hund", "mund", "h–m")),
            wordSets = listOf(WordSet("s", "S", pairs = listOf("p", "missing"))),
        )
        val problems = ContentPackParser.validate(pack, fileExists = { false })
        assertTrue(problems.any { "do not spell" in it })
        assertTrue(problems.any { "unknown item 'mund'" in it })
        assertTrue(problems.any { "unknown pair 'missing'" in it })
        assertTrue(problems.any { "image" in it })
    }
}
