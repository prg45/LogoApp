package de.logoapp.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.logoapp.AppViewModel
import de.logoapp.core.game.SessionResult
import de.logoapp.core.progress.ProgressStats
import de.logoapp.core.ui.EmojiButton
import de.logoapp.core.ui.StarBar
import de.logoapp.core.ui.R as UiR

@Composable
fun CelebrationScreen(app: AppViewModel, result: SessionResult) {
    val pop = remember { Animatable(0.2f) }
    LaunchedEffect(result) {
        pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 120f))
    }
    LaunchedEffect(result) {
        val stars = result.stars
        val total = ProgressStats.totalStars(app.progress.sessions.value)
        app.speaker.say(
            when (stars) {
                0 -> "Schön, dass du mitgespielt hast! Beim nächsten Mal sammeln wir Sterne."
                else -> "Super gemacht! Du hast $stars ${if (stars == 1) "Stern" else "Sterne"} gesammelt. " +
                    "Jetzt hast du schon $total ${if (total == 1) "Stern" else "Sterne"}!"
            },
        )
    }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterVertically),
    ) {
        Image(
            painter = painterResource(UiR.drawable.emoji_party),
            contentDescription = null,
            modifier = Modifier.size(280.dp).scale(pop.value),
        )
        StarBar(earned = result.stars, total = result.stars, starSize = 64.dp)
        EmojiButton(UiR.drawable.emoji_home, "Zurück zum Start", onClick = app::home, size = 140.dp)
    }
}
