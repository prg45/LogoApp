package de.logoapp.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.GameRegistry
import de.logoapp.core.game.ChoiceKind
import de.logoapp.core.game.GameModule
import de.logoapp.core.model.Article
import de.logoapp.core.model.Customization
import de.logoapp.core.model.ItemEdit
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.ui.HelpButton
import de.logoapp.core.ui.LogoColors
import kotlinx.coroutines.launch
import kotlin.math.max

/** Every word with its picture; tap one to change it, or add a new one. */
@Composable
internal fun PicturesTab(app: AppViewModel, onEdit: (String?) -> Unit) {
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val custom by app.content.customization.collectAsStateWithLifecycle()
    // Item id (or RESTORE_ALL) waiting for confirmation.
    var restoring by remember { mutableStateOf<String?>(null) }
    restoring?.let { id ->
        val all = id == RESTORE_ALL
        AlertDialog(
            onDismissRequest = { restoring = null },
            title = { Text(if (all) "Alle Originale wiederherstellen?" else "„${app.content.bundled.item(id).word}“ wiederherstellen?") },
            text = {
                Text(
                    if (all) "Alle mitgelieferten Wörter bekommen wieder ihr ausgeliefertes Bild und ihren Namen. Deine eigenen Fotos dafür werden gelöscht. Eigene neue Wörter bleiben."
                    else "Bild und Name werden wie ausgeliefert. Ein eigenes Foto für dieses Wort wird gelöscht.",
                )
            },
            confirmButton = {
                TextButton(onClick = { if (all) app.content.resetAll() else app.content.reset(id); restoring = null }) { Text("Wiederherstellen") }
            },
            dismissButton = { TextButton(onClick = { restoring = null }) { Text("Abbrechen") } },
        )
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 24.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "Tippe auf ein Bild, um es durch ein Foto zu ersetzen oder das Wort zu ändern. " +
                            "Fotos von echten Dingen aus dem Alltag deines Kindes (der eigene Becher, das Lieblingsauto) " +
                            "sind oft leichter zu verstehen als Zeichnungen. Welche Wörter ein Spiel benutzt, " +
                            "stellst du unter „Spiele“ ein.",
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { onEdit(null) }) { Text("+ Neues Wort mit Foto") }
                HelpButton("Bilder & Wörter", HelpTexts.PICTURES)
            }
        }
        if (custom.edits.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "${custom.edits.size} mitgelieferte ${if (custom.edits.size == 1) "Wort ist" else "Wörter sind"} geändert. " +
                            "Die ausgelieferten Bilder und Namen bleiben immer in der App und lassen sich jederzeit zurückholen: " +
                            "einzeln mit „↺ Original“ oder alle auf einmal.",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(onClick = { restoring = RESTORE_ALL }) { Text("Alle Originale wiederherstellen") }
                }
            }
        }
        items(pack.items, key = { it.id }) { item ->
            val changed = item.id in custom.edits || custom.added.any { it.id == item.id }
            Surface(onClick = { onEdit(item.id) }, shape = MaterialTheme.shapes.medium, color = LogoColors.Surface, shadowElevation = 2.dp) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        remember(item.image) { app.content.image(item).asImageBitmap() },
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    )
                    Text(item.word, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (item.id in custom.edits) {
                        TextButton(onClick = { restoring = item.id }) { Text("↺ Original") }
                    } else {
                        Text(
                            if (item.category == Customization.OWN_CATEGORY) "eigenes Wort" else " ",
                            style = MaterialTheme.typography.labelMedium,
                            color = LogoColors.Muted,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Changes a word (name, article, syllables, picture) or adds a new one ([itemId] null).
 * New words can be added straight to the games' lists.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ItemEditor(app: AppViewModel, itemId: String?, forGame: GameModule?, onDone: () -> Unit, forBoard: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pack = app.content.pack
    val original = itemId?.let { id -> pack.items.firstOrNull { it.id == id } }
    val bundled = itemId != null && app.content.isBundled(itemId)
    val edited = itemId != null && itemId in app.content.customization.value.edits

    var word by remember { mutableStateOf(original?.word ?: "") }
    var article by remember { mutableStateOf(original?.article) }
    var syllables by remember { mutableStateOf(original?.syllables?.joinToString("-") ?: "") }
    var syllablesTouched by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var cropping by remember { mutableStateOf<Bitmap?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    // Where a new word goes: games with one word list, and each board of games with boards.
    val itemGames = GameRegistry.games.filter { it.chooses == ChoiceKind.ITEMS && !it.usesBoards }
    val boardChoices = remember {
        GameRegistry.games.filter { it.usesBoards }.flatMap { game ->
            app.boardsFor(game).map { board -> (BOARD_CHOICE + board.id) to "${game.title}: ${board.name}" }
        }
    }
    val choices = itemGames.map { it.id to it.title } + boardChoices
    var useIn by remember {
        mutableStateOf(
            when {
                forBoard != null -> setOf(BOARD_CHOICE + forBoard)
                forGame != null -> setOf(forGame.id)
                else -> itemGames.filter { it.freePlay }.map { it.id }.toSet()
            },
        )
    }

    fun loaded(uri: Uri?) {
        if (uri == null) return
        val bitmap = Photos.load(context, uri)
        if (bitmap == null) problem = "Das Bild konnte nicht geöffnet werden." else cropping = bitmap
    }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) loaded(cameraUri)
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> loaded(uri) }
    val hasCamera = remember {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(context.packageManager) != null
    }

    cropping?.let { source ->
        PhotoCropper(source, onCancel = { cropping = null }, onDone = { photo = it; cropping = null })
        return
    }

    val title = when {
        itemId == null -> "Neues Wort"
        else -> "„${original?.word ?: itemId}“ ändern"
    }
    SubPage(title, onBack = onDone, help = HelpTexts.ITEM_EDITOR) {
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Column(Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = MaterialTheme.shapes.large, color = LogoColors.Surface, shadowElevation = 4.dp, modifier = Modifier.size(320.dp)) {
                    Box(Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                        val shown = photo?.asImageBitmap() ?: original?.let { remember(it.image) { app.content.image(it).asImageBitmap() } }
                        if (shown != null) {
                            Image(shown, contentDescription = null, modifier = Modifier.fillMaxSize())
                        } else {
                            Text("Noch kein Foto", color = LogoColors.Muted)
                        }
                    }
                }
                if (hasCamera) {
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        try {
                            cameraUri = Photos.cameraTarget(context).also { takePhoto.launch(it) }
                        } catch (_: ActivityNotFoundException) {
                            problem = "Die Kamera-App konnte nicht geöffnet werden. Ist die App angeheftet?"
                        }
                    }) { Text("Foto aufnehmen") }
                }
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Bild vom Tablet wählen") }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = word,
                    onValueChange = {
                        // Until the adult types syllables, they follow the word.
                        if (!syllablesTouched) syllables = it
                        word = it
                    },
                    label = { Text("Wort (so spricht die App es aus)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Artikel", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (a in Article.entries) {
                        FilterChip(selected = article == a, onClick = { article = a }, label = { Text(a.nominative) })
                    }
                    FilterChip(selected = article == null, onClick = { article = null }, label = { Text("ohne (z. B. „Oma“, „Ja“)") })
                }
                OutlinedTextField(
                    value = syllables,
                    onValueChange = { syllables = it; syllablesTouched = true },
                    label = { Text("Silben, mit Bindestrich getrennt (z. B. Ba-na-ne)") },
                    supportingText = { Text("Für die Silben-Trommel. ${Customization.syllablesOf(syllables, word.trim()).size} Silbe(n).") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(enabled = word.isNotBlank(), onClick = { scope.launch { app.speaker.say(word.trim()) } }) {
                        Text("Anhören")
                    }
                    val listenerReady = app.listener.status.collectAsStateWithLifecycle().value == ListenerStatus.READY
                    if (word.isNotBlank() && listenerReady && !app.listener.knows(word.trim())) {
                        Text(
                            "Die Spracherkennung kennt dieses Wort nicht. Bei „Was ist das?“ entscheidet bei diesem Wort die Begleitperson.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LogoColors.Muted,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (itemId == null) {
                    Text("Verwenden in", style = MaterialTheme.typography.labelLarge)
                    for ((key, label) in choices) {
                        val on = key in useIn
                        Row(
                            Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox) { useIn = if (it) useIn + key else useIn - key },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = on, onCheckedChange = null)
                            Text(label, Modifier.padding(start = 8.dp))
                        }
                    }
                }
                problem?.let { Text(it, color = LogoColors.Retry) }
                if (bundled && edited) OriginalPanel(app, itemId!!, onDone)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = word.isNotBlank() && (itemId != null || photo != null), onClick = {
                        save(app, itemId, original?.image, word.trim(), article, syllables, photo, bundled, useIn)
                        onDone()
                    }) { Text("Speichern") }
                    OutlinedButton(onClick = onDone) { Text("Abbrechen") }
                    if (itemId != null && !bundled) {
                        TextButton(onClick = { confirmDelete = true }) { Text("Wort löschen", color = LogoColors.Retry) }
                    }
                }
                if (itemId == null && photo == null) {
                    Text("Für ein neues Wort braucht es ein Foto oder Bild.", style = MaterialTheme.typography.bodyMedium, color = LogoColors.Muted)
                }
            }
        }
    }

    if (confirmDelete && itemId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("„$word“ löschen?") },
            text = { Text("Das Wort und sein Foto werden aus allen Spielen entfernt.") },
            confirmButton = { TextButton(onClick = { app.content.delete(itemId); confirmDelete = false; onDone() }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}

private fun save(
    app: AppViewModel,
    itemId: String?,
    currentImage: String?,
    word: String,
    article: Article?,
    syllablesText: String,
    photo: Bitmap?,
    bundled: Boolean,
    useIn: Set<String>,
) {
    val content = app.content
    val syllables = Customization.syllablesOf(syllablesText, word)
    val newImage = photo?.let(content::savePhoto)
    when {
        itemId == null -> {
            val id = content.add(word, article, syllables, newImage ?: return)
            for (game in GameRegistry.games.filter { it.id in useIn }) {
                app.settings.setList(game.id, app.selectionFor(game) + id)
            }
            for (game in GameRegistry.games.filter { it.usesBoards }) {
                val boards = app.boardsFor(game)
                if (boards.any { BOARD_CHOICE + it.id in useIn }) {
                    app.setBoards(boards.map { if (BOARD_CHOICE + it.id in useIn) it.copy(items = it.items + id) else it })
                }
            }
        }
        bundled -> {
            val original = content.bundled.item(itemId)
            val image = newImage ?: content.customization.value.edits[itemId]?.image
            val unchanged = image == null && word == original.word && article == original.article && syllables == original.syllables
            if (unchanged) content.reset(itemId) else content.edit(itemId, ItemEdit(word, article, syllables, image))
        }
        else -> content.changeAdded(itemId, word, article, syllables, newImage ?: currentImage ?: return)
    }
}

/** Choose the square part of a photo: drag to move, pinch to zoom. */
@Composable
private fun PhotoCropper(source: Bitmap, onCancel: () -> Unit, onDone: (Bitmap) -> Unit) {
    var bitmap by remember { mutableStateOf(source) }
    var zoom by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    // The square inside the frame (left, top, side in bitmap pixels), updated while drawing.
    val cropBox = remember { FloatArray(3) }

    SubPage("Bildausschnitt wählen", onBack = onCancel, scroll = false) {
        Row(Modifier.fillMaxSize().padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxSize().background(Color.Black)) {
                val w = constraints.maxWidth.toFloat()
                val h = constraints.maxHeight.toFloat()
                val frame = minOf(w, h) * 0.85f
                val base = frame / minOf(bitmap.width, bitmap.height)
                val scale = base * zoom
                // Keep the frame covered by the photo.
                fun clamp(o: Offset): Offset {
                    val maxX = (bitmap.width * scale - frame) / 2
                    val maxY = (bitmap.height * scale - frame) / 2
                    return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
                }
                val shownW = bitmap.width * scale
                val shownH = bitmap.height * scale
                val left = (w - shownW) / 2 + offset.x
                val top = (h - shownH) / 2 + offset.y
                val frameLeft = (w - frame) / 2
                val frameTop = (h - frame) / 2

                Canvas(
                    Modifier.fillMaxSize().pointerInput(bitmap) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(1f, 6f)
                            offset = clamp(offset + pan)
                        }
                    },
                ) {
                    drawImage(
                        image,
                        dstOffset = IntOffset(left.toInt(), top.toInt()),
                        dstSize = IntSize(shownW.toInt(), shownH.toInt()),
                    )
                    val shade = Color.Black.copy(alpha = 0.55f)
                    drawRect(shade, Offset(0f, 0f), Size(w, frameTop))
                    drawRect(shade, Offset(0f, frameTop + frame), Size(w, h - frameTop - frame))
                    drawRect(shade, Offset(0f, frameTop), Size(frameLeft, frame))
                    drawRect(shade, Offset(frameLeft + frame, frameTop), Size(w - frameLeft - frame, frame))
                    drawRect(Color.White, Offset(frameLeft, frameTop), Size(frame, frame), style = Stroke(4f))
                }
                // Remember the crop for the button below (pixels of the bitmap).
                cropBox[0] = (frameLeft - left) / scale
                cropBox[1] = (frameTop - top) / scale
                cropBox[2] = frame / scale
            }
            Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Mit einem Finger verschieben, mit zwei Fingern vergrößern. Das Bild im Rahmen wird verwendet.")
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    onDone(Photos.crop(bitmap, cropBox[0], cropBox[1], max(1f, cropBox[2])))
                }) { Text("Übernehmen") }
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { bitmap = Photos.rotate(bitmap) }) { Text("Drehen ↻") }
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onCancel) { Text("Abbrechen") }
                Text(
                    "Tipp: Das Ding möglichst groß, vor ruhigem Hintergrund und ohne andere Dinge fotografieren.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LogoColors.Muted,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}

/** Prefix of a board in the editor's „Verwenden in“ choices. */
private const val BOARD_CHOICE = "board:"

private const val RESTORE_ALL = "*"

/** For a changed bundled word: how it was shipped, and ways back to it (picture, name or both). */
@Composable
private fun OriginalPanel(app: AppViewModel, itemId: String, onDone: () -> Unit) {
    val original = app.content.bundled.item(itemId)
    val edit = app.content.customization.value.edits[itemId] ?: return
    val nameChanged = edit.word != original.word || edit.article != original.article || edit.syllables != original.syllables
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(
                remember(original.image) { app.content.image(original).asImageBitmap() },
                contentDescription = null,
                modifier = Modifier.size(80.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("So wurde es ausgeliefert: ${original.withArticle}", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (edit.image != null && nameChanged) {
                        OutlinedButton(onClick = { app.content.resetImage(itemId); onDone() }) { Text("Nur Bild wiederherstellen") }
                        OutlinedButton(onClick = { app.content.resetName(itemId); onDone() }) { Text("Nur Namen wiederherstellen") }
                    }
                    OutlinedButton(onClick = { app.content.reset(itemId); onDone() }) {
                        Text(
                            when {
                                edit.image != null && nameChanged -> "Bild und Namen wiederherstellen"
                                edit.image != null -> "Bild wiederherstellen"
                                else -> "Namen wiederherstellen"
                            },
                        )
                    }
                }
            }
        }
    }
}
