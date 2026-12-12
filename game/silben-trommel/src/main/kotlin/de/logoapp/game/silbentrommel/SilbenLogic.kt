package de.logoapp.game.silbentrommel

import de.logoapp.core.model.Item
import kotlin.random.Random

object SilbenLogic {
    /** Picks [count] words; each word is used once before any word repeats, never twice in a row. */
    fun plan(items: List<Item>, count: Int, random: Random = Random): List<Item> {
        require(items.isNotEmpty()) { "No words to play with" }
        val result = mutableListOf<Item>()
        while (result.size < count) {
            var order = items.shuffled(random)
            if (result.isNotEmpty() && order.size > 1 && order.first() == result.last()) {
                order = order.drop(1) + order.first()
            }
            result += order.take(count - result.size)
        }
        return result
    }

    /** Syllables as the app speaks them during the demonstration: lower case, so they are not read as abbreviations. */
    fun spokenSyllables(item: Item): List<String> = item.syllables.map { it.lowercase() }
}
