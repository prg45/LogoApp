package de.logoapp.speech.vosk

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import android.util.Log
import de.logoapp.core.speech.Listener
import de.logoapp.core.speech.ListenerStatus
import de.logoapp.core.speech.RecognitionResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File

/**
 * [Listener] based on Vosk with the small German model, fully offline.
 * The model ships in the app's assets and is copied to internal storage on first use.
 */
class VoskListener(context: Context) : Listener {

    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loadLock = Mutex()
    private val listenLock = Mutex()
    @Volatile private var model: Model? = null

    private val _status = MutableStateFlow(ListenerStatus.INITIALIZING)
    override val status: StateFlow<ListenerStatus> = _status.asStateFlow()

    private val _listening = MutableStateFlow(false)
    override val listening: StateFlow<Boolean> = _listening.asStateFlow()

    init {
        refresh()
    }

    private fun hasPermission() =
        app.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun refresh() {
        if (!hasPermission()) {
            _status.value = ListenerStatus.NO_PERMISSION
            return
        }
        if (model != null) {
            _status.value = ListenerStatus.READY
            return
        }
        _status.value = ListenerStatus.INITIALIZING
        scope.launch { ensureModel() }
    }

    private suspend fun ensureModel(): Model? = loadLock.withLock {
        model?.let { return it }
        try {
            val dir = ModelInstaller.install(app, ASSET_DIR)
            Model(dir.absolutePath).also {
                model = it
                _status.value = if (hasPermission()) ListenerStatus.READY else ListenerStatus.NO_PERMISSION
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cannot load speech model", e)
            _status.value = ListenerStatus.UNAVAILABLE
            null
        }
    }

    override fun knows(word: String): Boolean = model?.let { VoskVocabulary.knows(it, word) } ?: true

    @SuppressLint("MissingPermission") // checked right before use
    override suspend fun listen(expected: List<String>, timeoutMs: Long): RecognitionResult =
        listenLock.withLock {
            withContext(Dispatchers.IO) {
                if (!hasPermission()) {
                    _status.value = ListenerStatus.NO_PERMISSION
                    return@withContext RecognitionResult.Failed("no microphone permission")
                }
                val model = ensureModel() ?: return@withContext RecognitionResult.Failed("no model")

                val minBuffer = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                val bufferSize = maxOf(minBuffer, RATE / 5 * 2) // at least 200 ms
                val audio = try {
                    AudioRecord(
                        MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize * 2,
                    )
                } catch (e: Exception) {
                    return@withContext RecognitionResult.Failed("microphone: ${e.message}")
                }
                if (audio.state != AudioRecord.STATE_INITIALIZED) {
                    audio.release()
                    return@withContext RecognitionResult.Failed("microphone not available")
                }

                Recognizer(model, RATE.toFloat(), VoskJson.grammar(expected)).use { recognizer ->
                    recognizer.setWords(true)
                    val buffer = ShortArray(bufferSize / 2)
                    var result: String? = null
                    var speechStarted = false
                    val start = SystemClock.elapsedRealtime()
                    try {
                        audio.startRecording()
                        _listening.value = true
                        while (true) {
                            ensureActive()
                            val n = audio.read(buffer, 0, buffer.size)
                            if (n < 0) break
                            if (n == 0) continue
                            if (recognizer.acceptWaveForm(buffer, n)) {
                                // End of an utterance. Ignore empty segments (silence) and keep listening.
                                val r = recognizer.result
                                if (VoskJson.words(r).isNotEmpty()) {
                                    result = r
                                    break
                                }
                            } else if (!speechStarted && VoskJson.hasSpeech(recognizer.partialResult)) {
                                speechStarted = true
                            }
                            val elapsed = SystemClock.elapsedRealtime() - start
                            if (!speechStarted && elapsed > timeoutMs) break
                            if (elapsed > timeoutMs + MAX_UTTERANCE_MS) break
                        }
                    } finally {
                        _listening.value = false
                        runCatching { audio.stop() }
                        audio.release()
                    }
                    val words = VoskJson.words(result ?: recognizer.finalResult)
                    if (words.isEmpty()) RecognitionResult.Silence else RecognitionResult.Words(words)
                }
            }
        }

    private companion object {
        const val TAG = "VoskListener"
        const val ASSET_DIR = "vosk-model-de"
        const val RATE = 16_000
        const val MAX_UTTERANCE_MS = 6_000L
    }
}

/** Copies the model from the assets to internal storage, once per model version. */
internal object ModelInstaller {
    fun install(context: Context, assetDir: String): File {
        val assets = context.assets
        val version = assets.open("$assetDir/VERSION").bufferedReader().use { it.readText().trim() }
        val target = File(context.filesDir, assetDir)
        val marker = File(target, "VERSION")
        if (marker.isFile && marker.readText().trim() == version) return target

        val tmp = File(context.filesDir, "$assetDir.tmp")
        tmp.deleteRecursively()
        fun copy(path: String, into: File) {
            val children = assets.list(path).orEmpty()
            if (children.isEmpty()) {
                into.parentFile?.mkdirs()
                assets.open(path).use { input -> into.outputStream().use { input.copyTo(it) } }
            } else {
                into.mkdirs()
                children.forEach { copy("$path/$it", File(into, it)) }
            }
        }
        copy(assetDir, tmp)
        target.deleteRecursively()
        check(tmp.renameTo(target)) { "Cannot move speech model into place" }
        return target
    }
}
