package de.logoapp.core.game

import kotlin.random.Random

/** Spoken feedback, shared by all games so that the app sounds consistent. */
object Phrases {
    private val praise = listOf("Super!", "Toll gemacht!", "Richtig!", "Prima!", "Klasse!", "Sehr gut!")
    private val encourage = listOf("Fast!", "Gut probiert!", "Noch einmal!")

    fun praise(random: Random = Random): String = praise.random(random)
    fun encourage(random: Random = Random): String = encourage.random(random)

    /** Spoken numbers for small counts, e.g. for syllables. */
    fun number(n: Int): String = when (n) {
        1 -> "eins"; 2 -> "zwei"; 3 -> "drei"; 4 -> "vier"; 5 -> "fünf"; 6 -> "sechs"
        else -> n.toString()
    }
}
