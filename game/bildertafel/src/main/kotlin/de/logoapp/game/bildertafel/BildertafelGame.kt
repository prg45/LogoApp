package de.logoapp.game.bildertafel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import de.logoapp.core.game.Capability
import de.logoapp.core.game.FreePlayScaffold
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.PictureBoard
import de.logoapp.core.game.SessionResult
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.WordSet
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import de.logoapp.core.ui.R as UiR

/**
 * Game D: a picture board. The child taps a picture, the app says its word. Lets children
 * who cannot (yet) say a word show what they mean, and teaches what the pictures stand for.
 * No tasks, no judging, no stars.
 */
object BildertafelGame : GameModule {
    override val id = "bildertafel"
    override val title = "Bildertafel"
    override val description =
        "Große Bilder: Tippt das Kind auf ein Bild, sagt die App das Wort. So kann das Kind zeigen, " +
            "was es möchte, und lernt, wofür die Bilder stehen. Ohne Aufgaben und ohne Bewertung."
    override val icon = UiR.drawable.emoji_board
    override val requires = setOf(Capability.SPEECH_OUTPUT)
    override val freePlay = true

    override fun wordSets(pack: ContentPack): List<WordSet> = pack.wordSets.filter { it.items.isNotEmpty() && it.isFor(id) }

    @Composable
    override fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit) {
        val items = remember(session) { session.content.pack.itemsOf(session.wordSet) }
        val scope = rememberCoroutineScope()
        var active by remember { mutableStateOf<String?>(null) }
        var talking by remember { mutableStateOf<Job?>(null) }

        LaunchedEffect(Unit) { session.speaker.say("Tippe auf ein Bild!") }

        FreePlayScaffold(onQuit = { session.speaker.stop(); onQuit() }) {
            PictureBoard(items, session.content, active, onTap = { item ->
                // A new tap interrupts the previous word: the child should never have to wait.
                talking?.cancel()
                session.speaker.stop()
                active = item.id
                // The picture stays highlighted until the next tap, so it is clear what the child chose.
                talking = scope.launch { session.speaker.say(item.word) }
            })
        }
    }
}
