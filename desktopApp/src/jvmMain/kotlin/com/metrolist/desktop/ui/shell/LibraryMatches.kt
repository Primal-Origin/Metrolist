/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.utils.SearchRanking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

private val TYPING_PAUSE = 120.milliseconds

/** The liked songs that fit [query], best first. Held on this machine, so they show before any online result. */
@Composable
internal fun rememberLibraryMatches(
    query: String,
    limit: Int,
): List<SongItem> {
    val term = query.trim()
    val enabled = Settings.shared.desktopLibrarySearch
    var found by remember { mutableStateOf(emptyList<SongItem>()) }

    LaunchedEffect(term, enabled, limit) {
        if (!enabled || !SearchRanking(term).isUsable) {
            found = emptyList()
            return@LaunchedEffect
        }
        delay(TYPING_PAUSE)
        found = findInLikedSongs(term, limit)
    }
    return if (enabled) found else emptyList()
}

private suspend fun findInLikedSongs(
    query: String,
    limit: Int,
): List<SongItem> =
    withContext(Dispatchers.Default) {
        val ranking = SearchRanking(query)
        val matches =
            SongLikeState.currentLikedSongsDisplay.songs
                .mapNotNull { song ->
                    ranking.score(song.title, song.artists.joinToString(" ") { it.name })?.let { song to it }
                }
                // Equal scores keep the order of the liked songs list.
                .sortedByDescending { it.second }
                .map { it.first }
        BlockedContent.filterSongs(matches).take(limit)
    }
