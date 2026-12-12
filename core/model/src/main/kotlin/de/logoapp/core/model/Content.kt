package de.logoapp.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Grammatical article, needed for natural sentences such as „Das ist die Kanne.“ */
@Serializable
enum class Article(val nominative: String) {
    @SerialName("der") DER("der"),
    @SerialName("die") DIE("die"),
    @SerialName("das") DAS("das"),
}

/** Where a target sound occurs in a word (Anlaut, Inlaut, Auslaut). */
@Serializable
enum class SoundPosition {
    @SerialName("initial") INITIAL,
    @SerialName("medial") MEDIAL,
    @SerialName("final") FINAL,
}

@Serializable
data class TargetSound(
    /** The sound, e.g. "k", "t", "sch", "s". */
    val sound: String,
    val position: SoundPosition,
)

/** One word with its picture: the basic building block of all games. */
@Serializable
data class Item(
    val id: String,
    val word: String,
    /** Null for words used without an article, e.g. „Mama“, „Ja“, „Trinken“. */
    val article: Article? = null,
    /** Spoken syllables (Sprechsilben), e.g. ["Ba", "na", "ne"]. */
    val syllables: List<String>,
    /**
     * Path of the picture, relative to the content pack's root; pictures added by the
     * parents start with [USER_IMAGE] and live in the app's private storage.
     */
    val image: String,
    val category: String,
    val sounds: List<TargetSound> = emptyList(),
    /** Optional human recording, relative to the content pack's root. */
    val audio: String? = null,
) {
    val syllableCount: Int get() = syllables.size

    /** „die Kanne“, or just the word if it has no article. */
    val withArticle: String get() = article?.let { "${it.nominative} $word" } ?: word

    val hasUserImage: Boolean get() = image.startsWith(USER_IMAGE)

    companion object {
        const val USER_IMAGE = "user:"
    }
}

/** Two words that differ in a single sound, e.g. Kanne/Tanne (contrast "k–t"). */
@Serializable
data class MinimalPair(
    val id: String,
    val a: String,
    val b: String,
    val contrast: String,
)

/**
 * A selectable list of exercises, e.g. „k – t“ or „Wörter mit 1–2 Silben“.
 * A set either lists items or minimal pairs; which one a game needs is up to the game.
 */
@Serializable
data class WordSet(
    val id: String,
    val title: String,
    val items: List<String> = emptyList(),
    val pairs: List<String> = emptyList(),
    /** Ids of the games this set is meant for; empty means every game that can use it. */
    val games: List<String> = emptyList(),
    /** Item whose picture stands for the set; sets with an icon are the bundled picture boards. */
    val icon: String? = null,
) {
    fun isFor(gameId: String): Boolean = games.isEmpty() || gameId in games
}

@Serializable
data class ContentPack(
    val items: List<Item>,
    val minimalPairs: List<MinimalPair> = emptyList(),
    val wordSets: List<WordSet> = emptyList(),
) {
    private val itemsById: Map<String, Item> by lazy { items.associateBy { it.id } }
    private val pairsById: Map<String, MinimalPair> by lazy { minimalPairs.associateBy { it.id } }

    fun item(id: String): Item = itemsById[id] ?: error("Unknown item '$id'")
    fun pair(id: String): MinimalPair = pairsById[id] ?: error("Unknown minimal pair '$id'")

    fun itemsOf(set: WordSet): List<Item> = set.items.map(::item)
    /** Words that differ from [itemId] in one sound (its minimal-pair partners). */
    fun partnersOf(itemId: String): List<Item> = minimalPairs.mapNotNull {
        when (itemId) {
            it.a -> item(it.b)
            it.b -> item(it.a)
            else -> null
        }
    }

    fun pairsOf(set: WordSet): List<Pair<Item, Item>> =
        set.pairs.map(::pair).map { item(it.a) to item(it.b) }
}
