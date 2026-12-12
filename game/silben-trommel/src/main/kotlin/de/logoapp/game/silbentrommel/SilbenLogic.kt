package de.logoapp.game.silbentrommel

import de.logoapp.core.game.Practice
import de.logoapp.core.game.PracticePlanner
import de.logoapp.core.model.Item
import kotlin.random.Random

object SilbenLogic {
    /** Picks [count] words; hard words come more often (see [PracticePlanner]), never twice in a row. */
    fun plan(items: List<Item>, count: Int, practice: Practice = Practice.NONE, random: Random = Random): List<Item> =
        PracticePlanner.plan(items.map { PracticePlanner.Candidate(it, it.id) }, count, practice, random)

    /** Syllables as the app speaks them during the demonstration: lower case, so they are not read as abbreviations. */
    fun spokenSyllables(item: Item): List<String> = item.syllables.map { it.lowercase() }
}
