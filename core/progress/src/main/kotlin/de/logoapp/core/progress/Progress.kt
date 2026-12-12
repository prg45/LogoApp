package de.logoapp.core.progress

import kotlinx.serialization.Serializable

/** One finished (or ended early) game session, as stored on the device. */
@Serializable
data class SessionRecord(
    val gameId: String,
    val wordSetId: String,
    /** Start of the session, milliseconds since 1970 (UTC). */
    val startedAt: Long,
    val rounds: List<RoundRecord>,
    /** True if the child played all planned rounds. */
    val completed: Boolean = true,
    /** False if every answer was accepted (mode „Nur üben“): such sessions say nothing about difficulty. */
    val judged: Boolean = true,
) {
    /** A star for every round the child solved (also after a second try). */
    val stars: Int get() = rounds.count { it.solved }
}

@Serializable
data class RoundRecord(
    val itemId: String,
    val attempts: Int,
    val solved: Boolean,
) {
    val firstTry: Boolean get() = solved && attempts == 1
}

@Serializable
internal data class ProgressFile(
    val version: Int = 1,
    val sessions: List<SessionRecord> = emptyList(),
)

/** Figures for the parent area, per game. */
data class GameSummary(
    val gameId: String,
    val sessions: Int,
    val rounds: Int,
    val firstTryRate: Float,
    val lastPlayed: Long,
)

/** How a single word went in one game. */
data class WordSummary(
    val itemId: String,
    val rounds: Int,
    val firstTry: Int,
) {
    val firstTryRate: Float get() = if (rounds == 0) 0f else firstTry.toFloat() / rounds
}

/** Pure functions over the stored sessions (easy to test). */
object ProgressStats {
    fun totalStars(sessions: List<SessionRecord>): Int = sessions.sumOf { it.stars }

    fun perGame(sessions: List<SessionRecord>): List<GameSummary> =
        sessions.groupBy { it.gameId }.map { (gameId, list) ->
            val rounds = list.flatMap { it.rounds }
            GameSummary(
                gameId = gameId,
                sessions = list.size,
                rounds = rounds.size,
                firstTryRate = if (rounds.isEmpty()) 0f else rounds.count { it.firstTry }.toFloat() / rounds.size,
                lastPlayed = list.maxOf { it.startedAt },
            )
        }.sortedByDescending { it.lastPlayed }

    fun perWord(sessions: List<SessionRecord>, gameId: String): List<WordSummary> =
        sessions.filter { it.gameId == gameId }
            .flatMap { it.rounds }
            .groupBy { it.itemId }
            .map { (id, rounds) -> WordSummary(id, rounds.size, rounds.count { it.firstTry }) }

    /** Words that were hardest (lowest first-try rate), considering only words played at least [minRounds] times. */
    fun hardestWords(sessions: List<SessionRecord>, gameId: String, minRounds: Int = 2, limit: Int = 5): List<WordSummary> =
        perWord(sessions, gameId)
            .filter { it.rounds >= minRounds && it.firstTryRate < 1f }
            .sortedWith(compareBy<WordSummary> { it.firstTryRate }.thenByDescending { it.rounds })
            .take(limit)
}
