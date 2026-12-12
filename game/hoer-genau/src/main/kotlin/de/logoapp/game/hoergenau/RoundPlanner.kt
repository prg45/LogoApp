package de.logoapp.game.hoergenau

import de.logoapp.core.game.Practice
import de.logoapp.core.game.PracticePlanner
import de.logoapp.core.model.Item
import kotlin.random.Random

/** One round: two pictures, one of which is named by the app. */
data class Round(val left: Item, val right: Item, val target: Item) {
    val other: Item get() = if (target == left) right else left
}

object RoundPlanner {
    /**
     * Plans [count] rounds from [pairs]. Either word of a pair can be the one asked for;
     * words the child found hard come more often (see [PracticePlanner]). The same pair
     * never comes twice in a row, and the position of the right answer is random.
     */
    fun plan(
        pairs: List<Pair<Item, Item>>,
        count: Int,
        practice: Practice = Practice.NONE,
        random: Random = Random,
    ): List<Round> {
        require(pairs.isNotEmpty()) { "No minimal pairs to play with" }
        val candidates = pairs.flatMap { (a, b) ->
            val group = "${a.id}|${b.id}"
            listOf(
                PracticePlanner.Candidate(Triple(a, b, a), a.id, group),
                PracticePlanner.Candidate(Triple(a, b, b), b.id, group),
            )
        }
        return PracticePlanner.plan(candidates, count, practice, random).map { (a, b, target) ->
            val (left, right) = if (random.nextBoolean()) a to b else b to a
            Round(left, right, target)
        }
    }
}
