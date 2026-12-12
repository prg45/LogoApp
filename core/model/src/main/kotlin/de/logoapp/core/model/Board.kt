package de.logoapp.core.model

import kotlinx.serialization.Serializable

/**
 * One picture board of the game „Bildertafel“, e.g. „Essen“ or „Spielsachen“: its name (said
 * when the child opens it), the item whose picture stands for it, and its pictures in order.
 */
@Serializable
data class Board(
    val id: String,
    val name: String,
    /** Item id of the board's picture; null (or a deleted item) uses the board's first picture. */
    val icon: String? = null,
    val items: List<String> = emptyList(),
) {
    /** The board with only the items that exist in [pack]. */
    fun within(pack: ContentPack): Board {
        val known = pack.items.map { it.id }.toSet()
        return copy(items = items.filter { it in known }, icon = icon?.takeIf { it in known })
    }

    /** The picture standing for the board, or null for an empty board without icon. */
    fun iconItem(pack: ContentPack): Item? {
        val b = within(pack)
        return (b.icon ?: b.items.firstOrNull())?.let(pack::item)
    }

    companion object {
        /** The bundled boards: the word sets of [gameId] that have an icon. */
        fun defaults(pack: ContentPack, gameId: String): List<Board> =
            pack.wordSets.filter { it.icon != null && it.isFor(gameId) && it.items.isNotEmpty() }
                .map { Board(it.id, it.title, it.icon, it.items) }
    }
}
