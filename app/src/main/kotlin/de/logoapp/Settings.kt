package de.logoapp

import android.content.Context
import de.logoapp.core.game.JudgingMode
import de.logoapp.core.game.PhraseBook
import de.logoapp.core.game.PhraseChoice
import de.logoapp.core.model.Board
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val roundsPerGame: Int = 6,
    val speechRate: Float = 0.85f,
    val judging: JudgingMode = JudgingMode.AUTOMATIC,
    /** Choose words the child found hard more often (from the saved progress). */
    val practiceHardWords: Boolean = true,
    /** Word list chosen earlier (before own lists existed) per game id; used as the starting list. */
    val wordSets: Map<String, String> = emptyMap(),
    /** Each game's own word list (item or pair ids); missing means the game's first preset. */
    val lists: Map<String, List<String>> = emptyMap(),
    /** Order of the games on the start screen (game ids); games not listed come last. */
    val homeOrder: List<String> = emptyList(),
    /** Games hidden from the start screen. */
    val hiddenGames: Set<String> = emptySet(),
    /** Words under the pictures on the start screen and the picture board. */
    val showLabels: Boolean = true,
    /** The boards of „Bildertafel“; null until the adult changes them (then the bundled ones apply). */
    val boards: List<Board>? = null,
    /** What the app says (phrase id → the adult's choice); missing means on with the default text. */
    val phrases: Map<String, PhraseChoice> = emptyMap(),
) {
    val phraseBook: PhraseBook get() = PhraseBook(phrases)

    /** The games to show on the start screen, in order. */
    fun <G> arrange(games: List<G>, id: (G) -> String): List<G> {
        val position = homeOrder.withIndex().associate { (i, g) -> g to i }
        return games.withIndex()
            .sortedBy { (i, g) -> position[id(g)] ?: (homeOrder.size + i) }
            .map { it.value }
    }
}

/** Settings made by the adult in the parent area; stored locally on the device. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load() = AppSettings(
        roundsPerGame = prefs.getInt(KEY_ROUNDS, 6),
        speechRate = prefs.getFloat(KEY_RATE, 0.85f),
        judging = prefs.getString(KEY_JUDGING, null)
            ?.let { name -> JudgingMode.entries.firstOrNull { it.name == name } } ?: JudgingMode.AUTOMATIC,
        practiceHardWords = prefs.getBoolean(KEY_PRACTICE_HARD, true),
        wordSets = prefs.all.filterKeys { it.startsWith(PREFIX_SET) }
            .mapNotNull { (k, v) -> (v as? String)?.let { k.removePrefix(PREFIX_SET) to it } }
            .toMap(),
        lists = prefs.all.filterKeys { it.startsWith(PREFIX_LIST) }
            .mapNotNull { (k, v) -> (v as? String)?.let { k.removePrefix(PREFIX_LIST) to split(it) } }
            .toMap(),
        homeOrder = split(prefs.getString(KEY_HOME_ORDER, "") ?: ""),
        hiddenGames = split(prefs.getString(KEY_HIDDEN, "") ?: "").toSet(),
        showLabels = prefs.getBoolean(KEY_LABELS, true),
        boards = prefs.getString(KEY_BOARDS, null)?.let { text ->
            runCatching { json.decodeFromString(ListSerializer(Board.serializer()), text) }.getOrNull()
        },
        phrases = prefs.all.keys.filter { it.startsWith(PREFIX_PHRASE) }
            .map { it.removePrefix(PREFIX_PHRASE).substringBeforeLast('.') }.toSet()
            .associateWith { id ->
                PhraseChoice(
                    on = prefs.getBoolean("$PREFIX_PHRASE$id.on", true),
                    lines = prefs.getString("$PREFIX_PHRASE$id.text", null)?.split('\n'),
                )
            },
    )

    private fun split(text: String) = text.split(',').filter { it.isNotBlank() }

    fun setRounds(rounds: Int) = update { prefs.edit().putInt(KEY_ROUNDS, rounds).apply() }
    fun setSpeechRate(rate: Float) = update { prefs.edit().putFloat(KEY_RATE, rate).apply() }
    fun setJudging(mode: JudgingMode) = update { prefs.edit().putString(KEY_JUDGING, mode.name).apply() }
    fun setPracticeHardWords(on: Boolean) = update { prefs.edit().putBoolean(KEY_PRACTICE_HARD, on).apply() }
    fun setShowLabels(on: Boolean) = update { prefs.edit().putBoolean(KEY_LABELS, on).apply() }
    fun setBoards(boards: List<Board>) =
        update { prefs.edit().putString(KEY_BOARDS, json.encodeToString(ListSerializer(Board.serializer()), boards)).apply() }

    /** Switches the phrase [id] on or off. */
    fun setPhraseOn(id: String, on: Boolean) = update { prefs.edit().putBoolean("$PREFIX_PHRASE$id.on", on).apply() }

    /** Own text for the phrase [id] (one variant per line); null goes back to the default text. */
    fun setPhraseText(id: String, lines: List<String>?) = update {
        prefs.edit().apply {
            if (lines == null) remove("$PREFIX_PHRASE$id.text") else putString("$PREFIX_PHRASE$id.text", lines.joinToString("\n"))
        }.apply()
    }

    /** All phrases on again, with their default texts. */
    fun resetPhrases() = update {
        prefs.edit().apply { prefs.all.keys.filter { it.startsWith(PREFIX_PHRASE) }.forEach(::remove) }.apply()
    }

    fun setWordSet(gameId: String, setId: String) =
        update { prefs.edit().putString(PREFIX_SET + gameId, setId).apply() }

    fun setList(gameId: String, ids: List<String>) =
        update { prefs.edit().putString(PREFIX_LIST + gameId, ids.joinToString(",")).apply() }

    fun setHomeOrder(ids: List<String>) = update { prefs.edit().putString(KEY_HOME_ORDER, ids.joinToString(",")).apply() }

    fun setGameVisible(gameId: String, visible: Boolean) = update {
        val hidden = _settings.value.hiddenGames.let { if (visible) it - gameId else it + gameId }
        prefs.edit().putString(KEY_HIDDEN, hidden.joinToString(",")).apply()
    }

    private fun update(write: () -> Unit) {
        write()
        _settings.value = load()
    }

    private companion object {
        const val KEY_ROUNDS = "rounds"
        const val KEY_RATE = "speech_rate"
        const val KEY_JUDGING = "judging"
        const val KEY_PRACTICE_HARD = "practice_hard_words"
        const val PREFIX_SET = "word_set."
        const val PREFIX_LIST = "list."
        const val KEY_HOME_ORDER = "home_order"
        const val KEY_HIDDEN = "hidden_games"
        const val KEY_LABELS = "show_labels"
        const val KEY_BOARDS = "boards"
        const val PREFIX_PHRASE = "phrase."
        val json = Json { ignoreUnknownKeys = true }
    }
}
