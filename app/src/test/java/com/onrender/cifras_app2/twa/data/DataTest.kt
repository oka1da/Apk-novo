package com.onrender.cifras_app2.twa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTest {

    @Test
    fun recognizesChordLinesButNotLyrics() {
        assertTrue(Chords.isChordLine("[Intro] G7M  D/F#  Em7  F#7(4/9)"))
        assertFalse(Chords.isChordLine("Cai, cai, balão, cai, cai, balão"))
        assertFalse(Chords.isChordLine("Tom: G"))
        assertFalse(Chords.isChordLine("E|---0---2---|"))
        assertFalse(Chords.isChordLine("B|      |"))
        assertTrue(Chords.isChordLine("C | G | Am |"))
    }

    @Test
    fun transposesChordsKeepingColumnsAndLyrics() {
        assertEquals("D      A7/C#\nA casa caiu", Chords.transpose("C      G7/B\nA casa caiu", 2, "C"))
        assertEquals("Bb  Eb-F", Chords.transpose("C   F-G", -2, "F"))
    }

    @Test
    fun mergeKeepsNewestSongAndUnknownFields() {
        val local = Library.fromJson("""{"songs":[{"id":"1","title":"Nova","updatedAt":20}]}""")
        val backup = Library.fromJson(
            """{"songs":[{"id":"1","title":"Velha","updatedAt":10},{"id":"2","artist":null,"scrollTiming":{"durationSec":90}}],
               "playlists":[{"id":"p","name":"Show","songIds":["2","apagada","1"]}]}""",
        )

        val saved = Library.fromJson(local.merge(backup).toJson())

        assertEquals(listOf("Nova", ""), saved.songs.map { it.title })
        assertEquals("", saved.songs[1].artist)
        assertEquals(90, saved.songs[1].json.getJSONObject("scrollTiming").getInt("durationSec"))
        assertEquals(listOf("2", "1"), saved.songsOf(saved.playlists.single()).map { it.id })
    }

    @Test
    fun editingSongKeepsOriginalAndUnknownFields() {
        val library = Library.fromJson(
            """{"songs":[{"id":"1","title":"A","capo":2,"originalContent":"C","scrollTiming":{"durationSec":90},"bpm":100}]}""",
        )

        val song = library.saveSong("1", SongDraft(title = " B ", artist = "X", bpm = "999", content = "D"), 50)
            .song("1")!!

        assertEquals("B", song.title)
        assertEquals("Outros", song.style)
        assertEquals(2, song.capo)
        assertFalse(song.json.has("bpm"))
        assertEquals("C", song.json.getString("originalContent"))
        assertTrue(song.json.has("scrollTiming"))
        assertEquals("A", library.songs.single().title)
    }

    @Test
    fun deletingSongCleansReferencesAndImportRestoresIt() {
        val backup = Library.fromJson(
            """{"songs":[{"id":"1"},{"id":"2"}],"playlists":[{"id":"p","songIds":["1","2"],"skippedSongIds":["1"]}],
               "prefs":{"favorites":{"songIds":["1"]}}}""",
        )

        val deleted = Library.fromJson(backup.markPlayed("1").deleteSong("1", 99).toJson())

        assertEquals(listOf("2"), deleted.playlists.single().songIds)
        assertEquals(0, deleted.playlists.single().json.getJSONArray("skippedSongIds").length())
        assertTrue(deleted.favorites.isEmpty() && deleted.recents.isEmpty())
        assertEquals(mapOf("1" to 99L), deleted.deletedSongs)

        val restored = deleted.merge(backup)
        assertEquals(setOf("1", "2"), restored.songs.map { it.id }.toSet())
        assertTrue(restored.deletedSongs.isEmpty())
    }

    @Test
    fun pillsAndQuickQueueAreSavedAndForgetDeletedItems() {
        val backup = Library.fromJson(
            """{"songs":[{"id":"1"},{"id":"2"}],"playlists":[{"id":"p","songIds":["1"]}],
               "prefs":{"customTabs":[{"id":"t","name":"Bar","songIds":["1","2"],"playlistIds":["p"]}]}}""",
        )

        val saved = Library.fromJson(
            backup.enqueue(listOf("1", "2", "1")).moveInQueue("2", -1).toJson(),
        )
        assertEquals(listOf("2", "1"), saved.quickQueue)
        assertEquals(backup.customTabs, saved.customTabs)

        val cleaned = saved.deleteSong("1", 9).deletePlaylist("p", 9)
        assertEquals(listOf("2"), cleaned.quickQueue)
        assertEquals(listOf("2"), cleaned.customTabs.single().songIds)
        assertTrue(cleaned.customTabs.single().playlistIds.isEmpty())

        val renamed = saved.saveTab("t", "Acústico", 10)
        assertEquals("Acústico", renamed.merge(backup).customTabs.single().name)
    }

    @Test
    fun rejectsJsonThatIsNotABackup() {
        assertThrows(IllegalArgumentException::class.java) { Library.fromJson("""{"name":"x"}""") }
    }
}
