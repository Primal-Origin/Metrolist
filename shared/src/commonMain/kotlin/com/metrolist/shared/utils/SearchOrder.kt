/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.utils

import com.metrolist.shared.model.SearchSummary
import com.metrolist.shared.model.SearchSummaryPage
import com.metrolist.shared.model.SongItem

/** Puts the most played of the songs that fit the query first. The others keep the order the search gave them. */
fun List<SongItem>.popularFirst(query: String): List<SongItem> {
    val ranking = SearchRanking(query)
    val (fitting, others) = partition { ranking.score(it.title, it.artists.joinToString(" ") { artist -> artist.name }) != null }
    return fitting.sortedByDescending { playCountOf(it.playCountText) } + others
}

/**
 * Leads the results with the songs already in the library, then the top result, with popular songs ahead of the
 * rest. A song from the library is not listed a second time.
 */
fun SearchSummaryPage.withLibraryFirst(
    query: String,
    libraryTitle: String,
    library: List<SongItem>,
): SearchSummaryPage {
    val owned = library.mapTo(hashSetOf()) { it.id }
    val online =
        summaries.mapNotNull { summary ->
            val rest = summary.items.filterNot { it is SongItem && it.id in owned }
            val songs = rest.filterIsInstance<SongItem>()
            val items = if (!summary.isTopResult && songs.size == rest.size) songs.popularFirst(query) else rest
            if (items.isEmpty()) null else summary.copy(items = items)
        }
    val mine = if (library.isEmpty()) emptyList() else listOf(SearchSummary(libraryTitle, library))
    return copy(summaries = mine + online)
}
