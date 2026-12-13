package de.logoapp.ui

import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.GameRegistry
import de.logoapp.core.game.ChoiceKind
import de.logoapp.core.game.GameModule
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.ui.HelpButton
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.ui.R as UiR

/** Which games appear on the start screen, in which order, and with which words. */
@Composable
internal fun GamesTab(
    app: AppViewModel,
    onWordList: (GameModule) -> Unit,
    onSettings: (GameModule) -> Unit,
    onPairs: (GameModule) -> Unit = {},
    onBoards: (GameModule) -> Unit = {},
) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val ordered = settings.arrange(GameRegistry.games) { it.id }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Lege fest, welche Spiele dein Kind auf dem Startbildschirm sieht (und in welcher Reihenfolge) " +
                "und mit welchen Wörtern jedes Spiel spielt. Für jüngere Kinder eignen sich besonders " +
                "„Bildertafel“ und „Bilder-Kino“: Sie stellen keine Aufgaben.",
            modifier = Modifier.weight(1f),
        )
        HelpButton("Spiele", HelpTexts.GAMES)
    }
    ordered.forEachIndexed { index, game ->
        val visible = game.id !in settings.hiddenGames
        val count = remember(pack, settings) {
            if (game.usesBoards) app.playableBoards(game, pack).size else app.selectionFor(game, pack).size
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Image(painterResource(game.icon), contentDescription = null, modifier = Modifier.size(56.dp).alpha(if (visible) 1f else 0.4f))
                    Text(game.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(enabled = index > 0, onClick = { move(app, ordered, index, -1) }) { Text("▲ nach vorne") }
                    TextButton(enabled = index < ordered.lastIndex, onClick = { move(app, ordered, index, +1) }) { Text("▼ nach hinten") }
                }
                Row(
                    Modifier.fillMaxWidth().toggleable(
                        value = visible,
                        onValueChange = { app.settings.setGameVisible(game.id, it) },
                        role = Role.Switch,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Auf dem Startbildschirm zeigen", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = visible, onCheckedChange = null)
                }
                Text(game.description, style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val unit = when {
                        game.usesBoards -> if (count == 1) "Bildertafel" else "Bildertafeln"
                        game.chooses == ChoiceKind.PAIRS -> "Wortpaare"
                        else -> "Wörter"
                    }
                    Text(
                        if (count == 0) "Keine $unit ausgewählt – das Spiel erscheint nicht auf dem Startbildschirm."
                        else "$count $unit ausgewählt",
                        color = if (count == 0) LogoColors.Retry else LogoColors.Text,
                        modifier = Modifier.weight(1f),
                    )
                    if (game.usesBoards) {
                        Button(onClick = { onBoards(game) }) { Text("Bildertafeln bearbeiten") }
                    } else {
                        Button(onClick = { onWordList(game) }) { Text("$unit auswählen") }
                    }
                    if (game.hasParentSettings) OutlinedButton(onClick = { onSettings(game) }) { Text(game.parentSettingsTitle) }
                    if (game.usesPairs) OutlinedButton(onClick = { onPairs(game) }) { Text("Wortpaare bearbeiten") }
                }
            }
        }
    }
}

private fun move(app: AppViewModel, ordered: List<GameModule>, index: Int, by: Int) {
    val ids = ordered.map { it.id }.toMutableList()
    val other = index + by
    ids[index] = ids[other].also { ids[other] = ids[index] }
    app.settings.setHomeOrder(ids)
}

/** All words (or pairs) a game can use; tap to switch one on or off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordListPage(
    app: AppViewModel,
    game: GameModule,
    onBack: () -> Unit,
    onAddItem: () -> Unit,
    onPairs: () -> Unit = {},
) {
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val candidates = remember(pack) { app.candidatesFor(game, pack) }
    // The chosen words in the order the game shows them; changed locally while a tile is dragged.
    val order = remember(pack, settings) { app.selectionFor(game, pack).toMutableStateList() }
    val selected = order.toSet()
    val unit = if (game.chooses == ChoiceKind.PAIRS) "Wortpaare" else "Wörter"
    // Order only matters where the pictures are shown side by side; elsewhere rounds are drawn at random.
    val sortable = game.freePlay

    fun save(ids: List<String>) = app.settings.setList(game.id, ids)

    val grid = rememberLazyGridState()
    val reorder = rememberGridReorder(grid, order, onDrop = ::save)

    SubPage("$unit für „${game.title}“", onBack, scroll = false, help = HelpTexts.WORD_LIST) {
        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Adaptive(if (game.chooses == ChoiceKind.PAIRS) 260.dp else 150.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "${selected.size} von ${candidates.size} $unit ausgewählt. Antippen zum An- oder Abwählen. " +
                            (if (sortable) "Ausgewählte Bilder gedrückt halten und ziehen, um die Reihenfolge im Spiel zu ändern. " else "") +
                            "Vorlagen ersetzen die Auswahl.",
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (set in game.wordSets(pack)) {
                            AssistChip(onClick = { save(app.presetIds(game, set, pack)) }, label = { Text("Vorlage: ${set.title}") })
                        }
                        AssistChip(onClick = { save(order + candidates.filter { it !in selected }) }, label = { Text("Alle") })
                        AssistChip(onClick = { save(emptyList()) }, label = { Text("Keine") })
                        if (game.chooses == ChoiceKind.ITEMS) {
                            AssistChip(onClick = onAddItem, label = { Text("+ Neues Wort mit Foto") })
                        }
                        if (game.chooses == ChoiceKind.PAIRS) {
                            AssistChip(onClick = onPairs, label = { Text("+ Neues Wortpaar / Wortpaare bearbeiten") })
                        }
                    }
                }
            }
            // Chosen words first, the others below; a tap moves a word between the two groups.
            for ((heading, ids) in listOf(
                "Ausgewählt (${selected.size})" to order.toList(),
                "Nicht ausgewählt" to candidates.filter { it !in selected },
            )) {
                if (ids.isEmpty()) continue
                item(span = { GridItemSpan(maxLineSpan) }, key = heading) {
                    Text(heading, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
                }
                items(ids, key = { it }) { id ->
                    val on = id in selected
                    val moving = reorder.dragged == id
                    val sortTile = on && sortable
                    ChoiceTile(
                        items = when (game.chooses) {
                            ChoiceKind.ITEMS -> listOf(pack.item(id))
                            ChoiceKind.PAIRS -> pack.pair(id).let { listOf(pack.item(it.a), pack.item(it.b)) }
                        },
                        app = app,
                        selected = on,
                        onClick = { save(if (on) order - id else order + id) },
                        // A long press starts dragging; it must not also count as a tap.
                        holdable = sortTile,
                        modifier = with(reorder) {
                            // The dragged tile follows the finger itself instead of being animated.
                            Modifier.animateItem(placementSpec = if (moving) null else spring(visibilityThreshold = IntOffset.VisibilityThreshold))
                                .then(if (sortTile) Modifier.dragged(id) else Modifier)
                        },
                        // Inside the tile's tap handling, so the drag sees the finger's moves first.
                        content = if (sortTile) with(reorder) { Modifier.reorderable(id) } else Modifier,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChoiceTile(
    items: List<Item>,
    app: AppViewModel,
    selected: Boolean,
    onClick: () -> Unit,
    holdable: Boolean = false,
    modifier: Modifier = Modifier,
    content: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onLongClick = if (holdable) ({}) else null, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = LogoColors.Surface,
        border = BorderStroke(4.dp, if (selected) LogoColors.Primary else Color.Transparent),
        shadowElevation = if (selected) 4.dp else 0.dp,
    ) {
        Box(content) {
            Column(Modifier.padding(10.dp).alpha(if (selected) 1f else 0.4f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (item in items) {
                        Image(
                            remember(item.image) { app.content.image(item).asImageBitmap() },
                            contentDescription = null,
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                        )
                    }
                }
                Text(
                    items.joinToString(" – ") { it.word },
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (selected) {
                Image(
                    painterResource(UiR.drawable.emoji_check),
                    contentDescription = "ausgewählt",
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(32.dp),
                )
            }
        }
    }
}

/** Convenience for screens that only need the item objects of a game's list. */
internal fun AppViewModel.itemsFor(game: GameModule, pack: ContentPack): List<Item> =
    selectionFor(game, pack).map(pack::item)
