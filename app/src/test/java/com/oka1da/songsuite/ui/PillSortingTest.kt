package com.oka1da.songsuite.ui

import com.oka1da.songsuite.data.Library
import com.oka1da.songsuite.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class PillSortingTest {
    @Test fun orderingChangesVisibleSongsAndGroups() {
        val library = Library.fromJson("""{"songs":[
            {"id":"a","title":"Alfa","key":"G","playCount":1},
            {"id":"b","title":"Beta","key":"C","playCount":9},
            {"id":"c","title":"Zeta","key":"Am","playCount":2}]}""")
        val songs = library.songs
        assertEquals(listOf("c", "b", "a"), sortedSongs(songs, "za").map { it.id })
        assertEquals(listOf("b", "c", "a"), sortedSongs(songs, "freq").map { it.id })
        assertEquals(listOf("b", "a", "c"), sortedSongs(songs, "key").map { it.id })
        val groups = mapOf("Pop" to songs.take(2), "Jazz" to songs.takeLast(1))
        assertEquals(listOf("Pop", "Jazz"), sortedGroups(groups, "count").map { it.key })
    }

    @Test fun pillSortPreferenceRoundTripsWithLibrary() {
        val original = Library(settings = UserSettings(pillSorts = mapOf("Todas" to "recent", "custom:bar" to "za")))
        assertEquals(original.settings.pillSorts, Library.fromJson(original.toJson()).settings.pillSorts)
    }
}
