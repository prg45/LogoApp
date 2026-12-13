package de.logoapp.core.game

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.model.Board
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.model.WordSet
import de.logoapp.core.speech.Listener
import de.logoapp.core.speech.Speaker

/** What a game needs from the device. Games whose needs are not met are hidden. */
enum class Capability { SPEECH_OUTPUT, MICROPHONE, SPEECH_RECOGNITION }

/**
 * A game, as a self-contained plug-in. To add a game: create a module under `game/`,
 * implement this interface and register it in the app's `GameRegistry`.
 */
interface GameModule {
    /** Stable id, used for settings, e.g. "hoer-genau". */
    val id: String

    /** Title shown to the adult (children cannot read yet), e.g. „Hör genau!“. */
    val title: String

    /** Spoken when the child taps the game's tile. */
    val spokenTitle: String get() = title

    /** One sentence for the adult: what the game practises. */
    val description: String

    @get:DrawableRes
    val icon: Int

    val requires: Set<Capability>

    /**
     * Ready-made word lists („Vorlagen“) the adult can start from; the first one is the default.
     * Each game keeps its own list of words, which the adult can change in the parent area.
     */
    fun wordSets(pack: ContentPack): List<WordSet>

    /** What the adult picks for this game: single words, or minimal pairs (word with partner). */
    val chooses: ChoiceKind get() = ChoiceKind.ITEMS

    /** Whether the game uses the word pairs (Kanne – Tanne), so the parent area offers to edit them. */
    val usesPairs: Boolean get() = chooses == ChoiceKind.PAIRS

    /**
     * Whether the adult sets up several named picture boards for this game (see [Board])
     * instead of one word list.
     */
    val usesBoards: Boolean get() = false

    /** Whether this game can play with [item] at all. */
    fun canUse(item: Item): Boolean = true

    /** Free play without rounds, judging or stars (e.g. the picture board). */
    val freePlay: Boolean get() = false

    /** Whether the game has its own settings in the parent area (see [ParentSettings]). */
    val hasParentSettings: Boolean get() = false

    /** Button and page title for [ParentSettings], e.g. „Videos zuordnen“. */
    val parentSettingsTitle: String get() = "Einstellungen"

    /** Game-specific settings in the parent area, e.g. which video belongs to which picture. */
    @Composable
    fun ParentSettings(items: List<Item>, content: ContentRepository) {}

    /** The game's screen. Calls [onFinish] after the last round and [onQuit] if the child leaves early. */
    @Composable
    fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit)
}

enum class ChoiceKind { ITEMS, PAIRS }

/** Who decides whether the child said a word right (setting in the parent area). */
enum class JudgingMode(val title: String, val description: String) {
    AUTOMATIC("Automatisch", "Die Spracherkennung entscheidet (großzügig)."),
    ADULT("Begleitperson", "Ein Erwachsener tippt auf ✓ (richtig) oder ↻ (noch einmal)."),
    PRACTICE("Nur üben", "Keine Bewertung, jeder Versuch wird belohnt."),
}

/** Services provided by the app to every game. */
class GameServices(
    val content: ContentRepository,
    val speaker: Speaker,
    /** Null as long as no speech recognition is available. */
    val listener: Listener? = null,
)

/** Everything a game needs to play one session. */
class GameSession(
    val services: GameServices,
    val wordSet: WordSet,
    val rounds: Int,
    val judging: JudgingMode = JudgingMode.AUTOMATIC,
    /** What the child found hard before; used to choose the words (see [PracticePlanner]). */
    val practice: Practice = Practice.NONE,
    /** The picture boards, for games with [GameModule.usesBoards]. */
    val boards: List<Board> = emptyList(),
    /** What the app says, as the adult set it up (see [Phrases]). */
    val phrases: PhraseBook = PhraseBook(),
) {
    val content: ContentRepository get() = services.content
    val speaker: Speaker get() = services.speaker
    val listener: Listener? get() = services.listener
}

data class RoundResult(
    val itemId: String,
    /** Number of tries until success; 1 = right on the first try. */
    val attempts: Int,
    val solved: Boolean,
)

data class SessionResult(
    val gameId: String,
    val rounds: List<RoundResult>,
    /** False if every answer was accepted without judging (mode „Nur üben“). */
    val judged: Boolean = true,
) {
    /** A star for every round the child solved (also after a second try). */
    val stars: Int get() = rounds.count { it.solved }
    val firstTryCorrect: Int get() = rounds.count { it.solved && it.attempts == 1 }
}
