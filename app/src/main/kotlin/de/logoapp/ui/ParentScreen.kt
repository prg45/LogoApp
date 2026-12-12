package de.logoapp.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.GameRegistry
import de.logoapp.core.speech.SpeakerStatus
import kotlinx.coroutines.launch
import java.util.Locale

/** Parent area: settings and progress for the adult. Only reachable through the parent gate. */
@Composable
fun ParentScreen(app: AppViewModel) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val status by app.speaker.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 900.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Elternbereich", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.weight(1f))
                Button(onClick = app::home) { Text("Fertig") }
            }

            Section("Sprachausgabe") {
                Text(
                    when (status) {
                        SpeakerStatus.INITIALIZING -> "Die Sprachausgabe startet …"
                        SpeakerStatus.READY -> "Die deutsche Sprachausgabe ist bereit."
                        SpeakerStatus.MISSING_GERMAN_VOICE ->
                            "Es ist keine deutsche Stimme installiert. Bitte „Stimme installieren“ antippen."
                        SpeakerStatus.UNAVAILABLE ->
                            "Es wurde keine Sprachausgabe gefunden. Bitte in den Android-Einstellungen " +
                                "eine Sprachausgabe (z. B. „Sprachausgabe von Google“) installieren."
                    },
                )
                Text("Sprechtempo: ${String.format(Locale.GERMANY, "%.2f", settings.speechRate)}")
                Slider(
                    value = settings.speechRate,
                    onValueChange = { app.settings.setSpeechRate(it); app.speaker.rate = it },
                    valueRange = 0.5f..1.2f,
                    steps = 6,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { scope.launch { app.speaker.say("Hallo! Ich bin deine Übungs-App. Kanne, Tanne.") } }) {
                        Text("Probe hören")
                    }
                    OutlinedButton(onClick = { context.tryStart(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }) {
                        Text("Stimme installieren")
                    }
                    OutlinedButton(onClick = { context.tryStart(Intent("com.android.settings.TTS_SETTINGS")) }) {
                        Text("Einstellungen")
                    }
                }
            }

            Section("Runden pro Spiel") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (n in listOf(4, 6, 8, 10)) {
                        FilterChip(
                            selected = settings.roundsPerGame == n,
                            onClick = { app.settings.setRounds(n) },
                            label = { Text("$n", style = MaterialTheme.typography.titleLarge) },
                        )
                    }
                }
            }

            for (game in GameRegistry.games) {
                val sets = game.wordSets(app.content.pack)
                val selected = app.wordSetFor(game)?.id
                Section("Wörter für „${game.title}“") {
                    Text(game.description, style = MaterialTheme.typography.bodyMedium)
                    for (set in sets) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = set.id == selected,
                                    onClick = { app.settings.setWordSet(game.id, set.id) },
                                    role = Role.RadioButton,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = set.id == selected, onClick = null)
                            Text(set.title, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            Section("Heute gespielt") {
                if (app.history.isEmpty()) {
                    Text("Noch nichts gespielt, seit die App geöffnet wurde.")
                } else {
                    for ((game, result) in app.history) {
                        Text(
                            "${game.title}: ${result.rounds.size} Runden, " +
                                "davon ${result.firstTryCorrect} beim ersten Versuch richtig.",
                        )
                    }
                }
            }

            Section("Tipps") {
                Text(
                    "• Den Elternbereich öffnen Sie, indem Sie das Zahnrad auf dem Startbildschirm " +
                        "3 Sekunden gedrückt halten.\n" +
                        "• Damit Ihr Kind die App nicht versehentlich verlässt, können Sie sie mit der " +
                        "Android-Funktion „App anheften“ (Einstellungen › Sicherheit) festhalten.\n" +
                        "• Die App speichert keine Aufnahmen und hat keinen Internetzugriff.",
                )
            }

            Section("Über diese App") {
                Text(
                    "Bilder: Twemoji, © Twitter, Inc. und weitere Mitwirkende, " +
                        "lizenziert unter CC BY 4.0 (creativecommons.org/licenses/by/4.0).",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

private fun Context.tryStart(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // Nothing to open on this device; the status text already explains what to do.
    }
}
