package de.logoapp

import android.content.Context
import de.logoapp.core.game.JudgingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val roundsPerGame: Int = 6,
    val speechRate: Float = 0.85f,
    val judging: JudgingMode = JudgingMode.AUTOMATIC,
    /** Choose words the child found hard more often (from the saved progress). */
    val practiceHardWords: Boolean = true,
    /** Selected word set per game id; missing means the game's default. */
    val wordSets: Map<String, String> = emptyMap(),
)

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
    )

    fun setRounds(rounds: Int) = update { prefs.edit().putInt(KEY_ROUNDS, rounds).apply() }
    fun setSpeechRate(rate: Float) = update { prefs.edit().putFloat(KEY_RATE, rate).apply() }
    fun setJudging(mode: JudgingMode) = update { prefs.edit().putString(KEY_JUDGING, mode.name).apply() }
    fun setPracticeHardWords(on: Boolean) = update { prefs.edit().putBoolean(KEY_PRACTICE_HARD, on).apply() }
    fun setWordSet(gameId: String, setId: String) =
        update { prefs.edit().putString(PREFIX_SET + gameId, setId).apply() }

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
    }
}
