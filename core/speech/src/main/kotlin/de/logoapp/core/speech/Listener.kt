package de.logoapp.core.speech

/**
 * Speech recognition, restricted to a short list of expected words per turn
 * (see docs/DESIGN.md §4.2). Not implemented yet; planned implementation: Vosk, fully offline.
 */
interface Listener {
    /**
     * Listens once and reports which of the [expected] words, if any, was heard.
     * The first entry of [expected] is the target word; the others are likely confusions
     * (e.g. minimal-pair partners).
     */
    suspend fun listen(expected: List<String>, timeoutMs: Long = 4_000): RecognitionResult
}

sealed interface RecognitionResult {
    /** One of the expected words was heard, with the recogniser's confidence (0..1). */
    data class Heard(val word: String, val confidence: Float) : RecognitionResult

    /** Speech was heard, but none of the expected words. */
    data object Unknown : RecognitionResult

    /** Nothing was said before the timeout. */
    data object Silence : RecognitionResult
}
