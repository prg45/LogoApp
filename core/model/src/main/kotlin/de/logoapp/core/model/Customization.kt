package de.logoapp.core.model

import kotlinx.serialization.Serializable

/** The adult's changes to a bundled word: new name, article, syllables and/or photo. */
@Serializable
data class ItemEdit(
    val word: String,
    val article: Article? = null,
    val syllables: List<String>,
    /** A photo taken or chosen by the adult (see [Item.USER_IMAGE]); null keeps the bundled picture. */
    val image: String? = null,
)

/**
 * Everything the adults changed or added in the parent area. Stored on the device and laid
 * over the bundled content pack, so that app updates can still bring new words and pictures.
 */
@Serializable
data class Customization(
    val version: Int = 1,
    /** Changes to bundled words, by item id. */
    val edits: Map<String, ItemEdit> = emptyMap(),
    /** Words added by the adults, with their own photos. */
    val added: List<Item> = emptyList(),
    /** Word pairs added by the adults (for „Hör genau!“ and „Was ist das?“). */
    val addedPairs: List<MinimalPair> = emptyList(),
    /** Ids of bundled word pairs the adults removed. */
    val removedPairs: Set<String> = emptySet(),
) {
    fun applyTo(pack: ContentPack): ContentPack {
        val changed = pack.items.map { item ->
            val edit = edits[item.id] ?: return@map item
            item.copy(
                word = edit.word,
                article = edit.article,
                syllables = edit.syllables,
                image = edit.image ?: item.image,
                // A renamed word may no longer contain its target sounds or match a recording.
                sounds = if (edit.word == item.word) item.sounds else emptyList(),
                audio = if (edit.word == item.word) item.audio else null,
            )
        }
        val bundledIds = pack.items.map { it.id }.toSet()
        val items = changed + added.filter { it.id !in bundledIds }
        val itemIds = items.map { it.id }.toSet()
        val bundledPairIds = pack.minimalPairs.map { it.id }.toSet()
        // A pair whose word was deleted goes with it.
        val pairs = (pack.minimalPairs.filter { it.id !in removedPairs } + addedPairs.filter { it.id !in bundledPairIds })
            .filter { it.a in itemIds && it.b in itemIds }
        val pairIds = pairs.map { it.id }.toSet()
        return pack.copy(
            items = items,
            minimalPairs = pairs,
            wordSets = pack.wordSets.map { set -> set.copy(pairs = set.pairs.filter { it in pairIds }) },
        )
    }

    /** Every photo file still in use (so that others can be deleted). */
    fun userImages(): Set<String> =
        (edits.values.mapNotNull { it.image } + added.map { it.image })
            .filter { it.startsWith(Item.USER_IMAGE) }
            .toSet()

    companion object {
        /** Id for a new pair of [a] and [b]; null if the two words already form a pair in [pack]. */
        fun pairId(pack: ContentPack, a: String, b: String): String? {
            if (a == b) return null
            if (pack.minimalPairs.any { setOf(it.a, it.b) == setOf(a, b) }) return null
            val base = "$a-$b"
            return generateSequence(1) { it + 1 }.map { if (it == 1) base else "$base-$it" }
                .first { id -> pack.minimalPairs.none { it.id == id } }
        }

        /** Category of words added by the adults. */
        const val OWN_CATEGORY = "eigene"

        /**
         * Splits what the adult typed into syllables: „Ba-na-ne“ → [Ba, na, ne].
         * Without hyphens the word counts as one syllable.
         */
        fun syllablesOf(typed: String, word: String): List<String> {
            val parts = typed.split('-', '·', '|').map { it.trim() }.filter { it.isNotEmpty() }
            return if (parts.isEmpty() || !parts.joinToString("").equals(word.replace(" ", ""), ignoreCase = true)) {
                listOf(word)
            } else {
                parts
            }
        }
    }
}
