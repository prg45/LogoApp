package de.logoapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.logoapp.AppViewModel
import de.logoapp.core.game.Phrase
import de.logoapp.core.game.PhraseChoice
import de.logoapp.core.game.Phrases
import de.logoapp.core.ui.HelpButton
import de.logoapp.core.ui.LogoColors
import kotlinx.coroutines.launch

/** Example values for „▶ Anhören“. */
private val SAMPLES = mapOf(
    Phrases.WORD to "Kanne",
    Phrases.WORD_ARTICLE to "die Kanne",
    Phrases.OTHER_ARTICLE to "die Tanne",
    Phrases.HEARD to "Tanne",
    Phrases.SYLLABLES to Phrases.syllables(2),
    Phrases.STARS to Phrases.stars(3),
    Phrases.ALL_STARS to Phrases.stars(12),
)

/** „Ansagen“: everything the app says besides the words, each one changeable or switched off. */
@Composable
internal fun PhrasesTab(app: AppViewModel) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    var resets by remember { mutableStateOf(0) }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Hier legst du fest, was die App sagt. Jede Ansage kann geändert oder ausgeschaltet werden. " +
                "Schreibst du mehrere Zeilen, wählt die App jedes Mal eine davon aus.",
            modifier = Modifier.weight(1f),
        )
        HelpButton("Ansagen", HelpTexts.PHRASES)
    }
    if (settings.phrases.isNotEmpty()) {
        OutlinedButton(onClick = { confirmReset = true }) { Text("Alle Ansagen zurücksetzen") }
    }
    for ((group, phrases) in Phrases.ALL.groupBy { it.group }) {
        Section(group) {
            phrases.forEachIndexed { i, phrase ->
                if (i > 0) HorizontalDivider()
                // Keyed by the reset count so that the text fields show the default texts again after „Alle Ansagen zurücksetzen“.
                androidx.compose.runtime.key(phrase.id, resets) {
                    PhraseEditor(app, phrase, settings.phrases[phrase.id] ?: PhraseChoice())
                }
            }
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Alle Ansagen zurücksetzen?") },
            text = { Text("Alle Ansagen werden wieder eingeschaltet und bekommen ihren ausgelieferten Text.") },
            confirmButton = { TextButton(onClick = { app.settings.resetPhrases(); resets++; confirmReset = false }) { Text("Zurücksetzen") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun PhraseEditor(app: AppViewModel, phrase: Phrase, choice: PhraseChoice) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf((choice.lines ?: phrase.default).joinToString("\n")) }
    val changed = choice.lines != null && choice.lines != phrase.default

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = choice.on,
                onValueChange = { app.settings.setPhraseOn(phrase.id, it) },
                role = Role.Switch,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(phrase.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = choice.on, onCheckedChange = null)
        }
        if (!choice.on) {
            Text("Ausgeschaltet – hier sagt die App nichts.", style = MaterialTheme.typography.bodyMedium, color = LogoColors.Muted)
            return@Column
        }
        OutlinedTextField(
            value = text,
            onValueChange = { value ->
                text = value
                val lines = value.split('\n')
                app.settings.setPhraseText(phrase.id, lines.takeIf { it != phrase.default })
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (phrase.default.size > 1) "Text (eine Zeile pro Variante)" else "Text (mehrere Zeilen = Varianten)") },
            supportingText = { Text(hint(phrase)) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                enabled = text.isNotBlank(),
                onClick = { scope.launch { app.settings.settings.value.phraseBook.text(phrase, *SAMPLES.toList().toTypedArray())?.let { app.speaker.say(it) } } },
            ) { Text("▶ Anhören") }
            if (changed) {
                TextButton(onClick = {
                    text = phrase.default.joinToString("\n")
                    app.settings.setPhraseText(phrase.id, null)
                }) { Text("Zurücksetzen") }
            }
        }
    }
}

private fun hint(phrase: Phrase): String {
    val general = if (phrase == Phrases.PRAISE || phrase == Phrases.ENCOURAGE) emptyList() else listOf("Lob", "Mutmacher")
    val all = phrase.placeholders + general
    if (all.isEmpty()) return "Wird überall dort gesagt, wo [${phrase.title.substringAfter("([").substringBefore("])")}] steht. Leer = nichts sagen."
    return "Platzhalter: " + all.joinToString(", ") { "[$it]" } + ". Leer = nichts sagen."
}
