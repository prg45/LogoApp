package de.logoapp.ui

import de.logoapp.core.game.Phrases
import de.logoapp.core.game.say
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.GameRegistry
import de.logoapp.core.game.Capability
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.JudgingMode
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.speech.SpeakerStatus
import de.logoapp.core.ui.HoldToOpenButton
import de.logoapp.core.ui.LocalShowLabels
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.progress.ProgressStats
import de.logoapp.core.ui.R as UiR

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(app: AppViewModel) {
    val status by app.speaker.status.collectAsStateWithLifecycle()
    val sessions by app.progress.sessions.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val games = remember(settings, pack) { app.homeGames() }

    // Games that listen ask for the microphone the first time; without it, an adult judges.
    var pendingGame by remember { mutableStateOf<GameModule?>(null) }
    val askMicrophone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        app.listener.refresh()
        pendingGame?.let(app::start)
        pendingGame = null
    }
    fun start(game: GameModule) {
        val needsMic = Capability.MICROPHONE in game.requires &&
            app.settings.settings.value.judging == JudgingMode.AUTOMATIC &&
            app.listener.status.value == ListenerStatus.NO_PERMISSION
        if (needsMic) {
            pendingGame = game
            askMicrophone.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            app.start(game)
        }
    }

    LaunchedEffect(status) {
        if (status == SpeakerStatus.READY) app.speaker.say(app.settings.settings.value.phraseBook, Phrases.WELCOME)
    }

    Column(Modifier.fillMaxSize().padding(32.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("LogoApp", style = MaterialTheme.typography.displayMedium, color = LogoColors.Primary)
            Spacer(Modifier.weight(1f))
            StarCount(ProgressStats.totalStars(sessions))
            Spacer(Modifier.weight(1f))
            HoldToOpenButton(
                icon = UiR.drawable.emoji_gear,
                contentDescription = "Elternbereich (3 Sekunden gedrückt halten)",
                onOpen = app::openParents,
            )
        }
        if (status == SpeakerStatus.MISSING_GERMAN_VOICE || status == SpeakerStatus.UNAVAILABLE) {
            Text(
                "Hinweis für Erwachsene: Die Sprachausgabe ist nicht bereit. " +
                    "Bitte im Elternbereich (Zahnrad 3 Sekunden gedrückt halten) prüfen.",
                style = MaterialTheme.typography.bodyLarge,
                color = LogoColors.Text,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        Box(Modifier.fillMaxSize().padding(top = 24.dp), contentAlignment = Alignment.Center) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(32.dp),
                modifier = Modifier.widthIn(max = 1200.dp),
            ) {
                // Up to three games get big tiles; more games get smaller ones, so all fit on one screen.
                val tileSize = if (games.size <= 3) 320.dp else 260.dp
                games.forEachIndexed { index, game ->
                    GameTile(game, index, tileSize) { start(game) }
                }
            }
        }
    }
}

@Composable
private fun GameTile(game: GameModule, index: Int, size: Dp, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = LogoColors.TilePalette[index % LogoColors.TilePalette.size],
        shadowElevation = 6.dp,
        modifier = Modifier.size(size),
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(game.icon),
                contentDescription = null,
                modifier = Modifier.weight(1f).aspectRatio(1f),
            )
            if (LocalShowLabels.current) {
                Spacer(Modifier.height(12.dp))
                Text(
                    game.title,
                    style = if (size < 300.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                )
            }
        }
    }
}

/** The child's star collection: all stars ever earned. */
@Composable
private fun StarCount(stars: Int) {
    if (stars == 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(UiR.drawable.emoji_star),
            contentDescription = null,
            modifier = Modifier.size(56.dp),
        )
        Text(
            " $stars",
            style = MaterialTheme.typography.displayMedium,
            color = LogoColors.Secondary,
            modifier = Modifier.semantics { contentDescription = "$stars Sterne gesammelt" },
        )
    }
}
