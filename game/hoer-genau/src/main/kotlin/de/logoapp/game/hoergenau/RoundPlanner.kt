package de.logoapp.game.hoergenau

import de.logoapp.core.model.Item
import kotlin.random.Random

/** One round: two pictures, one of which is named by the app. */
data class Round(val left: Item, val right: Item, val target: Item) {
    val other: Item get() = if (target == left) right else left
}

object RoundPlanner {
    /**
     * Plans [count] rounds from [pairs]. Every pair is used before any pair repeats,
     * both words of a pair are asked about equally often, and the position of the
     * right answer (left/right) is random.
     */
    fun plan(pairs: List<Pair<Item, Item>>, count: Int, random: Random = Random): List<Round> {
        require(pairs.isNotEmpty()) { "No minimal pairs to play with" }
        val rounds = mutableListOf<Round>()
        // Ask about the first word of each pair in one pass and about the second in the next.
        var askFirst = random.nextBoolean()
        while (rounds.size < count) {
            var order = pairs.shuffled(random)
            // Avoid playing the same pair twice in a row across passes.
            if (rounds.isNotEmpty() && order.size > 1 && order.first().toList().contains(rounds.last().target)) {
                order = order.drop(1) + order.first()
            }
            for ((a, b) in order) {
                if (rounds.size == count) break
                val target = if (askFirst) a else b
                val (left, right) = if (random.nextBoolean()) a to b else b to a
                rounds += Round(left, right, target)
            }
            askFirst = !askFirst
        }
        return rounds
    }
}
