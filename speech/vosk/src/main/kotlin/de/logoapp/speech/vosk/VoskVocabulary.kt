package de.logoapp.speech.vosk

import android.util.Log
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import org.vosk.Model

/** Looks words up in the model's vocabulary (a function of the Vosk library the Java binding leaves out). */
internal object VoskVocabulary {
    private interface Lib : Library {
        fun vosk_model_find_word(model: Pointer, word: String): Int
    }

    private val lib: Lib? by lazy {
        runCatching { Native.load("vosk", Lib::class.java) }
            .onFailure { Log.w("VoskVocabulary", "Word lookup not available", it) }
            .getOrNull()
    }

    /** True if every word of [phrase] is known; also true if the lookup is not available. */
    fun knows(model: Model, phrase: String): Boolean {
        val lib = lib ?: return true
        val words = phrase.lowercase().split(' ', '-').map { it.trim() }.filter { it.isNotEmpty() }
        return runCatching { words.all { lib.vosk_model_find_word(model.pointer, it) >= 0 } }.getOrDefault(true)
    }
}
