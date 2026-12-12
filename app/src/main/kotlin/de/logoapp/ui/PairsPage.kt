package de.logoapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.core.game.ChoiceKind
import de.logoapp.core.game.GameModule
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.ui.du

/**
 * The word pairs („Kanne – Tanne“) shared by „Hör genau!“ and „Was ist das?“: remove pairs,
 * bring back removed ones and make new ones from any two words. A pair added while [forGame]
 * chooses pairs is also put on that game's list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PairsPage(app: AppViewModel, forGame: GameModule?, onBack: () -> Unit) {
    val pack by app.content.packs.collectAsStateWithLifecycle()
    val custom by app.content.customization.collectAsStateWithLifecycle()
    // Everyday words such as „Ja“ or „Trinken“ are for the picture board, not for practising sounds.
    val words = remember(pack) { pack.items.filter { it.category != "alltag" } }
    var first by rememberSaveable { mutableStateOf<String?>(null) }
    var second by rememberSaveable { mutableStateOf<String?>(null) }
    var contrast by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    fun pick(id: String) {
        message = null
        when {
            id == first -> { first = second; second = null }
            id == second -> second = null
            first == null -> first = id
            else -> second = id
        }
    }

    fun add() {
        val a = first ?: return
        val b = second ?: return
        val id = app.content.addPair(a, b, contrast)
        if (id == null) {
            message = "„${pack.item(a).word}“ und „${pack.item(b).word}“ sind schon ein Wortpaar."
            return
        }
        if (forGame?.chooses == ChoiceKind.PAIRS) {
            app.settings.setList(forGame.id, app.selectionFor(forGame) + id)
        }
        message = "Wortpaar „${pack.item(a).word} – ${pack.item(b).word}“ hinzugefügt."
        first = null
        second = null
        contrast = ""
    }

    SubPage("Wortpaare", onBack, scroll = false) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(130.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            full {
                Text(
                    "Wortpaare sind zwei Wörter, die sich in einem Laut unterscheiden, z. B. Kanne – Tanne. " +
                        "„Hör genau!“ zeigt beide Bilder, und das Kind tippt auf das genannte. " +
                        "„Was ist das?“ erkennt mit ihnen Verwechslungen: Sagt das Kind „Tanne“ statt „Kanne“, " +
                        "sagt die App beide Wörter noch einmal deutlich vor.",
                )
            }
            full { Text("Vorhandene Wortpaare (${pack.minimalPairs.size})", style = MaterialTheme.typography.titleLarge) }
            items(pack.minimalPairs, key = { "pair-" + it.id }, span = { GridItemSpan(2) }) { pair ->
                Card {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (item in listOf(pack.item(pair.a), pack.item(pair.b))) {
                                Image(
                                    remember(item.image) { app.content.image(item).asImageBitmap() },
                                    contentDescription = null,
                                    modifier = Modifier.size(96.dp),
                                )
                            }
                        }
                        Text(
                            "${pack.item(pair.a).word} – ${pack.item(pair.b).word}" +
                                (if (pair.contrast.isNotBlank()) " (${pair.contrast})" else ""),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        TextButton(onClick = { app.content.removePair(pair.id) }) { Text("Entfernen") }
                    }
                }
            }
            if (custom.removedPairs.isNotEmpty()) {
                full {
                    OutlinedButton(onClick = app.content::restorePairs) {
                        Text("Entfernte mitgelieferte Wortpaare wiederherstellen (${custom.removedPairs.size})")
                    }
                }
            }
            full {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                    Text("Neues Wortpaar", style = MaterialTheme.typography.titleLarge)
                    Text(
                        du(
                            "Tippe unten zwei Wörter an. Eigene Wörter mit Foto legst du unter „Bilder & Wörter“ an.",
                            "Tippen Sie unten zwei Wörter an. Eigene Wörter mit Foto legen Sie unter „Bilder & Wörter“ an.",
                        ),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${first?.let { pack.item(it).word } ?: "?"} – ${second?.let { pack.item(it).word } ?: "?"}",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        OutlinedTextField(
                            value = contrast,
                            onValueChange = { contrast = it },
                            label = { Text("Laute (freiwillig), z. B. k – t") },
                            singleLine = true,
                            modifier = Modifier.width(280.dp),
                        )
                        Button(onClick = ::add, enabled = first != null && second != null) { Text("Wortpaar hinzufügen") }
                    }
                    message?.let { Text(it, color = LogoColors.Primary) }
                }
            }
            items(words, key = { "word-" + it.id }) { item ->
                ChoiceTile(
                    items = listOf(item),
                    app = app,
                    selected = item.id == first || item.id == second,
                    onClick = { pick(item.id) },
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.grid.LazyGridScope.full(content: @Composable () -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
