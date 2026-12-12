package de.logoapp.core.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProgressTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun session(game: String, at: Long, vararg rounds: Triple<String, Int, Boolean>) =
        SessionRecord(game, "set", at, rounds.map { RoundRecord(it.first, it.second, it.third) })

    @Test
    fun storeSurvivesReopening() {
        val file = File(tmp.root, "progress.json")
        ProgressStore(file).add(session("hoer-genau", 1, Triple("kanne", 1, true)))
        val reopened = ProgressStore(file)
        assertEquals(1, reopened.sessions.value.size)
        assertEquals("kanne", reopened.sessions.value.single().rounds.single().itemId)
    }

    @Test
    fun emptySessionsAreNotStoredAndClearWorks() {
        val store = ProgressStore(File(tmp.root, "p.json"))
        store.add(session("x", 1))
        assertTrue(store.sessions.value.isEmpty())
        store.add(session("x", 1, Triple("a", 1, true)))
        store.clear()
        assertTrue(ProgressStore(File(tmp.root, "p.json")).sessions.value.isEmpty())
    }

    @Test
    fun brokenFileIsKeptAsideAndStoreStartsEmpty() {
        val file = File(tmp.root, "p.json").apply { writeText("{not json") }
        val store = ProgressStore(file)
        assertTrue(store.sessions.value.isEmpty())
        assertTrue(File(tmp.root, "p.json.broken").isFile)
        store.add(session("x", 1, Triple("a", 1, true)))
        assertEquals(1, ProgressStore(file).sessions.value.size)
    }

    @Test
    fun statistics() {
        val sessions = listOf(
            session("was-ist-das", 10, Triple("kanne", 1, true), Triple("tanne", 2, true), Triple("hose", 3, false)),
            session("was-ist-das", 20, Triple("kanne", 1, true), Triple("hose", 2, true), Triple("tanne", 1, true)),
            session("hoer-genau", 15, Triple("kanne", 1, true)),
        )
        assertEquals("a star for each solved round", 6, ProgressStats.totalStars(sessions))
        val games = ProgressStats.perGame(sessions)
        assertEquals(listOf("was-ist-das", "hoer-genau"), games.map { it.gameId })
        assertEquals(2, games[0].sessions)
        assertEquals(3f / 6f, games[0].firstTryRate, 1e-6f)
        val hardest = ProgressStats.hardestWords(sessions, "was-ist-das")
        assertEquals(listOf("hose", "tanne"), hardest.map { it.itemId })
    }
}
