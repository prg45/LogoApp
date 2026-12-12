package de.logoapp.core.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.logoapp.core.ui.EmojiButton
import de.logoapp.core.ui.Pulsing
import de.logoapp.core.ui.R
import de.logoapp.core.ui.StarBar
import de.logoapp.core.ui.TapBlocker

/**
 * Common frame for all games: home button, stars, a "listen again" button and the game area.
 * While [busy] (the app is talking), taps on the game area are ignored.
 */
@Composable
fun GameScaffold(
    starsEarned: Int,
    starsTotal: Int,
    busy: Boolean,
    onQuit: () -> Unit,
    onRepeat: (() -> Unit)?,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EmojiButton(R.drawable.emoji_home, "Zurück zum Start", onQuit, size = 72.dp)
            Spacer(Modifier.weight(1f))
            StarBar(starsEarned, starsTotal)
            Spacer(Modifier.weight(1f))
            if (onRepeat != null) {
                Pulsing(active = busy) {
                    EmojiButton(R.drawable.emoji_speaker, "Noch einmal hören", onRepeat, size = 96.dp, enabled = !busy)
                }
            } else {
                Spacer(Modifier.size(96.dp))
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
            if (busy) TapBlocker()
        }
    }
}
