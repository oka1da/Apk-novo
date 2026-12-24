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
    fun rejectsJsonThatIsNotABackup() {
        assertThrows(IllegalArgumentException::class.java) { Library.fromJson("""{"name":"x"}""") }
    }
}
