package de.logoapp

import de.logoapp.core.game.GameModule
import de.logoapp.game.hoergenau.HoerGenauGame
import de.logoapp.game.silbentrommel.SilbenTrommelGame
import de.logoapp.game.wasistdas.WasIstDasGame

/** All games of the app, in the order they appear on the start screen. Add new games here. */
object GameRegistry {
    val games: List<GameModule> = listOf(
        HoerGenauGame,
        WasIstDasGame,
        SilbenTrommelGame,
    )

    fun byId(id: String): GameModule? = games.firstOrNull { it.id == id }
}
