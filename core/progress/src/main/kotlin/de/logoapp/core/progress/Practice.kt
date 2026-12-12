package de.logoapp.core.progress

/** How much practice a word still needs in one game, worked out from the stored sessions. */
data class WordNeed(
    /** 0 = recently always right on the first try, 1 = recently never solved. */
    val difficulty: Float,
    /** Rounds played with this word in this game (judged sessions only). */
    val rounds: Int,
) {
    /** Played often enough and recently always right on the first try. */
    val mastered: Boolean get() = rounds >= PracticeStats.MASTERED_AFTER && difficulty == 0f
}

object PracticeStats {
    /** Weights of a word's last rounds, most recent first: recent rounds count most. */
    private val RECENCY = floatArrayOf(1f, 0.6f, 0.4f, 0.25f)
    const val MASTERED_AFTER = 3

    /**
     * Practice need per word for [gameId]. Each of a word's last four rounds scores
     * 0 (right on the first try), 0.5 (solved after more tries) or 1 (not solved);
     * the difficulty is their average, weighted by recency. Sessions that were not
     * judged (mode „Nur üben“) carry no information and are skipped.
     */
    fun needs(sessions: List<SessionRecord>, gameId: String): Map<String, WordNeed> {
        val byWord = sessions
            .filter { it.gameId == gameId && it.judged }
            .sortedBy { it.startedAt }
            .flatMap { it.rounds }
            .groupBy { it.itemId }
        return byWord.mapValues { (_, rounds) ->
            val recent = rounds.asReversed().take(RECENCY.size)
            var sum = 0f
            var weights = 0f
            recent.forEachIndexed { i, r ->
                val score = when {
                    r.firstTry -> 0f
                    r.solved -> 0.5f
                    else -> 1f
                }
                sum += RECENCY[i] * score
                weights += RECENCY[i]
            }
            WordNeed(difficulty = sum / weights, rounds = rounds.size)
        }
    }
}
