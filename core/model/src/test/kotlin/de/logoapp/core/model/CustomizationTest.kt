package de.logoapp.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationTest {
    private val pack = ContentPack(
        items = listOf(
            Item("ball", "Ball", Article.DER, listOf("Ball"), "images/ball.png", "dinge"),
            Item("kanne", "Kanne", Article.DIE, listOf("Kan", "ne"), "images/kanne.png", "dinge",
                sounds = listOf(TargetSound("k", SoundPosition.INITIAL))),
        ),
    )

    @Test
    fun editsReplaceNamePictureAndKeepIds() {
        val custom = Customization(
            edits = mapOf("ball" to ItemEdit("Fußball", Article.DER, listOf("Fuß", "ball"), "user:photos/a.jpg")),
        )
        val ball = custom.applyTo(pack).item("ball")
        assertEquals("Fußball", ball.word)
        assertEquals("user:photos/a.jpg", ball.image)
        assertTrue(ball.hasUserImage)
        assertEquals("der Fußball", ball.withArticle)
    }

    @Test
    fun aPhotoAloneKeepsTheWordAndItsSounds() {
        val custom = Customization(edits = mapOf("kanne" to ItemEdit("Kanne", Article.DIE, listOf("Kan", "ne"), "user:photos/k.jpg")))
        val kanne = custom.applyTo(pack).item("kanne")
        assertEquals(1, kanne.sounds.size)
        assertEquals("user:photos/k.jpg", kanne.image)
        val renamed = Customization(edits = mapOf("kanne" to ItemEdit("Teekanne", Article.DIE, listOf("Tee", "kan", "ne"))))
            .applyTo(pack).item("kanne")
        assertTrue(renamed.sounds.isEmpty())
        assertEquals("images/kanne.png", renamed.image)
    }

    @Test
    fun addedWordsComeAfterTheBundledOnesAndMayHaveNoArticle() {
        val oma = Item("eigen-1", "Oma", null, listOf("O", "ma"), "user:photos/oma.jpg", Customization.OWN_CATEGORY)
        val result = Customization(added = listOf(oma)).applyTo(pack)
        assertEquals(listOf("ball", "kanne", "eigen-1"), result.items.map { it.id })
        assertNull(result.item("eigen-1").article)
        assertEquals("Oma", result.item("eigen-1").withArticle)
        assertEquals(setOf("user:photos/oma.jpg"), Customization(added = listOf(oma)).userImages())
    }

    @Test
    fun syllablesFromTypedText() {
        assertEquals(listOf("Ba", "na", "ne"), Customization.syllablesOf("Ba-na-ne", "Banane"))
        assertEquals(listOf("Banane"), Customization.syllablesOf("", "Banane"))
        // Hyphens that do not spell the word are ignored.
        assertEquals(listOf("Banane"), Customization.syllablesOf("Ba-na", "Banane"))
    }

    @Test
    fun pairsCanBeRemovedAddedAndGoWithTheirWords() {
        val withPair = pack.copy(
            items = pack.items + Item("tanne", "Tanne", Article.DIE, listOf("Tan", "ne"), "images/tanne.png", "natur"),
            minimalPairs = listOf(MinimalPair("kanne-tanne", "kanne", "tanne", "k–t")),
            wordSets = listOf(WordSet("paare", "Paare", pairs = listOf("kanne-tanne"))),
        )
        val removed = Customization(removedPairs = setOf("kanne-tanne")).applyTo(withPair)
        assertTrue(removed.minimalPairs.isEmpty())
        assertTrue("presets no longer offer a removed pair", removed.wordSets.single().pairs.isEmpty())

        assertNull("an existing pair is not added twice, in either order", Customization.pairId(withPair, "tanne", "kanne"))
        assertNull(Customization.pairId(withPair, "ball", "ball"))
        val id = Customization.pairId(withPair, "ball", "kanne")!!
        val own = Item("eigen-1", "Oma", null, listOf("O", "ma"), "user:photos/o.jpg", Customization.OWN_CATEGORY)
        val custom = Customization(
            added = listOf(own),
            addedPairs = listOf(MinimalPair(id, "ball", "kanne", ""), MinimalPair("oma-kanne", "eigen-1", "kanne", "")),
        )
        assertEquals(listOf("kanne-tanne", id, "oma-kanne"), custom.applyTo(withPair).minimalPairs.map { it.id })
        val ownDeleted = custom.copy(added = emptyList()).applyTo(withPair)
        assertEquals("a pair with a deleted word disappears", listOf("kanne-tanne", id), ownDeleted.minimalPairs.map { it.id })
        assertEquals(listOf("tanne", "ball"), ownDeleted.partnersOf("kanne").map { it.id })
    }
}
