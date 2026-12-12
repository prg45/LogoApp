package de.logoapp.game.silbentrommel

import de.logoapp.core.model.Article
import de.logoapp.core.model.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class SilbenLogicTest {
    private fun item(vararg syllables: String) =
        Item(syllables.joinToString("").lowercase(), syllables.joinToString(""), Article.DIE, syllables.toList(), "x.png", "test")

    private val items = listOf(item("Ba", "na", "ne"), item("Ball"), item("Au", "to"))

    @Test
    fun plansRequestedNumberWithoutBackToBackRepeats() {
        repeat(100) { seed ->
            val plan = SilbenLogic.plan(items, 10, random = Random(seed))
            assertEquals(10, plan.size)
            plan.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        }
    }

    @Test
    fun usesEveryWordBeforeRepeating() {
        val plan = SilbenLogic.plan(items, 3, random = Random(5))
        assertEquals(items.toSet(), plan.toSet())
    }

    @Test
    fun spokenSyllablesAreLowerCase() {
        assertEquals(listOf("ba", "na", "ne"), SilbenLogic.spokenSyllables(items[0]))
    }
}
