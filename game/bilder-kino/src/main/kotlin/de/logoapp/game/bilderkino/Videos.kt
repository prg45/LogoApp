package de.logoapp.game.bilderkino

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI

/** The video that belongs to a picture. */
sealed interface Video {
    /** A YouTube video, played in YouTube's embedded player (needs internet). */
    data class YouTube(val id: String) : Video

    /** A video file on the tablet, e.g. one the adult recorded (works offline). */
    data class File(val uri: String, val name: String) : Video

    val label: String
        get() = when (this) {
            is YouTube -> "YouTube-Video ($id)"
            is File -> "Video auf dem Tablet: $name"
        }
}

object YouTubeLinks {
    private val ID = Regex("[A-Za-z0-9_-]{11}")
    private val HOSTS = setOf("youtube.com", "m.youtube.com", "www.youtube.com", "music.youtube.com", "youtube-nocookie.com", "www.youtube-nocookie.com")

    /**
     * The video id in a YouTube link as copied from the app or browser, e.g.
     * `https://youtu.be/ID`, `https://www.youtube.com/watch?v=ID`, `…/shorts/ID`, `…/embed/ID`,
     * or the bare 11-character id. Null if [text] is not such a link.
     */
    fun videoId(text: String): String? {
        val t = text.trim()
        if (ID.matches(t)) return t
        val uri = runCatching { URI(if (t.contains("://")) t else "https://$t") }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val segments = (uri.path ?: "").split('/').filter { it.isNotEmpty() }
        val query = (uri.rawQuery ?: "").split('&').mapNotNull {
            val parts = it.split('=', limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toMap()
        val candidate = when {
            host == "youtu.be" || host == "www.youtu.be" -> segments.firstOrNull()
            host in HOSTS -> when (segments.firstOrNull()) {
                "watch" -> query["v"]
                "shorts", "embed", "live", "v" -> segments.getOrNull(1)
                else -> null
            }
            else -> null
        }
        return candidate?.takeIf { ID.matches(it) }
    }
}

/** Which video belongs to which picture; stored on the tablet. */
class VideoStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("bilder_kino", Context.MODE_PRIVATE)
    private val _videos = MutableStateFlow(load())
    val videos: StateFlow<Map<String, Video>> = _videos.asStateFlow()

    fun set(itemId: String, video: Video?) {
        prefs.edit().apply {
            when (video) {
                null -> remove(KEY + itemId).remove(NAME + itemId)
                is Video.YouTube -> putString(KEY + itemId, "yt:" + video.id).remove(NAME + itemId)
                is Video.File -> putString(KEY + itemId, "file:" + video.uri).putString(NAME + itemId, video.name)
            }
        }.apply()
        _videos.value = load()
    }

    private fun load(): Map<String, Video> = prefs.all.keys.filter { it.startsWith(KEY) }.mapNotNull { key ->
        val id = key.removePrefix(KEY)
        val value = prefs.getString(key, null) ?: return@mapNotNull null
        val video = when {
            value.startsWith("yt:") -> Video.YouTube(value.removePrefix("yt:"))
            value.startsWith("file:") -> Video.File(value.removePrefix("file:"), prefs.getString(NAME + id, null) ?: "Video")
            else -> null
        }
        video?.let { id to it }
    }.toMap()

    private companion object {
        const val KEY = "video."
        const val NAME = "name."
    }
}
