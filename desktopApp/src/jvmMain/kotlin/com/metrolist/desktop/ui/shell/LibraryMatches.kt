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
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.toSongItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.utils.SearchRanking
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import kotlin.time.Duration.Companion.milliseconds

private val TYPING_PAUSE = 120.milliseconds
internal const val MAX_LIBRARY_MATCHES = 3

/** The library songs that fit [query] best. Read from the database, so they show before any online result. */
@Composable
internal fun rememberLibraryMatches(query: String): List<SongItem> {
    val term = query.trim()
    val enabled = Settings.shared.desktopLibrarySearch
    var found by remember { mutableStateOf(emptyList<SongItem>()) }

    LaunchedEffect(term, enabled) {
        if (!enabled || !SearchRanking(term).isUsable) {
            found = emptyList()
            return@LaunchedEffect
        }
        delay(TYPING_PAUSE)
        try {
            found = findInLibrary(term)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Online results still show.
            found = emptyList()
        }
    }
    return if (enabled) found else emptyList()
}

private suspend fun findInLibrary(query: String): List<SongItem> =
    withContext(Dispatchers.Default) {
        val dao = GlobalContext.get().get<MusicDatabase>().dao()
        val ranking = SearchRanking(query)
        val ids =
            dao
                .ownedSongSearchRows()
                .mapNotNull { row ->
                    val title = row.customTitle ?: row.title
                    val artists = row.customArtist ?: row.artistNames?.replace('\u001F', ' ').orEmpty()
                    ranking.score(title, artists)?.let { row.id to it }
                }
                // The rows arrive most played first, and equal scores keep that order.
                .sortedByDescending { it.second }
                .take(MAX_LIBRARY_MATCHES)
                .map { it.first }
        val songs = dao.getSongsByIds(ids).associateBy { it.id }
        BlockedContent.filterSongs(ids.mapNotNull { songs[it]?.toSongItem() })
    }
