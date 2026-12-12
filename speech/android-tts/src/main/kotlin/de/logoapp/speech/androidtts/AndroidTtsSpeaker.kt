package de.logoapp.speech.androidtts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import de.logoapp.core.speech.Speaker
import de.logoapp.core.speech.SpeakerStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** [Speaker] based on the Android system's text-to-speech engine, using a German voice. */
class AndroidTtsSpeaker(context: Context) : Speaker {

    private val _status = MutableStateFlow(SpeakerStatus.INITIALIZING)
    override val status: StateFlow<SpeakerStatus> = _status.asStateFlow()

    override var rate: Float = 0.85f

    private val pending = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private val nextId = AtomicLong()

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { result ->
        _status.value = if (result == TextToSpeech.SUCCESS) configure() else SpeakerStatus.UNAVAILABLE
    }

    private fun configure(): SpeakerStatus {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit
            override fun onDone(utteranceId: String) = finish(utteranceId)
            override fun onStop(utteranceId: String, interrupted: Boolean) = finish(utteranceId)

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) = finish(utteranceId)
            override fun onError(utteranceId: String, errorCode: Int) = finish(utteranceId)
        })
        return when (tts.setLanguage(Locale.GERMANY)) {
            TextToSpeech.LANG_MISSING_DATA, TextToSpeech.LANG_NOT_SUPPORTED ->
                SpeakerStatus.MISSING_GERMAN_VOICE
            else -> SpeakerStatus.READY
        }
    }

    private fun finish(utteranceId: String) {
        pending.remove(utteranceId)?.complete(Unit)
    }

    override suspend fun say(text: String) {
        // Wait (briefly) for the engine to start; give up silently if it never does,
        // so that games still work without speech.
        val ready = withTimeoutOrNull(5_000) {
            status.first { it != SpeakerStatus.INITIALIZING }
        }
        if (ready != SpeakerStatus.READY) return

        val id = "u${nextId.incrementAndGet()}"
        val done = CompletableDeferred<Unit>()
        pending[id] = done
        tts.setSpeechRate(rate)
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            pending.remove(id)
            return
        }
        try {
            // Safety net in case the engine never reports back.
            withTimeoutOrNull(15_000L + text.length * 200L) { done.await() }
        } catch (e: CancellationException) {
            tts.stop()
            throw e
        } finally {
            pending.remove(id)
        }
    }

    override fun stop() {
        tts.stop()
        pending.values.forEach { it.complete(Unit) }
        pending.clear()
    }

    override fun shutdown() {
        stop()
        tts.shutdown()
    }
}
