package com.metrolist.desktop.state.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.MusicQueueEntry
import com.metrolist.shared.playback.QUEUE_SOURCE_ADDED_MANUALLY
import com.metrolist.shared.playback.isRecommendationGeneratedQueueSource
import com.metrolist.shared.settings.Settings

/**
 * Names the collection the queue was started from, for the "Playing from" line. Desktop playback does not keep
 * that name, so the collection screens register what they show and a new queue is matched against it.
 */
internal object PlayingFrom {
    class Source(
        val name: String,
        val songIds: Set<String>,
    )

    private const val MAX_SOURCES = 16
    private const val SAVED_SAMPLE = 8
    private val sources = LinkedHashMap<String, Source>()
    private var resolvedKey = -1L
    private var resolvedName: String? = null

    /** Changes on every registration, so a name that was unknown can be looked up again. */
    var revision by mutableIntStateOf(0)
        private set

    fun register(
        id: String,
        name: String,
        songs: List<SongItem>,
    ) {
        if (name.isBlank() || songs.isEmpty()) return
        val key = id.removePrefix("VL")
        sources.remove(key)
        sources[key] = Source(name, songs.mapTo(hashSetOf()) { it.id })
        while (sources.size > MAX_SOURCES) sources.remove(sources.keys.first())
        revision++
    }

    /** The name is kept for as long as the queue lives, so browsing other collections does not rename it. */
    fun nameFor(entries: List<MusicQueueEntry>): String? {
        val own = entries.filter { isFromCollection(it.song) }
        val key = own.minOfOrNull { it.key } ?: return null
        if (key != resolvedKey || resolvedName == null) {
            resolvedKey = key
            resolvedName = resolve(own.map { it.song })
        }
        return resolvedName
    }

    /** A name found through a collection screen is saved, because the queue outlives the app and the registry does not. */
    private fun resolve(songs: List<SongItem>): String? {
        registeredName(songs, sources)?.let { name ->
            val sample = songs.take(SAVED_SAMPLE).joinToString(",") { it.id }
            Settings.shared.desktopPlayingFrom = "$sample\n$name"
            return name
        }
        return savedName(songs, Settings.shared.desktopPlayingFrom) ?: sharedName(songs)
    }

    private fun isFromCollection(song: SongItem): Boolean =
        !song.queueSourceTitle.isRecommendationGeneratedQueueSource() && song.queueSourceTitle != QUEUE_SOURCE_ADDED_MANUALLY
}

/** [songs] are the queued songs that neither autoplay nor the user added. */
internal fun registeredName(
    songs: List<SongItem>,
    sources: Map<String, PlayingFrom.Source>,
): String? {
    songs.firstNotNullOfOrNull { it.queuePlaylist }?.let { playlist ->
        playlist.title?.takeIf { it.isNotBlank() }?.let { return it }
        playlist.id?.let { id -> sources[id.removePrefix("VL")]?.let { return it.name } }
    }
    if (songs.size < 2) return null
    return sources.values.lastOrNull { source -> songs.all { it.id in source.songIds } }?.name
}

/** [saved] is a line of song ids followed by a line with the name of the queue they came from. */
internal fun savedName(
    songs: List<SongItem>,
    saved: String,
): String? {
    val ids = saved.substringBefore('\n', "").split(',').filter { it.isNotEmpty() }
    if (ids.isEmpty()) return null
    val queued = songs.mapTo(hashSetOf()) { it.id }
    return saved.substringAfter('\n').takeIf { queued.containsAll(ids) }
}

/** The album or artist every song has in common. */
internal fun sharedName(songs: List<SongItem>): String? {
    if (songs.size < 2) return null
    songs
        .map { it.album?.name }
        .distinct()
        .singleOrNull()
        ?.let { return it }
    return songs.map { it.artists.firstOrNull()?.name }.distinct().singleOrNull()
}
