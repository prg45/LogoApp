package de.logoapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameServices
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.Practice
import de.logoapp.core.progress.PracticeStats
import de.logoapp.core.game.SessionResult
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

    fun wordSetFor(game: GameModule): WordSet? {
        val sets = game.wordSets(content.pack)
        val chosen = settings.settings.value.wordSets[game.id]
        return sets.firstOrNull { it.id == chosen } ?: sets.firstOrNull()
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
        val session = GameSession(services, set, s.roundsPerGame, s.judging, practiceFor(game))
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
