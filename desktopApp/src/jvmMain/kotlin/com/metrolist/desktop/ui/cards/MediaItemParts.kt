/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.cards

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.withMediaSongs
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.BuiltinPlaylist
import com.metrolist.shared.model.EpisodeItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.displayThumbnailUrl
import com.metrolist.shared.model.toSongItem
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.settings.displayTitle
import com.metrolist.shared.ui.components.Artwork
import com.metrolist.shared.ui.components.libraryArtwork
import com.metrolist.shared.ui.components.libraryCover
import com.metrolist.shared.ui.screens.homeCardSubtitle
import com.metrolist.shared.ui.utils.artistArtworkShape
import org.jetbrains.compose.resources.stringResource

/** The artwork of any library or Home entry, with the covers that playlists can have. */
@Composable
internal fun ItemArtwork(
    item: YTItem,
    modifier: Modifier,
    corner: Dp = CardArtCorner,
    iconSize: Dp = 48.dp,
) {
    val playlist = item as? PlaylistItem
    Artwork(
        thumbnail =
            playlist?.let { libraryArtwork(it.id, it.thumbnail, it.customThumbnail) } ?: item.displayThumbnailUrl,
        icon = null,
        modifier = modifier,
        iconSize = iconSize,
        cornerRadius = corner,
        shape = if (item is ArtistItem) artistArtworkShape(item.id) else RoundedCornerShape(corner),
        cover = playlist?.let { libraryCover(it) },
        localArtwork =
            playlist
                ?.takeIf { it.isLocal && it.customThumbnail.isNullOrBlank() }
                ?.artworkThumbnails,
        isPlaylistArtwork = playlist != null,
    )
}

@Composable
internal fun itemTitle(item: YTItem): String = item.displayTitle

@Composable
internal fun itemSubtitle(item: YTItem): String =
    when (item) {
        is SongItem -> {
            item.artists.displayNames()
        }

        is AlbumItem -> {
            listOf(item.year?.toString() ?: stringResource(Res.string.album), item.artists.displayNames())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        }

        is ArtistItem -> {
            stringResource(Res.string.artist)
        }

        else -> {
            homeCardSubtitle(item).orEmpty()
        }
    }

@Composable
internal fun rememberIsCurrent(id: String): State<Boolean> = remember(id) { derivedStateOf { PlayerState.currentTrack?.id == id } }

/** Whether a card can start this entry itself, without opening it first. */
internal fun canPlayFromCard(item: YTItem): Boolean =
    !item.isUnavailable &&
        when (item) {
            is SongItem, is EpisodeItem, is AlbumItem -> true
            is PlaylistItem -> BuiltinPlaylist.fromId(item.id) == null
            else -> false
        }

internal fun playFromCard(item: YTItem) {
    when (item) {
        is SongItem -> playOrToggle(item)
        is EpisodeItem -> playOrToggle(item.toSongItem())
        else -> playCollection(item)
    }
}

private fun playOrToggle(song: SongItem) {
    if (PlayerState.currentTrack?.id == song.id) PlayerState.togglePlay() else PlayerState.playTrack(song)
}

/** Loads a whole album or playlist, then plays it unless something else was started meanwhile. */
internal fun playCollection(item: YTItem) {
    val generation = PlayerState.reserveExplicitPlaybackGeneration()
    val replacementGeneration = PlayerState.playbackReplacementGeneration
    withMediaSongs(item, emptyList()) { songs ->
        if (generation == PlayerState.explicitPlaybackGeneration) {
            PlayerState.playTrack(
                songs.first(),
                songs,
                advanceGeneration = false,
                expectedReplacementGeneration = replacementGeneration,
            )
        }
    }
}
