package de.logoapp.game.bilderkino

import de.logoapp.core.game.Phrases
import de.logoapp.core.game.say
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.game.Capability
import de.logoapp.core.game.FreePlayScaffold
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.PictureBoard
import de.logoapp.core.game.SessionResult
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.model.WordSet
import de.logoapp.core.ui.HelpButton
import de.logoapp.core.ui.LogoColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import de.logoapp.core.ui.R as UiR

/**
 * Game E: like the picture board, but a picture can have a video (YouTube or a file on the
 * tablet). The app says the word, then plays the video on the whole screen; when it ends,
 * the pictures come back.
 */
object BilderKinoGame : GameModule {
    override val id = "bilder-kino"
    override val title = "Bilder-Kino"
    override val description =
        "Wie die Bildertafel, aber zu einem Bild kann ein Video gehören (YouTube oder ein Video auf dem " +
            "Tablet). Die App sagt das Wort und zeigt dann das Video; danach kommen die Bilder zurück. " +
            "Bilder mit Video haben ein ▶-Zeichen."
    override val icon = UiR.drawable.emoji_cinema
    override val requires = setOf(Capability.SPEECH_OUTPUT)
    override val freePlay = true
    override val hasParentSettings = true
    override val parentSettingsTitle = "Videos zuordnen"

    override fun wordSets(pack: ContentPack): List<WordSet> = pack.wordSets.filter { it.items.isNotEmpty() && it.isFor(id) }

    @Composable
    override fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit) {
        val context = LocalContext.current
        val store = remember { VideoStore(context) }
        val videos by store.videos.collectAsStateWithLifecycle()
        val items = remember(session) { session.content.pack.itemsOf(session.wordSet) }
        val scope = rememberCoroutineScope()
        var active by remember { mutableStateOf<String?>(null) }
        var playing by remember { mutableStateOf<Video?>(null) }
        var talking by remember { mutableStateOf<Job?>(null) }

        LaunchedEffect(Unit) { session.speaker.say(session.phrases, Phrases.KINO_TAP) }

        val video = playing
        if (video != null) {
            // The picture stays highlighted afterwards, so it is clear what the child chose.
            VideoPlayer(video, onClose = { playing = null })
            return
        }
        FreePlayScaffold(onQuit = { session.speaker.stop(); onQuit() }) {
            PictureBoard(
                items, session.content, active,
                onTap = { item ->
                    talking?.cancel()
                    session.speaker.stop()
                    active = item.id
                    talking = scope.launch {
                        session.speaker.say(item.word)
                        val v = videos[item.id]
                        if (v != null && active == item.id) playing = v
                    }
                },
                badge = { item ->
                    if (item.id in videos) {
                        Image(painterResource(UiR.drawable.emoji_play), contentDescription = "mit Video", modifier = Modifier.size(44.dp))
                    }
                },
            )
        }
    }

    private const val VIDEO_HELP = """
Im Bilder-Kino tippt dein Kind auf ein Bild, die App sagt das Wort und spielt danach das Video dazu ab. Ohne Video sagt sie nur das Wort.

„YouTube durchsuchen“ öffnet eine YouTube-Suche mit dem Wort. Spiele ein Video an und tippe auf „Dieses Video nehmen“.

„Link einfügen“: In der YouTube-App bei einem Video auf „Teilen“ › „Link kopieren“ tippen und den Link hier einfügen.

„Video vom Tablet“: ein gespeichertes Video, z. B. selbst gefilmt (die Katze der Nachbarin, das Auto vor dem Haus). Das geht ohne Internet und ohne Werbung.

YouTube-Videos laufen im eingebetteten YouTube-Player, ohne Untertitel. Manche Videos erlauben das Einbetten nicht, und vor manchen zeigt YouTube Werbung. Tippen im Video ist gesperrt, damit dein Kind nicht zu anderen Videos gelangt. Darum jedes Video einmal mit „Testen“ ansehen.

Das Video schließt sich am Ende selbst. Vorher schließt es, wenn man 1,5 Sekunden lang irgendwo auf den Bildschirm drückt.
"""

    @Composable
    override fun ParentSettings(items: List<Item>, content: ContentRepository) {
        val context = LocalContext.current
        val store = remember { VideoStore(context) }
        val videos by store.videos.collectAsStateWithLifecycle()
        var linkFor by remember { mutableStateOf<Item?>(null) }
        var searchFor by remember { mutableStateOf<Item?>(null) }
        var fileFor by remember { mutableStateOf<Item?>(null) }
        var preview by remember { mutableStateOf<Video?>(null) }

        val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            val item = fileFor
            fileFor = null
            if (uri == null || item == null) return@rememberLauncherForActivityResult
            // Keep the right to read the file after the app restarts.
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Video"
            store.set(item.id, Video.File(uri.toString(), name))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Videos", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            HelpButton("Videos im Bilder-Kino", VIDEO_HELP)
        }
        Text(
            "Zu jedem Bild kann ein Video gehören: ein YouTube-Video (braucht Internet; über „YouTube durchsuchen“ " +
                "finden oder als Link aus der YouTube-App einfügen) oder ein Video, " +
                "das auf dem Tablet gespeichert ist (z. B. selbst gefilmt; geht ohne Internet). " +
                "YouTube-Videos laufen im eingebetteten YouTube-Player; manche Videos erlauben das nicht, " +
                "und vor manchen zeigt YouTube Werbung (die dann ganz durchläuft, weil Tippen im Video gesperrt ist). " +
                "Bitte jedes Video einmal mit „Testen“ ansehen. Ein Video schließt sich am Ende selbst; " +
                "vorher schließt es, wenn man 1,5 Sekunden lang irgendwo auf den Bildschirm drückt.",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (items.isEmpty()) Text("Bitte zuerst Wörter für „$title“ auswählen.")
        for (item in items) {
            val video = videos[item.id]
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    remember(item.image) { content.image(item).asImageBitmap() },
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(item.word, style = MaterialTheme.typography.titleMedium)
                    Text(
                        video?.label ?: "Kein Video – die App sagt nur das Wort.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LogoColors.Muted,
                    )
                }
                OutlinedButton(onClick = { searchFor = item }) { Text("YouTube durchsuchen") }
                OutlinedButton(onClick = { linkFor = item }) { Text("Link einfügen") }
                OutlinedButton(onClick = { fileFor = item; pickFile.launch(arrayOf("video/*")) }) { Text("Video vom Tablet") }
                if (video != null) {
                    TextButton(onClick = { preview = video }) { Text("Testen") }
                    TextButton(onClick = { store.set(item.id, null) }) { Text("Entfernen") }
                }
            }
        }

        linkFor?.let { item ->
            YouTubeLinkDialog(
                word = item.word,
                initial = (videos[item.id] as? Video.YouTube)?.let { "https://youtu.be/${it.id}" } ?: "",
                onDismiss = { linkFor = null },
                onSave = { id -> store.set(item.id, Video.YouTube(id)); linkFor = null },
            )
        }
        searchFor?.let { item ->
            Dialog(
                onDismissRequest = { searchFor = null },
                properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false),
            ) {
                YouTubeSearch(
                    word = item.word,
                    onPick = { video -> store.set(item.id, video); searchFor = null },
                    onCancel = { searchFor = null },
                )
            }
        }
        preview?.let { video ->
            Dialog(onDismissRequest = { preview = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                VideoPlayer(video, onClose = { preview = null })
            }
        }
    }
}

@Composable
private fun YouTubeLinkDialog(word: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val id = YouTubeLinks.videoId(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("YouTube-Video für „$word“") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "In der YouTube-App beim Video auf „Teilen“ › „Link kopieren“ tippen und den Link hier einfügen.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Link, z. B. https://youtu.be/…") },
                    singleLine = true,
                    isError = text.isNotBlank() && id == null,
                    supportingText = {
                        Text(if (text.isBlank()) "" else if (id == null) "Das ist kein YouTube-Link." else "Video erkannt ($id).")
                    },
                )
            }
        },
        confirmButton = { TextButton(enabled = id != null, onClick = { id?.let(onSave) }) { Text("Speichern") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}
