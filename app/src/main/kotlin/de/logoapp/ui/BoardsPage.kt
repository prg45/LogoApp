package de.logoapp.ui

import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.core.game.GameModule
import de.logoapp.core.model.Board
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.ui.du
import de.logoapp.core.ui.R as UiR

/** The boards of [game] („Bildertafel“): add, rename, reorder, delete; each opens [onEdit]. */
@Composable
internal fun BoardsPage(app: AppViewModel, game: GameModule, onBack: () -> Unit, onEdit: (String) -> Unit) {
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val boards = remember(pack, settings) { app.boardsFor(game, pack) }
    var deleting by remember { mutableStateOf<Board?>(null) }
    val missingDefaults = remember(pack, boards) {
        Board.defaults(pack, game.id).filter { d -> boards.none { it.id == d.id } }
    }

    fun move(index: Int, by: Int) {
        val list = boards.toMutableList()
        list[index] = list[index + by].also { list[index + by] = list[index] }
        app.setBoards(list)
    }

    SubPage("Bildertafeln", onBack) {
        Text(
            du(
                "Im Spiel „${game.title}“ wählt dein Kind zuerst eine Tafel und dann ein Bild darauf. " +
                    "Jede Tafel hat einen Namen (die App sagt ihn beim Öffnen), ein eigenes Bild und eigene Bilder " +
                    "in eigener Reihenfolge. Gibt es nur eine Tafel, öffnet sie sich gleich.",
                "Im Spiel „${game.title}“ wählt Ihr Kind zuerst eine Tafel und dann ein Bild darauf. " +
                    "Jede Tafel hat einen Namen (die App sagt ihn beim Öffnen), ein eigenes Bild und eigene Bilder " +
                    "in eigener Reihenfolge. Gibt es nur eine Tafel, öffnet sie sich gleich.",
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val board = app.newBoard(game)
                app.setBoards(boards + board)
                onEdit(board.id)
            }) { Text("+ Neue Bildertafel") }
            for (d in missingDefaults) {
                OutlinedButton(onClick = { app.setBoards(boards + d) }) { Text("Vorlage hinzufügen: ${d.name}") }
            }
        }
        if (boards.isEmpty()) Text("Noch keine Bildertafel – das Spiel erscheint nicht auf dem Startbildschirm.", color = LogoColors.Retry)
        boards.forEachIndexed { index, board ->
            val icon = remember(board, pack) { board.iconItem(pack) }
            val count = remember(board, pack) { board.within(pack).items.size }
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    BoardIcon(app, icon, Modifier.size(72.dp))
                    Column(Modifier.weight(1f)) {
                        Text(board.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (count == 0) "Keine Bilder – wird nicht gezeigt" else "$count ${if (count == 1) "Bild" else "Bilder"}",
                            color = if (count == 0) LogoColors.Retry else LogoColors.Muted,
                        )
                    }
                    TextButton(enabled = index > 0, onClick = { move(index, -1) }) { Text("▲ nach vorne") }
                    TextButton(enabled = index < boards.lastIndex, onClick = { move(index, +1) }) { Text("▼ nach hinten") }
                    Button(onClick = { onEdit(board.id) }) { Text("Bearbeiten") }
                    TextButton(onClick = { deleting = board }) { Text("Löschen") }
                }
            }
        }
    }

    deleting?.let { board ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("„${board.name}“ löschen?") },
            text = { Text("Nur die Tafel wird gelöscht; ihre Bilder und Wörter bleiben erhalten.") },
            confirmButton = {
                TextButton(onClick = { app.setBoards(boards.filterNot { it.id == board.id }); deleting = null }) { Text("Löschen") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Abbrechen") } },
        )
    }
}

/**
 * One board: its name, its picture and its pictures (tap to choose, hold and drag to order).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoardEditor(app: AppViewModel, game: GameModule, boardId: String, onBack: () -> Unit, onAddItem: () -> Unit) {
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val boards = remember(pack, settings) { app.boardsFor(game, pack) }
    val board = boards.firstOrNull { it.id == boardId }
    if (board == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val candidates = remember(pack) { pack.items.filter(game::canUse).map { it.id } }
    val order = remember(pack, settings) { board.within(pack).items.toMutableStateList() }
    val selected = order.toSet()
    var name by remember(boardId) { mutableStateOf(board.name) }
    var choosingIcon by remember { mutableStateOf(false) }

    fun change(update: (Board) -> Board) = app.setBoards(boards.map { if (it.id == boardId) update(it) else it })
    fun save(ids: List<String>) = change { it.copy(items = ids) }

    val grid = rememberLazyGridState()
    val reorder = rememberGridReorder(grid, order, onDrop = ::save)

    SubPage("Bildertafel „${board.name}“", onBack, scroll = false) {
        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Adaptive(150.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            full {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BoardIcon(app, board.iconItem(pack), Modifier.size(96.dp))
                    OutlinedButton(onClick = { choosingIcon = true }) { Text("Bild der Tafel ändern") }
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (it.isNotBlank()) change { b -> b.copy(name = it.trim()) }
                        },
                        label = { Text("Name (sagt die App beim Öffnen)") },
                        singleLine = true,
                        isError = name.isBlank(),
                        modifier = Modifier.width(360.dp),
                    )
                }
            }
            full {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "${selected.size} Bilder auf dieser Tafel. Antippen zum Hinzufügen oder Entfernen; " +
                            "Bilder auf der Tafel gedrückt halten und ziehen, um die Reihenfolge zu ändern.",
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (set in game.wordSets(pack)) {
                            AssistChip(
                                onClick = { save(set.items.filter { it in candidates }) },
                                label = { Text("Vorlage: ${set.title}") },
                            )
                        }
                        AssistChip(onClick = { save(emptyList()) }, label = { Text("Keine") })
                        AssistChip(onClick = onAddItem, label = { Text("+ Neues Wort mit Foto") })
                    }
                }
            }
            for ((heading, ids) in listOf(
                "Auf der Tafel (${selected.size})" to order.toList(),
                "Weitere Bilder" to candidates.filter { it !in selected },
            )) {
                if (ids.isEmpty()) continue
                item(span = { GridItemSpan(maxLineSpan) }, key = heading) {
                    Text(heading, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
                }
                items(ids, key = { it }) { id ->
                    val on = id in selected
                    val moving = reorder.dragged == id
                    ChoiceTile(
                        items = listOf(pack.item(id)),
                        app = app,
                        selected = on,
                        onClick = { save(if (on) order - id else order + id) },
                        holdable = on,
                        modifier = with(reorder) {
                            Modifier.animateItem(placementSpec = if (moving) null else spring(visibilityThreshold = IntOffset.VisibilityThreshold))
                                .then(if (on) Modifier.dragged(id) else Modifier)
                        },
                        content = if (on) with(reorder) { Modifier.reorderable(id) } else Modifier,
                    )
                }
            }
        }
    }

    if (choosingIcon) {
        IconPicker(app, pack, current = board.icon, onPick = { id -> change { it.copy(icon = id) }; choosingIcon = false }, onDismiss = { choosingIcon = false })
    }
}

/** Choose the picture that stands for a board: any picture, own photos included. */
@Composable
private fun IconPicker(app: AppViewModel, pack: ContentPack, current: String?, onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bild der Tafel") },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 520.dp),
            ) {
                items(pack.items, key = { it.id }) { item ->
                    ChoiceTile(items = listOf(item), app = app, selected = item.id == current, onClick = { onPick(item.id) })
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text("Erstes Bild der Tafel nehmen") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

@Composable
private fun BoardIcon(app: AppViewModel, item: Item?, modifier: Modifier) {
    if (item != null) {
        Image(remember(item.image) { app.content.image(item).asImageBitmap() }, contentDescription = null, modifier = modifier)
    } else {
        Image(painterResource(UiR.drawable.emoji_board), contentDescription = null, modifier = modifier)
    }
}

private fun LazyGridScope.full(content: @Composable () -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
