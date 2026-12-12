package de.logoapp.core.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.ContentPackParser
import de.logoapp.core.model.Item
import java.util.concurrent.ConcurrentHashMap

/**
 * Gives access to the content pack bundled in the app's assets (`assets/content/`):
 * words, minimal pairs, word sets and pictures.
 */
class ContentRepository(context: Context, private val root: String = "content") {

    private val assets = context.applicationContext.assets
    private val bitmaps = ConcurrentHashMap<String, Bitmap>()

    val pack: ContentPack by lazy {
        val text = assets.open("$root/pack.json").bufferedReader().use { it.readText() }
        ContentPackParser.parse(text)
    }

    /** Loads (and caches) the picture of [item]. */
    fun image(item: Item): Bitmap = bitmaps.getOrPut(item.image) {
        assets.open("$root/${item.image}").use { BitmapFactory.decodeStream(it) }
            ?: error("Cannot decode image '${item.image}'")
    }
}
