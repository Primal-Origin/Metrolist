/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.content.LibraryContentState
import com.metrolist.desktop.state.content.LibraryState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.screens.openLibraryItem
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.playlist
import com.metrolist.shared.generated.resources.you
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.BuiltinPlaylist
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.displayThumbnailUrl
import com.metrolist.shared.settings.HiddenLibraryItem
import com.metrolist.shared.settings.HiddenLibraryItems
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.ui.components.PlaylistCoverImage
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.navigation.Screen
import com.metrolist.shared.ui.screens.libraryAutoPlaylists
import org.jetbrains.compose.resources.stringResource

internal enum class SidebarFilter { PLAYLISTS, ALBUMS, ARTISTS }

internal class SidebarEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val isSelected: Boolean,
    val isPlaying: Boolean,
    val isRound: Boolean,
    val artwork: @Composable (Modifier) -> Unit,
    val onClick: () -> Unit,
)

/** The saved collections the sidebar lists, marked with the one on screen and the one the queue came from. */
@Composable
internal fun sidebarEntries(
    filter: SidebarFilter,
    route: Screen,
): List<SidebarEntry> {
    val playingId =
        PlayerState.currentTrack
            ?.queuePlaylist
            ?.id
            ?.removePrefix("VL")
    val hiddenVersion by HiddenLibraryItems.version.collectAsState()
    val hidden = remember(hiddenVersion) { HiddenLibraryItems.keys() }

    fun <T : YTItem> List<T>.visible(): List<T> = filterNot { HiddenLibraryItem.from(it).key in hidden }.distinctBy { it.id }

    return when (filter) {
        SidebarFilter.PLAYLISTS -> {
            val you = stringResource(Res.string.you)
            val kind = stringResource(Res.string.playlist)
            val weeklyTitle = stringResource(BuiltinPlaylist.WEEKLY.title)
            val monthlyTitle = stringResource(BuiltinPlaylist.MONTHLY.title)
            val automatic =
                libraryAutoPlaylists().map { playlist ->
                    SidebarEntry(
                        key = "auto:${playlist.type}",
                        title = playlist.title,
                        subtitle = playlist.subtitle,
                        isSelected = (route as? Screen.AutoPlaylist)?.type == playlist.type,
                        isPlaying = false,
                        isRound = false,
                        artwork = { IconTile(playlist.icon, it) },
                        onClick = { LibraryState.navigateToAutoPlaylist(playlist.type) },
                    )
                }
            val saved =
                LibraryContentState.libraryItems
                    .filterIsInstance<PlaylistItem>()
                    // The fixed auto playlists are listed above; only the time-based ones come through here.
                    .filter {
                        !it.id.startsWith("auto:") ||
                            it.id == BuiltinPlaylist.WEEKLY.id ||
                            it.id == BuiltinPlaylist.MONTHLY.id
                    }
                    // The heart tile above already opens the liked songs.
                    .filterNot {
                        Settings.shared.showLikedPlaylist &&
                            BuiltinPlaylist.fromId(it.id.removePrefix("VL")) == BuiltinPlaylist.LIKED
                    }.visible()
                    .map { playlist ->
                        val id = playlist.id.removePrefix("VL")
                        SidebarEntry(
                            key = "playlist:${playlist.id}",
                            title =
                                when (playlist.id) {
                                    BuiltinPlaylist.WEEKLY.id -> weeklyTitle
                                    BuiltinPlaylist.MONTHLY.id -> monthlyTitle
                                    else -> playlist.title
                                },
                            subtitle = listOfNotNull(kind, if (playlist.isLocal) you else playlist.author).joinToString(" • "),
                            isSelected = (route as? Screen.Playlist)?.id?.removePrefix("VL") == id,
                            isPlaying = playingId == id,
                            isRound = false,
                            artwork = { PlaylistArtwork(playlist, it) },
                            onClick = { openLibraryItem(playlist) },
                        )
                    }
            automatic + saved
        }

        SidebarFilter.ALBUMS -> {
            val kind = stringResource(Res.string.album)
            LibraryContentState.libraryAlbums.visible().map { album: AlbumItem ->
                SidebarEntry(
                    key = "album:${album.id}",
                    title = album.title,
                    subtitle = listOf(kind, album.artists.displayNames()).filter { it.isNotBlank() }.joinToString(" • "),
                    isSelected = (route as? Screen.Album)?.id == album.id,
                    isPlaying = playingId != null && playingId == album.playlistId,
                    isRound = false,
                    artwork = { AsyncImage(url = album.displayThumbnailUrl, modifier = it) },
                    onClick = { openLibraryItem(album) },
                )
            }
        }

        SidebarFilter.ARTISTS -> {
            val kind = stringResource(Res.string.artist)
            LibraryContentState.libraryArtists.visible().map { artist: ArtistItem ->
                SidebarEntry(
                    key = "artist:${artist.id}",
                    title = artist.title,
                    subtitle = kind,
                    isSelected = (route as? Screen.Artist)?.id == artist.id,
                    isPlaying = false,
                    isRound = true,
                    artwork = { AsyncImage(url = artist.displayThumbnailUrl, modifier = it) },
                    onClick = { openLibraryItem(artist) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistArtwork(
    playlist: PlaylistItem,
    modifier: Modifier,
) {
    // A local playlist without its own cover borrows the artwork of its first song.
    val borrowed =
        playlist.artworkThumbnails
            .firstOrNull()
            ?.takeIf { playlist.isLocal && playlist.customThumbnail.isNullOrBlank() }
    if (borrowed != null) {
        PlaylistCoverImage(url = borrowed, modifier = modifier)
    } else {
        PlaylistCoverImage(playlist = playlist, modifier = modifier)
    }
}

@Composable
private fun IconTile(
    icon: ImageVector,
    modifier: Modifier,
) {
    Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}
