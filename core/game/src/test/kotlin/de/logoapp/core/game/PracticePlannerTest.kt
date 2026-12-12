package de.logoapp.core.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PracticePlannerTest {
    private val words = (1..12).map { "w$it" }
    private val candidates = words.map { PracticePlanner.Candidate(it, it) }

    private fun plans(practice: Practice, count: Int = 6, runs: Int = 2000) =
        (0 until runs).map { PracticePlanner.plan(candidates, count, practice, Random(it)) }

    @Test
    fun withoutHistoryEveryWordAtMostOnceAndEvenlySpread() {
        val all = plans(Practice.NONE)
        all.forEach { assertEquals(it.size, it.toSet().size) }
        val counts = all.flatten().groupingBy { it }.eachCount()
        val expected = all.size * 6.0 / words.size
        counts.values.forEach { assertTrue("$it vs $expected", it in (expected * 0.85).toInt()..(expected * 1.15).toInt()) }
    }

    @Test
    fun hardWordsComeMoreOftenMasteredLess() {
        val practice = Practice(
            difficulty = words.associateWith { 0.2f } + mapOf("w1" to 1f, "w2" to 0f),
            mastered = setOf("w2"),
        )
        val all = plans(practice)
        val counts = all.flatten().groupingBy { it }.eachCount()
        // Plain chance would be 6 of 12 words, i.e. every other session.
        assertTrue(all.count { "w1" in it } > 0.75 * all.size)
        assertTrue(counts.getValue("w1") > 1.5 * counts.getValue("w3"))
        assertTrue(counts.getValue("w2") < 0.8 * counts.getValue("w3"))
    }

    @Test
    fun sessionsStayWinnable() {
        val practice = Practice(difficulty = words.associateWith { if (it in setOf("w1", "w2", "w3", "w4", "w5")) 1f else 0f })
        plans(practice, count = 8, runs = 500).forEach { plan ->
            assertFalse("first round must be easy", practice.isHard(plan.first()))
            assertTrue("at most half hard: $plan", plan.count { practice.isHard(it) } <= 4)
            plan.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            plan.windowed(3).forEach { (a, _, c) -> assertNotEquals(a, c) }
        }
    }

    @Test
    fun aHardWordMayComeTwiceButNotMore() {
        val practice = Practice(difficulty = mapOf("w1" to 1f))
        val all = plans(practice)
        assertTrue(all.any { p -> p.count { it == "w1" } == 2 })
        all.forEach { p -> assertTrue(p.count { it == "w1" } <= 2) }
    }

    @Test
    fun smallSetsStillFillTheSession() {
        val two = listOf(PracticePlanner.Candidate("a", "a"), PracticePlanner.Candidate("b", "b"))
        val hardA = Practice(difficulty = mapOf("a" to 1f))
        repeat(100) { seed ->
            val plan = PracticePlanner.plan(two, 10, hardA, Random(seed))
            assertEquals(10, plan.size)
            plan.zipWithNext().forEach { (x, y) -> assertNotEquals(x, y) }
        }
        assertEquals(List(3) { "a" }, PracticePlanner.plan(two.take(1), 3, hardA, Random(1)))
    }
}
