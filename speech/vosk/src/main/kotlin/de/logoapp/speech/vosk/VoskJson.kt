package de.logoapp.speech.vosk

import de.logoapp.core.speech.HeardWord
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Reading and writing the JSON that Vosk uses. */
internal object VoskJson {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * The word list ("grammar") for one turn. Words are passed as plain UTF-8 (no \u escapes),
     * otherwise Vosk does not find words with umlauts such as „Schildkröte“.
     */
    fun grammar(expected: List<String>): String {
        val words = (expected.map { it.lowercase().trim() }.filter { it.isNotEmpty() } + HeardWord.UNKNOWN).distinct()
        return buildJsonArray { words.forEach { add(JsonPrimitive(it)) } }.toString()
    }

    /** Words of a final result such as `{"result":[{"conf":1.0,"word":"kanne",…}],"text":"kanne"}`. */
    fun words(result: String): List<HeardWord> {
        val obj = runCatching { json.parseToJsonElement(result).jsonObject }.getOrNull() ?: return emptyList()
        val list = obj["result"] as? JsonArray
        if (list != null) {
            return list.mapNotNull { e ->
                val o = e.jsonObject
                val word = o["word"]?.jsonPrimitive?.content ?: return@mapNotNull null
                HeardWord(word, o["conf"]?.jsonPrimitive?.floatOrNull ?: 1f)
            }
        }
        // Without word details, fall back to the plain text.
        val text = obj["text"]?.jsonPrimitive?.content.orEmpty()
        return text.split(' ').filter { it.isNotBlank() }.map { HeardWord(it, 1f) }
    }

    /** True if a partial result such as `{"partial":"kanne"}` contains anything. */
    fun hasSpeech(partial: String): Boolean {
        val obj = runCatching { json.parseToJsonElement(partial).jsonObject }.getOrNull() ?: return false
        return obj["partial"]?.jsonPrimitive?.content.orEmpty().isNotBlank()
    }
}
