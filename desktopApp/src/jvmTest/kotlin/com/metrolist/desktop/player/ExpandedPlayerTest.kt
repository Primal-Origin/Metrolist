package com.metrolist.desktop.player

import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayingFrom
import com.metrolist.desktop.state.playback.playingFromName
import com.metrolist.desktop.ui.player.stageSize
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExpandedPlayerTest {
    private fun song(
        id: String,
        artist: String = id,
        album: String? = null,
        playlist: String? = null,
    ) = SongItem(
        id = id,
        title = id,
        thumbnail = null,
        artists = listOf(ArtistTiny(id = null, name = artist)),
        album = album?.let { AlbumTiny(id = null, name = it) },
        queuePlaylistId = playlist,
    )

    @Test
    fun wideStagePutsControlsBesideTheCover() {
        val size = stageSize(width = 1056.dp, height = 784.dp, ratio = 1f)

        assertTrue(size.sideBySide)
        assertEquals(648.dp, size.coverHeight)
        assertEquals(360.dp, size.controlsWidth)
    }

    @Test
    fun narrowStagePutsControlsBelowTheCover() {
        val size = stageSize(width = 640.dp, height = 720.dp, ratio = 1f)

        assertFalse(size.sideBySide)
        assertEquals(480.dp, size.coverHeight)
    }

    @Test
    fun registeredPlaylistNamesTheQueue() {
        val songs = listOf(song("a", playlist = "PL1"), song("b", playlist = "PL1"))

        assertEquals("Mix", playingFromName(songs, mapOf("PL1" to PlayingFrom.Source("Mix", setOf("a")))))
    }

    @Test
    fun collectionHoldingEveryQueuedSongNamesTheQueue() {
        val sources = mapOf("local:liked" to PlayingFrom.Source("Liked", setOf("a", "b", "c")))

        assertEquals("Liked", playingFromName(listOf(song("b"), song("a")), sources))
    }

    @Test
    fun unknownCollectionFallsBackToTheSharedAlbumThenArtist() {
        assertEquals("LP", playingFromName(listOf(song("a", album = "LP"), song("b", album = "LP")), emptyMap()))
        assertEquals("X", playingFromName(listOf(song("a", artist = "X"), song("b", artist = "X")), emptyMap()))
        assertNull(playingFromName(listOf(song("a"), song("b")), emptyMap()))
    }
}
