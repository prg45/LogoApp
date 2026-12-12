package de.logoapp.core.speech

import kotlinx.coroutines.flow.StateFlow

enum class ListenerStatus {
    /** The speech model is being prepared (on first start this takes a while). */
    INITIALIZING,

    /** Ready to listen. */
    READY,

    /** The app may not use the microphone. */
    NO_PERMISSION,

    /** Speech recognition could not be started on this device. */
    UNAVAILABLE,
}

/**
 * Offline speech recognition, restricted to a short list of expected words per turn
 * (see docs/DESIGN.md §4.2).
 */
interface Listener {
    val status: StateFlow<ListenerStatus>

    /** True while the microphone is open, so the UI can show it. */
    val listening: StateFlow<Boolean>

    /**
     * Listens for one utterance. Only the [expected] words (and "unknown") can be recognised.
     * Gives up with [RecognitionResult.Silence] if nobody speaks within [timeoutMs].
     */
    suspend fun listen(expected: List<String>, timeoutMs: Long = 5_000): RecognitionResult

    /** Call when the microphone permission may have changed. */
    fun refresh()

    /**
     * Whether [word] is in the recogniser's vocabulary. Words added by the adults may not be;
     * such words cannot be recognised, so an adult judges them. True if this cannot be checked.
     */
    fun knows(word: String): Boolean = true
}

/** One recognised word; [UNKNOWN] stands for speech that matched none of the expected words. */
data class HeardWord(val word: String, val confidence: Float) {
    companion object {
        const val UNKNOWN = "[unk]"
    }
}

sealed interface RecognitionResult {
    data class Words(val words: List<HeardWord>) : RecognitionResult
    data object Silence : RecognitionResult
    data class Failed(val reason: String) : RecognitionResult
}
