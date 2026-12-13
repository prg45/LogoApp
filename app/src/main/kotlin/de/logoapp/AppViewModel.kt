package de.logoapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.game.ChoiceKind
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameServices
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.Practice
import de.logoapp.core.progress.PracticeStats
import de.logoapp.core.game.SessionResult
import de.logoapp.core.model.Board
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.WordSet
import de.logoapp.core.progress.ProgressStore
import de.logoapp.core.progress.RoundRecord
import de.logoapp.core.progress.SessionRecord
import de.logoapp.speech.androidtts.AndroidTtsSpeaker
import de.logoapp.speech.vosk.VoskListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

sealed interface Screen {
    data object Home : Screen
    data object Parents : Screen
    class Playing(val game: GameModule, val session: GameSession, val owner: ViewModelStoreOwner) : Screen
    class Celebrate(val game: GameModule, val result: SessionResult) : Screen
}

/** App-wide state: services, settings and which screen is shown. Survives rotation. */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val content = ContentRepository(app)
    val speaker = AndroidTtsSpeaker(app)
    val listener = VoskListener(app)
    val settings = SettingsStore(app)
    private val services = GameServices(content, speaker, listener)

    /** Finished sessions, stored on the device (see core/progress). */
    val progress = ProgressStore(File(app.filesDir, "progress.json"))
    private var sessionStartedAt = 0L

    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    /** Each game session gets its own ViewModelStore, cleared when the session ends. */
    private var sessionStore: ViewModelStore? = null

    /** Everything the adult can pick for [game]: item ids, or minimal-pair ids for pair games. */
    fun candidatesFor(game: GameModule, pack: ContentPack = content.pack): List<String> = when (game.chooses) {
        ChoiceKind.ITEMS -> pack.items.filter(game::canUse).map { it.id }
        ChoiceKind.PAIRS -> pack.minimalPairs.map { it.id }
    }

    /** The ids a preset word list contributes to [game]. */
    fun presetIds(game: GameModule, set: WordSet, pack: ContentPack = content.pack): List<String> = when (game.chooses) {
        ChoiceKind.ITEMS -> set.items.filter { id -> pack.items.any { it.id == id && game.canUse(it) } }
        ChoiceKind.PAIRS -> set.pairs
    }

    /** The game's own word list: what the adult chose, else the preset chosen earlier, else the first preset. */
    fun selectionFor(game: GameModule, pack: ContentPack = content.pack): List<String> {
        val s = settings.settings.value
        val stored = s.lists[game.id]
        val ids = stored ?: run {
            val sets = game.wordSets(pack)
            val preset = sets.firstOrNull { it.id == s.wordSets[game.id] } ?: sets.firstOrNull()
            preset?.let { presetIds(game, it, pack) } ?: emptyList()
        }
        val known = candidatesFor(game, pack).toSet()
        return ids.filter { it in known }
    }

    /**
     * The boards of [game] (see [GameModule.usesBoards]): as the adult arranged them, else the
     * bundled ones. A word list arranged before boards existed becomes the first board.
     */
    fun boardsFor(game: GameModule, pack: ContentPack = content.pack): List<Board> {
        val s = settings.settings.value
        s.boards?.let { return it }
        val earlier = s.lists[game.id]?.let { Board("tafel-meine", "Meine Bildertafel", items = it) }
        return listOfNotNull(earlier) + Board.defaults(pack, game.id)
    }

    /** The boards a session of [game] shows: only existing pictures, no empty boards. */
    fun playableBoards(game: GameModule, pack: ContentPack = content.pack): List<Board> =
        boardsFor(game, pack).map { it.within(pack) }.filter { it.items.isNotEmpty() }

    fun setBoards(boards: List<Board>) = settings.setBoards(boards)

    /** A new, empty board with a name nobody uses yet. */
    fun newBoard(game: GameModule): Board {
        val names = boardsFor(game).map { it.name }.toSet()
        val name = generateSequence(1) { it + 1 }.map { if (it == 1) "Neue Bildertafel" else "Neue Bildertafel $it" }
            .first { it !in names }
        return Board("tafel-" + java.util.UUID.randomUUID().toString().take(8), name)
    }

    /** The word list a session of [game] plays with; null if the list is empty. */
    fun wordSetFor(game: GameModule): WordSet? {
        val pack = content.pack
        if (game.usesBoards) {
            val items = playableBoards(game, pack).flatMap { it.items }.distinct().ifEmpty { return null }
            return WordSet("tafeln-${game.id}", game.title, items = items, games = listOf(game.id))
        }
        val ids = selectionFor(game, pack).ifEmpty { return null }
        return when (game.chooses) {
            ChoiceKind.ITEMS -> WordSet("auswahl-${game.id}", "Eigene Auswahl", items = ids, games = listOf(game.id))
            ChoiceKind.PAIRS -> WordSet(
                "auswahl-${game.id}",
                "Eigene Auswahl",
                items = ids.flatMap { pack.pair(it).let { p -> listOf(p.a, p.b) } }.distinct(),
                pairs = ids,
                games = listOf(game.id),
            )
        }
    }

    /** The games on the start screen, in the adult's order, without hidden games and games without words. */
    fun homeGames(): List<GameModule> {
        val s = settings.settings.value
        return s.arrange(GameRegistry.games) { it.id }
            .filter { it.id !in s.hiddenGames && wordSetFor(it) != null }
    }

    fun start(game: GameModule) {
        val set = wordSetFor(game) ?: return
        val previous = sessionStore
        val store = ViewModelStore().also { sessionStore = it }
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = store
        }
        speaker.rate = settings.settings.value.speechRate
        sessionStartedAt = System.currentTimeMillis()
        val s = settings.settings.value
        val boards = if (game.usesBoards) playableBoards(game) else emptyList()
        val session = GameSession(services, set, s.roundsPerGame, s.judging, practiceFor(game), boards, s.phraseBook)
        _screen.value = Screen.Playing(game, session, owner)
        previous?.clear()
    }

    /** What the child found hard in [game] before, unless the adult switched this off. */
    private fun practiceFor(game: GameModule): Practice {
        if (!settings.settings.value.practiceHardWords) return Practice.NONE
        val needs = PracticeStats.needs(progress.sessions.value, game.id)
        return Practice(
            difficulty = needs.mapValues { it.value.difficulty },
            mastered = needs.filterValues { it.mastered }.keys,
        )
    }

    fun finish(game: GameModule, result: SessionResult) {
        val set = (screen.value as? Screen.Playing)?.session?.wordSet?.id ?: ""
        progress.add(
            SessionRecord(
                gameId = game.id,
                wordSetId = set,
                startedAt = sessionStartedAt,
                rounds = result.rounds.map { RoundRecord(it.itemId, it.attempts, it.solved) },
                judged = result.judged,
            ),
        )
        _screen.value = Screen.Celebrate(game, result)
        endSession()
    }

    fun home() {
        _screen.value = Screen.Home
        endSession()
        speaker.stop()
    }

    fun openParents() {
        _screen.value = Screen.Parents
    }

    /** Clears the session's view models; call after the game screen has been replaced. */
    private fun endSession() {
        sessionStore?.clear()
        sessionStore = null
    }

    override fun onCleared() {
        endSession()
        speaker.shutdown()
    }
}
