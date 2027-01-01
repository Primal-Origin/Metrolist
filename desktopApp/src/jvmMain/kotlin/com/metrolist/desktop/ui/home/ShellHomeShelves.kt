/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.home

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.BrowseItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.isVideoShelf
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.screens.HomeShelfHeaderAction
import com.metrolist.shared.ui.screens.HomeShelfOverride
import com.metrolist.shared.ui.screens.HomeShelfStyle
import com.metrolist.shared.ui.screens.headerNavigationAction

/**
 * Home in Spotify's shape: tiles for the speed dial, one full-width row of cards per section and short columns
 * for song lists. Moods and long song lists keep the default layout.
 */
@Composable
internal fun rememberShellHomeShelves(
    onItemClick: (YTItem) -> Unit,
    onItemMenu: (YTItem) -> Unit,
    onShowSurpriseMenu: () -> Unit,
    onOpenSection: (HomeShelf) -> Unit,
): HomeShelfOverride {
    val click by rememberUpdatedState(onItemClick)
    val menu by rememberUpdatedState(onItemMenu)
    val surpriseMenu by rememberUpdatedState(onShowSurpriseMenu)
    val openSection by rememberUpdatedState(onOpenSection)

    return remember {
        HomeShelfOverride(
            handles = ::isShellShelf,
            content = { shelf ->
                BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                    // Read here: the column below hides the outer scope's size.
                    val width = maxWidth
                    val edge = if (width >= 840.dp) 24.dp else 16.dp
                    Column(Modifier.fillMaxWidth()) {
                        shelf.chipTitle?.let { title ->
                            Text(
                                title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = edge, end = edge, bottom = 12.dp),
                            )
                        }
                        if (shelf.style == HomeShelfStyle.SPEED_DIAL) {
                            QuickAccessGrid(
                                shelf = shelf,
                                width = width,
                                edge = edge,
                                onItemClick = { click(it) },
                                onItemMenu = { menu(it) },
                                onSurpriseMenu = { surpriseMenu() },
                            )
                        } else {
                            ShelfHeader(
                                shelf = shelf,
                                edge = edge,
                                onOpen = openAction(shelf, { click(it) }, { openSection(it) }),
                            )
                            // The same rule the default layout uses to pick rows over cards.
                            val asColumns =
                                shelf.style == HomeShelfStyle.SONG_GRID &&
                                    ((shelf.rows ?: 2) != 2 || shelf.compactRows) &&
                                    !shelf.items.isVideoShelf()
                            if (asColumns) {
                                SongColumns(shelf, width, edge, { click(it) }, { menu(it) })
                            } else {
                                CardRow(shelf, width, edge, { click(it) }, { menu(it) })
                            }
                        }
                    }
                }
            },
        )
    }
}

private fun isShellShelf(shelf: HomeShelf): Boolean =
    when (shelf.style) {
        HomeShelfStyle.SPEED_DIAL,
        HomeShelfStyle.CAROUSEL,
        HomeShelfStyle.ALBUM_CAROUSEL,
        HomeShelfStyle.SIMILAR_TO,
        HomeShelfStyle.SONG_GRID,
        -> true

        HomeShelfStyle.SONG_LIST -> shelf.items.isVideoShelf()

        HomeShelfStyle.MOOD_AND_GENRES -> false
    }

private fun openAction(
    shelf: HomeShelf,
    onItemClick: (YTItem) -> Unit,
    onOpenSection: (HomeShelf) -> Unit,
): (() -> Unit)? =
    when (shelf.headerNavigationAction(hasSectionPage = true)) {
        HomeShelfHeaderAction.LOCAL -> {
            { onOpenSection(shelf) }
        }

        HomeShelfHeaderAction.BROWSE -> {
            shelf.browseId?.takeIf { it.isNotBlank() }?.let { id ->
                { onItemClick(BrowseItem(id, shelf.title, params = shelf.params)) }
            }
        }

        else -> {
            null
        }
    }
