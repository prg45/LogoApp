package de.logoapp.core.game

import kotlin.math.ceil
import kotlin.random.Random

/**
 * What the child found hard before in one game: difficulty per item id
 * (0 = easy, 1 = never solved). Words not in [difficulty] were never played.
 */
class Practice(
    private val difficulty: Map<String, Float> = emptyMap(),
    private val mastered: Set<String> = emptySet(),
) {
    /** How likely a word is chosen, relative to a word with no history (1.0). */
    fun weight(itemId: String): Double {
        val d = difficulty[itemId] ?: return NEW_WORD
        if (itemId in mastered) return MASTERED
        return 1.0 + 4.0 * d
    }

    fun isHard(itemId: String): Boolean = (difficulty[itemId] ?: 0f) >= HARD

    companion object {
        /** No history: every word is equally likely. */
        val NONE = Practice()

        /** Words never played come a little sooner, so that the whole set gets introduced. */
        const val NEW_WORD = 1.2
        /** Mastered words still come, just less often: easy successes keep children motivated. */
        const val MASTERED = 0.5
        const val HARD = 0.5f
    }
}

/**
 * Chooses the words of a session. Hard words come more often, but every session
 * stays mostly winnable:
 * - a word is used at most as often as an even spread needs; a hard word once more;
 * - at most half of the rounds are hard words, and the first round is not one;
 * - the same group (word or minimal pair) is never played twice in a row, and
 *   a repeated word waits at least two rounds.
 * Without history this spreads the rounds evenly over all words, as before.
 */
object PracticePlanner {

    /** A possible round: [itemId] is the word practised, [group] what must not come twice in a row. */
    data class Candidate<T>(val value: T, val itemId: String, val group: String = itemId)

    fun <T> plan(
        candidates: List<Candidate<T>>,
        count: Int,
        practice: Practice = Practice.NONE,
        random: Random = Random,
    ): List<T> {
        require(candidates.isNotEmpty()) { "No words to play with" }
        // Choosing round by round can run into a corner (e.g. only one pair left, but it was
        // just played). Then a few more tries are made and the plan breaking the fewest rules wins.
        var best: Attempt<T>? = null
        repeat(ATTEMPTS) {
            val attempt = attempt(candidates, count, practice, random)
            if (best == null || attempt.penalty < best!!.penalty) best = attempt
            if (attempt.penalty == 0) return attempt.plan
        }
        return best!!.plan
    }

    private const val ATTEMPTS = 30

    private class Attempt<T>(val plan: List<T>, val penalty: Int)

    private fun <T> attempt(
        candidates: List<Candidate<T>>,
        count: Int,
        practice: Practice,
        random: Random,
    ): Attempt<T> {
        val words = candidates.map { it.itemId }.distinct()
        val evenShare = ceil(count.toDouble() / words.size).toInt()
        val maxHard = (count + 1) / 2

        val uses = mutableMapOf<String, Int>()
        val picked = mutableListOf<Candidate<T>>()
        var hardRounds = 0
        var penalty = 0

        fun limit(c: Candidate<T>) = evenShare + if (practice.isHard(c.itemId)) 1 else 0
        fun underLimit(c: Candidate<T>) = (uses[c.itemId] ?: 0) < limit(c)
        fun notSameGroup(c: Candidate<T>) = picked.lastOrNull()?.group != c.group
        fun spaced(c: Candidate<T>) = picked.takeLast(2).none { it.itemId == c.itemId }
        fun hardAllowed(c: Candidate<T>) =
            !practice.isHard(c.itemId) || (picked.isNotEmpty() && hardRounds < maxHard)

        // Rules from strict to loose: if nothing fits, the least important rule is dropped first.
        val rules = listOf<(Candidate<T>) -> Boolean>(
            { c -> underLimit(c) && notSameGroup(c) && spaced(c) && hardAllowed(c) },
            { c -> underLimit(c) && notSameGroup(c) && spaced(c) },
            { c -> underLimit(c) && notSameGroup(c) },
            { c -> notSameGroup(c) },
            { _ -> true },
        )

        repeat(count) {
            val (level, eligible) = rules.withIndex().firstNotNullOf { (i, rule) ->
                candidates.filter(rule).ifEmpty { null }?.let { i to it }
            }
            // Small sets cannot always keep the soft rules; only the loose levels count against a plan.
            if (level >= 3) penalty += level
            val choice = weightedPick(eligible, practice, random)
            picked += choice
            uses[choice.itemId] = (uses[choice.itemId] ?: 0) + 1
            if (practice.isHard(choice.itemId)) hardRounds++
        }
        return Attempt(picked.map { it.value }, penalty)
    }

    private fun <T> weightedPick(options: List<Candidate<T>>, practice: Practice, random: Random): Candidate<T> {
        val weights = options.map { practice.weight(it.itemId) }
        var r = random.nextDouble() * weights.sum()
        options.forEachIndexed { i, c ->
            r -= weights[i]
            if (r < 0) return c
        }
        return options.last()
    }
}
