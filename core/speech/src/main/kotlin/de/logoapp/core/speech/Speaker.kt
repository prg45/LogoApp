package de.logoapp.core.speech

import kotlinx.coroutines.flow.StateFlow

/** State of the speech output, so the UI can tell the adult when something needs fixing. */
enum class SpeakerStatus {
    /** The speech engine is still starting. */
    INITIALIZING,

    /** German speech output works. */
    READY,

    /** The engine works, but no German voice is installed. */
    MISSING_GERMAN_VOICE,

    /** No speech engine available at all. */
    UNAVAILABLE,
}

/**
 * Speech output. Implementations: Android TextToSpeech today; recordings or a bundled
 * neural voice later.
 */
interface Speaker {
    val status: StateFlow<SpeakerStatus>

    /** Speaking rate; 1.0 is the engine's normal rate. Slower is easier for young children. */
    var rate: Float

    /**
     * Speaks [text] and suspends until it has been spoken (or immediately, if speech output
     * is unavailable). Cancelling the coroutine stops speaking.
     */
    suspend fun say(text: String)

    /** Stops any ongoing speech. */
    fun stop()

    /** Releases the engine. */
    fun shutdown()
}
