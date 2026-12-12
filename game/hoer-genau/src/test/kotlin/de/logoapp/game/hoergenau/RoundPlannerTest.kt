package de.logoapp.game.hoergenau

import de.logoapp.core.model.Article
import de.logoapp.core.model.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RoundPlannerTest {
    private fun item(id: String) = Item(id, id, Article.DIE, listOf(id), "$id.png", "test")

    private val pairs = listOf(
        item("kanne") to item("tanne"),
        item("maus") to item("haus"),
        item("hose") to item("rose"),
    )

    @Test
    fun plansRequestedNumberOfRoundsWithValidTargets() {
        repeat(50) { seed ->
            val rounds = RoundPlanner.plan(pairs, 8, random = Random(seed))
            assertEquals(8, rounds.size)
            for (r in rounds) {
                assertTrue(r.target == r.left || r.target == r.right)
                assertNotEquals(r.left, r.right)
                assertTrue(pairs.any { (a, b) -> setOf(a, b) == setOf(r.left, r.right) })
            }
        }
    }

    @Test
    fun withoutHistoryEveryWordIsAskedForOnce() {
        repeat(50) { seed ->
            val rounds = RoundPlanner.plan(pairs, 6, random = Random(seed))
            assertEquals(6, rounds.map { it.target.id }.toSet().size)
        }
    }

    @Test
    fun neverRepeatsAPairBackToBackAcrossPasses() {
        repeat(100) { seed ->
            val rounds = RoundPlanner.plan(pairs, 12, random = Random(seed))
            rounds.zipWithNext().forEach { (x, y) ->
                assertNotEquals(setOf(x.left, x.right), setOf(y.left, y.right))
            }
        }
    }

    @Test
    fun worksWithASinglePair() {
        val rounds = RoundPlanner.plan(pairs.take(1), 4, random = Random(3))
        assertEquals(4, rounds.size)
        assertEquals(2, rounds.map { it.target }.toSet().size)
    }
}
