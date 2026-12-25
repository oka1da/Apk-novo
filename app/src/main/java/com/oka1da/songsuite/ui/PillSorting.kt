package com.oka1da.songsuite.ui

import com.oka1da.songsuite.data.Playlist
import com.oka1da.songsuite.data.Song

internal fun pillSortOptions(pill: String): List<Pair<String, String>> = when (pill) {
    "Setlists" -> listOf("az" to "A–Z", "za" to "Z–A", "count" to "Mais músicas", "recent" to "Recentes")
    "Estilo", "Afinação", "Tom", "Artista" -> listOf("az" to "A–Z", "za" to "Z–A", "count" to "Mais músicas")
    else -> listOf("az" to "A–Z", "za" to "Z–A", "recent" to "Recentes", "freq" to "Mais tocadas",
        "artist" to "Artista", "key" to "Tom", "capo" to "Capotraste")
}

internal fun sortedSongs(songs: List<Song>, mode: String, recents: List<String> = emptyList()): List<Song> {
    val recentRank = recents.withIndex().associate { it.value to it.index }
    val fallback = compareBy<Song> { searchable(it.title) }.thenBy { it.id }
    val comparator = when (mode) {
        "za" -> compareByDescending<Song> { searchable(it.title) }.thenBy { it.id }
        "recent" -> compareBy<Song> { recentRank[it.id] ?: Int.MAX_VALUE }.thenByDescending { it.updatedAt }.then(fallback)
        "freq" -> compareByDescending<Song> { it.json.optInt("playCount", it.json.optInt("views")) }
            .thenBy { recentRank[it.id] ?: Int.MAX_VALUE }.then(fallback)
        "artist" -> compareBy<Song> { searchable(it.artist) }.then(fallback)
        "key" -> compareBy<Song> { keyRank(it.key) }.then(fallback)
        "capo" -> compareBy<Song> { it.capo }.then(fallback)
        else -> fallback
    }
    return songs.sortedWith(comparator)
}

internal fun sortedPlaylists(playlists: List<Playlist>, mode: String): List<Playlist> = playlists.sortedWith(when (mode) {
    "za" -> compareByDescending<Playlist> { searchable(it.name) }.thenBy { it.id }
    "count" -> compareByDescending<Playlist> { it.songIds.size }.thenBy { searchable(it.name) }
    "recent" -> compareByDescending<Playlist> { it.updatedAt }.thenBy { searchable(it.name) }
    else -> compareBy<Playlist> { searchable(it.name) }.thenBy { it.id }
})

internal fun sortedGroups(groups: Map<String, List<Song>>, mode: String): List<Map.Entry<String, List<Song>>> =
    groups.entries.sortedWith(when (mode) {
        "za" -> compareByDescending<Map.Entry<String, List<Song>>> { searchable(it.key) }
        "count" -> compareByDescending<Map.Entry<String, List<Song>>> { it.value.size }.thenBy { searchable(it.key) }
        else -> compareBy<Map.Entry<String, List<Song>>> { searchable(it.key) }
    })

private fun keyRank(value: String): Int {
    val note = Regex("^[A-G](?:#|B)?").find(value.trim().uppercase())?.value ?: return Int.MAX_VALUE
    return listOf("C", "C#", "DB", "D", "D#", "EB", "E", "F", "F#", "GB", "G", "G#", "AB", "A", "A#", "BB", "B")
        .indexOfFirst { note == it }.takeIf { it >= 0 } ?: Int.MAX_VALUE
}
