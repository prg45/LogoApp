package de.logoapp.game.bildertafel

import de.logoapp.core.game.Phrases
import de.logoapp.core.game.say
import androidx.activity.compose.BackHandler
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
import de.logoapp.core.model.Board
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.model.WordSet
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import de.logoapp.core.ui.R as UiR

/**
 * Game D: picture boards. The child first picks a board („Essen“, „Spielsachen“ …), then taps a
 * picture and the app says its word. Lets children who cannot (yet) say a word show what they
 * mean, and teaches what the pictures stand for. No tasks, no judging, no stars.
 */
object BildertafelGame : GameModule {
    override val id = "bildertafel"
    override val title = "Bildertafel"
    override val description =
        "Große Bilder auf mehreren Tafeln (z. B. Essen, Spielsachen): Das Kind wählt eine Tafel, " +
            "tippt auf ein Bild, und die App sagt das Wort. So kann das Kind zeigen, was es möchte, " +
            "und lernt, wofür die Bilder stehen. Ohne Aufgaben und ohne Bewertung."
    override val icon = UiR.drawable.emoji_board
    override val requires = setOf(Capability.SPEECH_OUTPUT)
    override val freePlay = true
    override val usesBoards = true

    override fun wordSets(pack: ContentPack): List<WordSet> = pack.wordSets.filter { it.items.isNotEmpty() && it.isFor(id) }

    @Composable
    override fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit) {
        val pack = session.content.pack
        // Without boards (e.g. in tests) the session's word list is the only board.
        val boards = remember(session) {
            session.boards.ifEmpty { listOf(Board(session.wordSet.id, title, items = session.wordSet.items)) }
        }
        val scope = rememberCoroutineScope()
        var open by remember { mutableStateOf(boards.singleOrNull()) }
        var active by remember { mutableStateOf<String?>(null) }
        var talking by remember { mutableStateOf<Job?>(null) }

        fun say(text: String) {
            // A new tap interrupts what the app is saying: the child should never have to wait.
            talking?.cancel()
            session.speaker.stop()
            talking = scope.launch { session.speaker.say(text) }
        }

        val board = open
        LaunchedEffect(board) {
            if (board == null) session.speaker.say(session.phrases, Phrases.BOARD_CHOOSE)
            else if (boards.size == 1) session.speaker.say(session.phrases, Phrases.BOARD_TAP)
        }

        if (board == null) {
            // The boards themselves, as pictures: the board's icon and name.
            val tiles = remember(boards) { boards.mapNotNull { b -> b.iconItem(pack)?.let { boardTile(b, it) } } }
            FreePlayScaffold(onQuit = { session.speaker.stop(); onQuit() }) {
                PictureBoard(tiles, session.content, active = null, onTap = { tile ->
                    val chosen = boards.first { it.id == tile.id }
                    say(chosen.name)
                    active = null
                    open = chosen
                })
            }
        } else {
            val back: (() -> Unit)? = if (boards.size > 1) ({ session.speaker.stop(); active = null; open = null }) else null
            if (back != null) BackHandler(onBack = back)
            val items = remember(board) { board.items.map(pack::item) }
            FreePlayScaffold(
                onQuit = { session.speaker.stop(); onQuit() },
                onBack = back,
                backLabel = "Alle Bildertafeln",
            ) {
                PictureBoard(items, session.content, active, onTap = { item ->
                    // The picture stays highlighted until the next tap, so it is clear what the child chose.
                    active = item.id
                    say(item.word)
                })
            }
        }
    }

    /** A board shown as one picture with its name. */
    private fun boardTile(board: Board, icon: Item) =
        Item(board.id, board.name, null, listOf(board.name), icon.image, "tafel")
}
