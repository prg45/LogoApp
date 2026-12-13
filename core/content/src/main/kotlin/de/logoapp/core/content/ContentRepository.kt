package de.logoapp.core.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import de.logoapp.core.model.Article
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.ContentPackParser
import de.logoapp.core.model.Customization
import de.logoapp.core.model.Item
import de.logoapp.core.model.MinimalPair
import de.logoapp.core.model.ItemEdit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Words, minimal pairs, word sets and pictures: the content pack bundled in the app's
 * assets (`assets/content/`), with the adults' changes laid over it (new names, photos,
 * added words; see [Customization]). Changes are stored in the app's private storage.
 */
class ContentRepository(context: Context, private val root: String = "content") {

    private val app = context.applicationContext
    private val assets = app.assets
    private val bitmaps = ConcurrentHashMap<String, Bitmap>()
    private val customFile = File(app.filesDir, "custom/content.json")
    private val photoDir = File(app.filesDir, "custom/photos")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }
    private val lock = Any()

    /** The pack as shipped with the app. */
    val bundled: ContentPack by lazy {
        val text = assets.open("$root/pack.json").bufferedReader().use { it.readText() }
        ContentPackParser.parse(text)
    }

    private val _customization = MutableStateFlow(loadCustomization())
    val customization: StateFlow<Customization> = _customization.asStateFlow()

    private val _packs = MutableStateFlow(_customization.value.applyTo(bundled))

    /** The current pack, including the adults' changes; changes whenever they edit a word. */
    val packs: StateFlow<ContentPack> = _packs.asStateFlow()
    val pack: ContentPack get() = _packs.value

    fun isBundled(itemId: String): Boolean = bundled.items.any { it.id == itemId }

    /** Loads (and caches) the picture of [item]. */
    fun image(item: Item): Bitmap = image(item.image)

    fun image(path: String): Bitmap = bitmaps.getOrPut(path) {
        if (path.startsWith(Item.USER_IMAGE)) {
            val file = File(app.filesDir, "custom/" + path.removePrefix(Item.USER_IMAGE))
            BitmapFactory.decodeFile(file.path) ?: error("Cannot decode photo '$path'")
        } else {
            assets.open("$root/$path").use { BitmapFactory.decodeStream(it) }
                ?: error("Cannot decode image '$path'")
        }
    }

    /** Stores a photo (already cropped and scaled) and returns its path for an item. */
    fun savePhoto(bitmap: Bitmap): String {
        photoDir.mkdirs()
        val name = "${UUID.randomUUID()}.jpg"
        File(photoDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val path = "${Item.USER_IMAGE}photos/$name"
        bitmaps[path] = bitmap
        return path
    }

    /** Changes a bundled word (name, article, syllables, photo). */
    fun edit(itemId: String, edit: ItemEdit) = update { it.copy(edits = it.edits + (itemId to edit)) }

    /** Back to the bundled word and picture. */
    fun reset(itemId: String) = update { it.copy(edits = it.edits - itemId) }

    /** Brings back the bundled picture of [itemId] and keeps a changed name. */
    fun resetImage(itemId: String) = update { c ->
        val edit = c.edits[itemId] ?: return@update c
        val original = bundled.item(itemId)
        val nameChanged = edit.word != original.word || edit.article != original.article || edit.syllables != original.syllables
        c.copy(edits = if (nameChanged) c.edits + (itemId to edit.copy(image = null)) else c.edits - itemId)
    }

    /** Brings back the bundled name (with article and syllables) of [itemId] and keeps a photo. */
    fun resetName(itemId: String) = update { c ->
        val edit = c.edits[itemId] ?: return@update c
        val original = bundled.item(itemId)
        c.copy(
            edits = if (edit.image != null) {
                c.edits + (itemId to ItemEdit(original.word, original.article, original.syllables, edit.image))
            } else {
                c.edits - itemId
            },
        )
    }

    /** Brings back every bundled picture and name; own words stay. */
    fun resetAll() = update { it.copy(edits = emptyMap()) }

    /** Adds a word of the adults' own; returns its id. */
    fun add(word: String, article: Article?, syllables: List<String>, image: String): String {
        val id = "eigen-" + UUID.randomUUID().toString().take(8)
        val item = Item(id, word, article, syllables, image, Customization.OWN_CATEGORY)
        update { it.copy(added = it.added + item) }
        return id
    }

    /** Changes a word the adults added. */
    fun changeAdded(itemId: String, word: String, article: Article?, syllables: List<String>, image: String) = update { c ->
        c.copy(added = c.added.map { if (it.id == itemId) it.copy(word = word, article = article, syllables = syllables, image = image) else it })
    }

    fun delete(itemId: String) = update { c ->
        c.copy(
            added = c.added.filterNot { it.id == itemId },
            addedPairs = c.addedPairs.filterNot { it.a == itemId || it.b == itemId },
        )
    }

    fun isBundledPair(pairId: String): Boolean = bundled.minimalPairs.any { it.id == pairId }

    /** Adds the pair [a]/[b]; returns its id, or null if the two words are already a pair. */
    fun addPair(a: String, b: String, contrast: String): String? {
        val id = Customization.pairId(pack, a, b) ?: return null
        // A bundled pair removed earlier comes back instead of being added twice.
        val bundledPair = bundled.minimalPairs.firstOrNull { setOf(it.a, it.b) == setOf(a, b) }
        if (bundledPair != null) {
            update { it.copy(removedPairs = it.removedPairs - bundledPair.id) }
            return bundledPair.id
        }
        update { it.copy(addedPairs = it.addedPairs + MinimalPair(id, a, b, contrast.trim())) }
        return id
    }

    fun removePair(pairId: String) = update { c ->
        if (isBundledPair(pairId)) {
            c.copy(removedPairs = c.removedPairs + pairId)
        } else {
            c.copy(addedPairs = c.addedPairs.filterNot { it.id == pairId })
        }
    }

    /** Brings back all bundled pairs the adults removed. */
    fun restorePairs() = update { it.copy(removedPairs = emptySet()) }

    private fun update(change: (Customization) -> Customization) {
        synchronized(lock) {
            val next = change(_customization.value)
            customFile.parentFile?.mkdirs()
            val tmp = File(customFile.path + ".tmp")
            tmp.writeText(json.encodeToString(Customization.serializer(), next))
            if (!tmp.renameTo(customFile)) {
                customFile.delete()
                tmp.renameTo(customFile)
            }
            _customization.value = next
            _packs.value = next.applyTo(bundled)
            deleteUnusedPhotos(next)
        }
    }

    private fun deleteUnusedPhotos(custom: Customization) {
        val used = custom.userImages().map { it.substringAfterLast('/') }.toSet()
        photoDir.listFiles()?.filter { it.name !in used }?.forEach { file ->
            bitmaps.remove("${Item.USER_IMAGE}photos/${file.name}")
            file.delete()
        }
    }

    private fun loadCustomization(): Customization {
        if (!customFile.exists()) return Customization()
        return try {
            json.decodeFromString(Customization.serializer(), customFile.readText())
        } catch (e: Exception) {
            // Keep a damaged file for inspection instead of losing it silently.
            customFile.renameTo(File(customFile.path + ".broken"))
            Customization()
        }
    }
}
