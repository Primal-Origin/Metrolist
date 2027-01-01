/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.utils

import kotlin.math.abs
import kotlin.math.min

/**
 * Forgiving matching of what someone types, such as a song name followed by a half remembered artist, against a
 * song's title and artists.
 */
class SearchRanking(
    query: String,
) {
    private val words = words(query)
    private val phrase = words.joinToString(" ")

    val isUsable: Boolean = words.sumOf { it.length } >= 2

    /** How well the song fits, or null when too much of the query is missing from it. */
    fun score(
        title: String,
        artists: String,
    ): Double? {
        if (!isUsable) return null
        val titleWords = words(title)
        val artistWords = words(artists)
        var total = 0.0
        var matched = 0
        var inTitle = false
        var inArtists = false
        words.forEach { word ->
            val fromTitle = bestOf(word, titleWords)
            val fromArtists = bestOf(word, artistWords) * ARTIST_WEIGHT
            val best = maxOf(fromTitle, fromArtists)
            if (best > 0.0) {
                matched++
                total += best
                if (fromTitle >= fromArtists) inTitle = true else inArtists = true
            }
        }
        // With three words or more, one may be remembered wrongly.
        val required = if (words.size >= FORGIVEN_FROM) words.size - 1 else words.size
        if (matched < required) return null
        var score = total / words.size
        if (titleWords.joinToString(" ").startsWith(phrase)) score += PHRASE_BONUS
        if (inTitle && inArtists) score += BOTH_BONUS
        return score
    }

    private fun bestOf(
        typed: String,
        words: List<String>,
    ): Double {
        val single = words.maxOfOrNull { closeness(typed, it, inParts = true) } ?: 0.0
        // Neighbours written together, so that "heatwaves" finds "Heat Waves". Only the whole pair counts.
        val joined = words.zipWithNext { first, second -> closeness(typed, first + second, inParts = false) }
        return maxOf(single, joined.maxOrNull() ?: 0.0)
    }

    private fun closeness(
        typed: String,
        word: String,
        inParts: Boolean,
    ): Double {
        if (typed == word) return 1.0
        if (typed.length >= 2 && word.startsWith(typed)) return 0.9
        if (inParts && typed.length >= 4 && word.contains(typed)) return 0.7
        val allowed =
            when {
                typed.length <= 3 -> 0
                typed.length <= 6 -> 1
                else -> 2
            }
        // Short words with another first letter are usually other words.
        if (allowed == 0 || (typed.length <= 5 && typed[0] != word.firstOrNull())) return 0.0
        if (abs(typed.length - word.length) <= allowed) {
            val edits = edits(typed, word)
            if (edits <= allowed) return 0.8 - 0.15 * edits
        }
        // A typo in a word that is still being typed.
        if (inParts && typed.length >= 5 && word.length > typed.length && edits(typed, word.take(typed.length)) <= 1) return 0.55
        return 0.0
    }

    /** Edit distance in which swapping two neighbouring letters counts once. */
    private fun edits(
        a: String,
        b: String,
    ): Int {
        var twoBack = IntArray(b.length + 1)
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = min(min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = min(value, twoBack[j - 2] + 1)
                }
                current[j] = value
            }
            val spare = twoBack
            twoBack = previous
            previous = current
            current = spare
        }
        return previous[b.length]
    }

    private fun words(text: String): List<String> =
        text
            .normalizeForSearch()
            .replace("'", "")
            .replace("’", "")
            .split(SEPARATORS)
            .filter { it.isNotEmpty() }

    private companion object {
        const val ARTIST_WEIGHT = 0.85
        const val FORGIVEN_FROM = 3
        const val PHRASE_BONUS = 0.3
        const val BOTH_BONUS = 0.15
        val SEPARATORS = Regex("[^\\p{L}\\p{N}\\p{M}]+")
    }
}

private val PLAY_COUNT = Regex("([0-9]+(?:[.,][0-9]+)*)\\s*([KMB])?", RegexOption.IGNORE_CASE)

/** The number behind a label such as "195m plays", or zero without one. */
fun playCountOf(label: String?): Long {
    val match = label?.let { PLAY_COUNT.find(it) } ?: return 0
    val (number, unit) = match.destructured
    val scale =
        when (unit.uppercase()) {
            "K" -> 1_000.0
            "M" -> 1_000_000.0
            "B" -> 1_000_000_000.0
            else -> 1.0
        }
    // Without a unit the separators group digits. With one they mark decimals.
    val value = if (unit.isEmpty()) number.filter { it.isDigit() } else number.replace(',', '.')
    return ((value.toDoubleOrNull() ?: return 0) * scale).toLong()
}
