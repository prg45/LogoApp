package de.logoapp.core.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeStatsTest {
    private fun session(at: Long, vararg rounds: RoundRecord, game: String = "g", judged: Boolean = true) =
        SessionRecord(game, "set", at, rounds.toList(), judged = judged)

    private fun first(id: String) = RoundRecord(id, 1, true)
    private fun later(id: String) = RoundRecord(id, 2, true)
    private fun missed(id: String) = RoundRecord(id, 2, false)

    @Test
    fun recentRoundsCountMost() {
        // Stored out of order on purpose: the store sorts by time.
        val needs = PracticeStats.needs(
            listOf(session(2, first("hase")), session(1, missed("hase"), missed("nase"))),
            "g",
        )
        // hase: newest first try (0, weight 1), then missed (1, weight 0.6) → 0.6 / 1.6
        assertEquals(0.375f, needs.getValue("hase").difficulty, 1e-4f)
        assertEquals(1f, needs.getValue("nase").difficulty, 1e-4f)
        assertEquals(0.5f, PracticeStats.needs(listOf(session(1, later("x"))), "g").getValue("x").difficulty, 1e-4f)
    }

    @Test
    fun onlyTheLastFourRoundsCount() {
        val old = (1L..5L).map { session(it, missed("kuh")) }
        val recent = (6L..9L).map { session(it, first("kuh")) }
        val need = PracticeStats.needs(old + recent, "g").getValue("kuh")
        assertEquals(0f, need.difficulty, 0f)
        assertEquals(9, need.rounds)
        assertTrue(need.mastered)
    }

    @Test
    fun otherGamesAndUnjudgedSessionsAreIgnored() {
        val needs = PracticeStats.needs(
            listOf(session(1, missed("a"), game = "other"), session(2, first("b"), judged = false)),
            "g",
        )
        assertTrue(needs.isEmpty())
        assertFalse(WordNeed(0f, 2).mastered)
    }
}
