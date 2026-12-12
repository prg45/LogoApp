package de.logoapp

import de.logoapp.core.game.GameModule
import de.logoapp.game.bilderkino.BilderKinoGame
import de.logoapp.game.bildertafel.BildertafelGame
import de.logoapp.game.hoergenau.HoerGenauGame
import de.logoapp.game.silbentrommel.SilbenTrommelGame
import de.logoapp.game.wasistdas.WasIstDasGame

/** All games of the app, in their default order on the start screen. Add new games here. */
object GameRegistry {
    val games: List<GameModule> = listOf(
        BildertafelGame,
        BilderKinoGame,
        HoerGenauGame,
        WasIstDasGame,
        SilbenTrommelGame,
    )

    fun byId(id: String): GameModule? = games.firstOrNull { it.id == id }
}
