package de.logoapp.core.model

import kotlinx.serialization.json.Json

object ContentPackParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): ContentPack = json.decodeFromString(ContentPack.serializer(), text)

    /**
     * Checks a content pack for mistakes that would otherwise only show up while a child plays.
     * Returns a list of human-readable problems; empty means the pack is fine.
     *
     * @param fileExists checks whether a file referenced by the pack exists (e.g. an image).
     */
    fun validate(pack: ContentPack, fileExists: (String) -> Boolean = { true }): List<String> {
        val problems = mutableListOf<String>()
        val itemIds = pack.items.map { it.id }
        val pairIds = pack.minimalPairs.map { it.id }

        itemIds.groupBy { it }.filterValues { it.size > 1 }.keys
            .forEach { problems += "Duplicate item id '$it'" }
        pairIds.groupBy { it }.filterValues { it.size > 1 }.keys
            .forEach { problems += "Duplicate minimal pair id '$it'" }
        pack.wordSets.map { it.id }.groupBy { it }.filterValues { it.size > 1 }.keys
            .forEach { problems += "Duplicate word set id '$it'" }

        for (item in pack.items) {
            if (item.syllables.isEmpty()) problems += "Item '${item.id}' has no syllables"
            val joined = item.syllables.joinToString("")
            if (!joined.equals(item.word.replace(" ", ""), ignoreCase = true)) {
                problems += "Item '${item.id}': syllables '$joined' do not spell '${item.word}'"
            }
            if (!fileExists(item.image)) problems += "Item '${item.id}': image '${item.image}' missing"
            item.audio?.let { if (!fileExists(it)) problems += "Item '${item.id}': audio '$it' missing" }
        }

        val known = itemIds.toSet()
        for (pair in pack.minimalPairs) {
            if (pair.a !in known) problems += "Pair '${pair.id}': unknown item '${pair.a}'"
            if (pair.b !in known) problems += "Pair '${pair.id}': unknown item '${pair.b}'"
            if (pair.a == pair.b) problems += "Pair '${pair.id}': both sides are '${pair.a}'"
        }

        val knownPairs = pairIds.toSet()
        for (set in pack.wordSets) {
            if (set.items.isEmpty() && set.pairs.isEmpty()) problems += "Word set '${set.id}' is empty"
            set.items.filter { it !in known }
                .forEach { problems += "Word set '${set.id}': unknown item '$it'" }
            set.pairs.filter { it !in knownPairs }
                .forEach { problems += "Word set '${set.id}': unknown pair '$it'" }
            set.icon?.let { if (it !in known) problems += "Word set '${set.id}': unknown icon item '$it'" }
        }
        return problems
    }
}
