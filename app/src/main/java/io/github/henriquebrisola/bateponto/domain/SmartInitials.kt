package io.github.henriquebrisola.bateponto.domain

import io.github.henriquebrisola.bateponto.domain.model.Player
import java.text.BreakIterator
import java.text.Normalizer
import java.util.Locale

/**
 * Computes the shortest unambiguous display label ("smart initial") for every active player.
 *
 * Rules:
 * 1. Trims and collapses repeated whitespace. Blank names become sequential fallbacks
 *    (e.g., P1/P2 in EN or J1/J2 in PT-BR).
 * 2. Splits names by Unicode grapheme clusters so emojis and combining characters are never broken.
 * 3. Compares prefixes case-insensitively and diacritic-insensitively while preserving the
 *    player's original spelling in the displayed result.
 * 4. If one name is a strict prefix of another (e.g. "Ana" and "Ana Clara"), the shorter name
 *    stays intact ("Ana") and the longer advances past any whitespace to the first distinguishing
 *    character ("Ana C").
 * 5. If two or more players share the exact same normalized name (e.g. "Ana" and "ana"),
 *    they receive sequential numeric suffixes ("Ana 1", "Ana 2") while other distinct players
 *    continue using minimal prefixes ("Arthur" -> "Ar", "Henrique" -> "H").
 */
object SmartInitials {

    private val whitespaceRegex = Regex("\\s+")
    private val diacriticsRegex = Regex("\\p{Mn}+")

    private data class ParsedName(
        val playerId: String,
        val cleanName: String,
        val displayClusters: List<String>,
        val normalizedClusters: List<String>,
        val normalizedFullKey: String,
    )

    fun compute(
        players: List<Player>,
        fallbackPrefix: String = "P",
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>(players.size)
        val namedEntries = mutableListOf<ParsedName>()
        var unnamedCounter = 0

        for (player in players) {
            val cleaned = player.name.trim().replace(whitespaceRegex, " ")
            if (cleaned.isEmpty()) {
                unnamedCounter++
                result[player.id] = "$fallbackPrefix$unnamedCounter"
            } else {
                val clusters = splitGraphemeClusters(cleaned)
                val normalized = clusters.map(::normalizeCluster)
                namedEntries.add(
                    ParsedName(
                        playerId = player.id,
                        cleanName = cleaned,
                        displayClusters = clusters,
                        normalizedClusters = normalized,
                        normalizedFullKey = normalized.joinToString(""),
                    )
                )
            }
        }

        if (namedEntries.isEmpty()) return result

        // Group entries with identical normalized full names (e.g. "Ana" and "ana")
        val groupedByKey = namedEntries.groupBy { it.normalizedFullKey }
        val uniqueRepresentatives = groupedByKey.values.map { it.first() }

        for ((key, group) in groupedByKey) {
            if (group.size > 1) {
                // Identical normalized names -> preserve original spelling + sequential 1-based suffix
                group.forEachIndexed { idx, entry ->
                    result[entry.playerId] = "${entry.cleanName} ${idx + 1}"
                }
            } else {
                val entry = group.first()
                val others = uniqueRepresentatives.filter { it.normalizedFullKey != key }
                val prefixLen = findShortestUniquePrefixLength(entry.normalizedClusters, others.map { it.normalizedClusters })
                result[entry.playerId] = entry.displayClusters.take(prefixLen).joinToString("")
            }
        }

        return result
    }

    private fun findShortestUniquePrefixLength(
        target: List<String>,
        others: List<List<String>>,
    ): Int {
        if (target.isEmpty()) return 0
        if (others.isEmpty()) return 1

        var len = 1
        while (len <= target.size) {
            // Never stop on a trailing space (e.g., "Ana " must advance to "Ana C")
            if (target[len - 1].isBlank() && len < target.size) {
                len++
                continue
            }

            val prefix = target.subList(0, len)
            val collides = others.any { other ->
                other.size >= len && other.subList(0, len) == prefix
            }
            if (!collides) {
                return len
            }
            len++
        }

        // Strict prefix of another name (e.g. "Ana" vs "Ana Clara"): return full shorter name
        return target.size
    }

    internal fun splitGraphemeClusters(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(text)
        val clusters = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            clusters.add(text.substring(start, end))
            start = end
            end = iterator.next()
        }
        return clusters
    }

    private fun normalizeCluster(cluster: String): String {
        val decomposed = Normalizer.normalize(cluster, Normalizer.Form.NFD)
        val withoutMarks = diacriticsRegex.replace(decomposed, "")
        return withoutMarks.lowercase(Locale.ROOT)
    }
}
