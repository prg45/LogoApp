package de.logoapp.ui

import android.Manifest
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.GameRegistry
import de.logoapp.core.game.JudgingMode
import de.logoapp.core.progress.ProgressStats
import de.logoapp.core.ui.LogoColors
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt
import de.logoapp.core.speech.HeardWord
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.speech.RecognitionResult
import de.logoapp.core.speech.SpeakerStatus
import kotlinx.coroutines.launch
import java.util.Locale

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import de.logoapp.core.game.GameModule
import de.logoapp.core.ui.du
/** Pages of the parent area besides the four tabs. */
sealed interface ParentPage {
    data object Tabs : ParentPage
    data class WordList(val game: GameModule) : ParentPage
    data class GameSettings(val game: GameModule) : ParentPage
    /** The word pairs; opened from [game]'s card or word list. */
    data class Pairs(val game: GameModule?, val back: ParentPage = Tabs) : ParentPage
    /** Edit a word; [itemId] null adds a new one (offered for [forGame] or the board [forBoard] if given). */
    data class EditItem(
        val itemId: String?,
        val forGame: GameModule? = null,
        val back: ParentPage = Tabs,
        val forBoard: String? = null,
    ) : ParentPage
    /** The boards of a game such as „Bildertafel“. */
    data class Boards(val game: GameModule) : ParentPage
    data class EditBoard(val game: GameModule, val boardId: String) : ParentPage
}

enum class ParentTab(val title: String) { GENERAL("Allgemein"), GAMES("Spiele"), PICTURES("Bilder & Wörter"), PROGRESS("Fortschritt") }

/** Parent area: settings and progress for the adult. Only reachable through the parent gate. */
@Composable
fun ParentScreen(app: AppViewModel, initialTab: ParentTab = ParentTab.GENERAL, initialPage: ParentPage = ParentPage.Tabs) {
    var tab by remember { mutableStateOf(initialTab) }
    var page by remember { mutableStateOf(initialPage) }
    if (page != ParentPage.Tabs) BackHandler { page = ParentPage.Tabs }

    when (val p = page) {
        is ParentPage.WordList -> WordListPage(app, p.game, onBack = { page = ParentPage.Tabs }, onAddItem = {
            page = ParentPage.EditItem(null, p.game, back = p)
        }, onPairs = { page = ParentPage.Pairs(p.game, back = p) })
        is ParentPage.Pairs -> PairsPage(app, p.game, onBack = { page = p.back })
        is ParentPage.GameSettings -> SubPage("${p.game.parentSettingsTitle}: „${p.game.title}“", onBack = { page = ParentPage.Tabs }) {
            val pack by app.content.packs.collectAsStateWithLifecycle()
            val settings by app.settings.settings.collectAsStateWithLifecycle()
            val items = remember(pack, settings) { app.selectionFor(p.game, pack).map(pack::item) }
            p.game.ParentSettings(items, app.content)
        }
        is ParentPage.EditItem -> ItemEditor(app, p.itemId, p.forGame, onDone = { page = p.back }, forBoard = p.forBoard)
        is ParentPage.Boards -> BoardsPage(app, p.game, onBack = { page = ParentPage.Tabs }, onEdit = {
            page = ParentPage.EditBoard(p.game, it)
        })
        is ParentPage.EditBoard -> BoardEditor(app, p.game, p.boardId, onBack = { page = ParentPage.Boards(p.game) }, onAddItem = {
            page = ParentPage.EditItem(null, back = p, forBoard = p.boardId)
        })
        ParentPage.Tabs -> Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Elternbereich", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.weight(1f))
                Button(onClick = app::home) { Text("Fertig") }
            }
            PrimaryTabRow(selectedTabIndex = tab.ordinal, modifier = Modifier.padding(top = 12.dp)) {
                for (t in ParentTab.entries) {
                    Tab(selected = t == tab, onClick = { tab = t }, text = { Text(t.title, style = MaterialTheme.typography.titleMedium) })
                }
            }
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    ParentTab.GENERAL -> TabColumn { GeneralTab(app) }
                    ParentTab.GAMES -> TabColumn {
                        GamesTab(
                            app,
                            onWordList = { page = ParentPage.WordList(it) },
                            onSettings = { page = ParentPage.GameSettings(it) },
                            onPairs = { page = ParentPage.Pairs(it) },
                            onBoards = { page = ParentPage.Boards(it) },
                        )
                    }
                    ParentTab.PICTURES -> PicturesTab(app, onEdit = { page = ParentPage.EditItem(it) })
                    ParentTab.PROGRESS -> TabColumn { Section("Fortschritt") { ProgressOverview(app) } }
                }
            }
        }
    }
}

/** A scrolling column of sections, centred and not too wide for reading. */
@Composable
internal fun TabColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 1000.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) { content() }
    }
}

/** A page below the tabs, with a back button. */
@Composable
internal fun SubPage(title: String, onBack: () -> Unit, scroll: Boolean = true, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, top = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedButton(onClick = onBack) { Text("‹ Zurück") }
            Text(title, style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))
        if (scroll) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) { content() }
        } else {
            content()
        }
    }
}

@Composable
private fun GeneralTab(app: AppViewModel) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val status by app.speaker.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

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

    Section("Zuhören und Bewerten („Was ist das?“)") {
        ListeningSettings(app)
    }

    Section("Runden pro Übung") {
        Text("Gilt für die Übungsspiele (nicht für Bildertafel und Bilder-Kino).", style = MaterialTheme.typography.bodyMedium)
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

    Section("Wortauswahl in den Übungen") {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = settings.practiceHardWords,
                    onValueChange = { app.settings.setPracticeHardWords(it) },
                    role = Role.Switch,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Schwierige Wörter öfter üben", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = settings.practiceHardWords, onCheckedChange = null)
        }
        Text(
            "Wörter, die zuletzt schwerfielen, kommen öfter dran – höchstens in jeder zweiten " +
                "Runde, und nie gleich zu Beginn, damit ${du("dein", "Ihr")} Kind viele Erfolge erlebt. Wörter, die " +
                "sicher sitzen, kommen seltener. Ausgeschaltet kommen alle Wörter gleich oft dran. " +
                "Runden im Modus „Nur üben“ zählen dafür nicht.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    Section("Darstellung") {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = settings.showLabels, onValueChange = app.settings::setShowLabels, role = Role.Switch),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Wörter unter den Bildern zeigen", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = settings.showLabels, onCheckedChange = null)
        }
        Text(
            "Auf dem Startbildschirm und in „Bildertafel“ und „Bilder-Kino“. Kinder, die mit Schrift " +
                "noch nichts anfangen können, kommen mit Bildern allein oft besser zurecht.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Anrede im Elternbereich", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        for ((informal, label) in listOf(true to "Du", false to "Sie")) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = settings.informal == informal, onClick = { app.settings.setInformal(informal) }, role = Role.RadioButton),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = settings.informal == informal, onClick = null)
                Text(label, Modifier.padding(start = 8.dp))
            }
        }
    }

    Section("Tipps") {
        Text(
            du(
                "• Den Elternbereich öffnest du, indem du das Zahnrad auf dem Startbildschirm " +
                    "3 Sekunden gedrückt hältst.\n" +
                    "• Unter „Spiele“ legst du fest, welche Spiele auf dem Startbildschirm erscheinen " +
                    "und mit welchen Wörtern jedes Spiel spielt. Unter „Bilder & Wörter“ kannst du Bilder " +
                    "durch eigene Fotos ersetzen und neue Wörter (z. B. „Oma“, „Kita“) hinzufügen.\n" +
                    "• Damit dein Kind die App nicht versehentlich verlässt, kannst du sie mit der ",
                "• Den Elternbereich öffnen Sie, indem Sie das Zahnrad auf dem Startbildschirm " +
                    "3 Sekunden gedrückt halten.\n" +
                    "• Unter „Spiele“ legen Sie fest, welche Spiele auf dem Startbildschirm erscheinen " +
                    "und mit welchen Wörtern jedes Spiel spielt. Unter „Bilder & Wörter“ können Sie Bilder " +
                    "durch eigene Fotos ersetzen und neue Wörter (z. B. „Oma“, „Kita“) hinzufügen.\n" +
                    "• Damit Ihr Kind die App nicht versehentlich verlässt, können Sie sie mit der ",
            ) +
                "Android-Funktion „App anheften“ (Einstellungen › Sicherheit) festhalten. Zum " +
                "Fotografieren im Elternbereich das Anheften vorher lösen.\n" +
                "• Spracherkennung, Fotos und Fortschritt bleiben auf dem Tablet. Nur YouTube-Videos " +
                "im Bilder-Kino werden aus dem Internet geladen.",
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

@Composable
private fun ListeningSettings(app: AppViewModel) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val status by app.listener.status.collectAsStateWithLifecycle()
    val listening by app.listener.listening.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var testResult by remember { mutableStateOf<String?>(null) }
    val askMicrophone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        app.listener.refresh()
    }

    Text("Wer entscheidet, ob ein Wort richtig gesagt wurde?")
    for (mode in JudgingMode.entries) {
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(
                    selected = settings.judging == mode,
                    onClick = { app.settings.setJudging(mode) },
                    role = Role.RadioButton,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = settings.judging == mode, onClick = null)
            Text("${mode.title}: ${mode.description}", Modifier.padding(start = 8.dp))
        }
    }
    Text(
        "Hinweis: Die Spracherkennung ist für Erwachsenenstimmen gemacht und irrt sich bei Kindern öfter. " +
            "Sie hört nur auf die Wörter des Spiels; Aufnahmen werden nicht gespeichert.", // „Sie“ = die Spracherkennung
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        when (status) {
            ListenerStatus.INITIALIZING -> "Spracherkennung: wird vorbereitet (beim ersten Start bis zu einer Minute) …"
            ListenerStatus.READY -> "Spracherkennung: bereit."
            ListenerStatus.NO_PERMISSION -> "Spracherkennung: Die App darf das Mikrofon noch nicht benutzen."
            ListenerStatus.UNAVAILABLE -> "Spracherkennung: Auf diesem Gerät nicht verfügbar. Bitte „Begleitperson“ wählen."
        },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (status == ListenerStatus.NO_PERMISSION) {
            Button(onClick = { askMicrophone.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Mikrofon erlauben") }
        }
        Button(
            enabled = status == ListenerStatus.READY && !listening,
            onClick = {
                testResult = null
                scope.launch {
                    app.speaker.say("Sag ein Wort aus dem Spiel!")
                    val words = app.content.pack.items.map { it.word }
                    testResult = when (val r = app.listener.listen(words)) {
                        is RecognitionResult.Words -> r.words.joinToString(", ") {
                            val w = if (it.word == HeardWord.UNKNOWN) "(unbekannt)" else it.word
                            "$w – ${(it.confidence * 100).toInt()} %"
                        }
                        RecognitionResult.Silence -> "Nichts gehört."
                        is RecognitionResult.Failed -> "Fehler: ${r.reason}"
                    }
                }
            },
        ) { Text(if (listening) "Ich höre zu …" else "Mikrofon testen") }
    }
    testResult?.let { Text("Gehört: $it") }
}

@Composable
private fun ProgressOverview(app: AppViewModel) {
    val sessions by app.progress.sessions.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("EEE, d. MMM, HH:mm", Locale.GERMANY) }
    val pack = app.content.pack
    fun word(id: String) = runCatching { pack.item(id).word }.getOrDefault(id)
    fun gameTitle(id: String) = GameRegistry.byId(id)?.title ?: id

    if (sessions.isEmpty()) {
        Text("Noch keine Übung abgeschlossen. Der Fortschritt wird nur auf diesem Tablet gespeichert.")
        return
    }
    Text(
        "${sessions.size} Übungen, ${ProgressStats.totalStars(sessions)} Sterne. " +
            "Gespeichert nur auf diesem Tablet; gezählt werden zu Ende gespielte Übungen.",
    )
    for (g in ProgressStats.perGame(sessions)) {
        Text(
            "${gameTitle(g.gameId)}: ${g.sessions}× gespielt, ${g.rounds} Runden, " +
                "${(g.firstTryRate * 100).roundToInt()} % beim ersten Versuch richtig " +
                "(zuletzt ${dateFormat.format(Date(g.lastPlayed))}).",
            style = MaterialTheme.typography.bodyMedium,
        )
        val hardest = ProgressStats.hardestWords(sessions, g.gameId)
        if (hardest.isNotEmpty()) {
            Text(
                "    Fällt noch schwer: " + hardest.joinToString(", ") {
                    "${word(it.itemId)} (${it.firstTry} von ${it.rounds})"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = LogoColors.Muted,
            )
        }
    }
    Text("Letzte Übungen:", style = MaterialTheme.typography.labelLarge)
    for (session in sessions.takeLast(8).asReversed()) {
        val set = pack.wordSets.firstOrNull { it.id == session.wordSetId }?.title ?: session.wordSetId
        Text(
            "${dateFormat.format(Date(session.startedAt))} – ${gameTitle(session.gameId)} ($set): " +
                "${session.rounds.count { it.firstTry }} von ${session.rounds.size} beim ersten Versuch",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    OutlinedButton(onClick = { confirmClear = true }) { Text("Fortschritt löschen") }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Fortschritt löschen?") },
            text = { Text("Alle gespeicherten Übungen und Sterne werden gelöscht. Das kann nicht rückgängig gemacht werden.") },
            confirmButton = {
                TextButton(onClick = { app.progress.clear(); confirmClear = false }) { Text("Löschen") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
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
