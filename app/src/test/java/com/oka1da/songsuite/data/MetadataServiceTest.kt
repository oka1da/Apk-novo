package com.oka1da.songsuite.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class MetadataServiceTest {
    @Test
    fun parsesItunesSongMetadata() {
        val json = JSONObject(
            """
            {
              "results": [
                {
                  "primaryGenreName": "Rock",
                  "trackTimeMillis": 222000,
                  "artworkUrl100": "http://is1-ssl.mzstatic.com/image/thumb/Music/100x100bb.jpg"
                }
              ]
            }
            """.trimIndent(),
        )
        val meta = MetadataService.parseItunesSong(json)
        assertEquals("Rock", meta.style)
        assertEquals("3:42", meta.duration)
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/Music/600x600bb.jpg", meta.coverUrl)
    }

    @Test
    fun parsesDeezerTrackMetadata() {
        val json = JSONObject(
            """
            {
              "duration": 195,
              "bpm": 124.5,
              "album": { "cover_big": "http://cdn.deezer.com/album_big.jpg" },
              "artist": { "picture_big": "http://cdn.deezer.com/artist_big.jpg" }
            }
            """.trimIndent(),
        )
        val meta = MetadataService.parseDeezerTrackObject(json)
        assertEquals("3:15", meta.duration)
        assertEquals(124, meta.bpm)
        assertEquals("https://cdn.deezer.com/album_big.jpg", meta.coverUrl)
        assertEquals("https://cdn.deezer.com/artist_big.jpg", meta.artistImageUrl)
    }

    @Test
    fun parsesMusicBrainzRecordingFallback() {
        val json = JSONObject(
            """
            {
              "recordings": [
                {
                  "length": 245000,
                  "tags": [
                    { "name": "mpb", "count": 5 },
                    { "name": "bossa nova", "count": 2 }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )
        val meta = MetadataService.parseMusicBrainzRecording(json)
        assertEquals("4:05", meta.duration)
        assertEquals("Mpb", meta.style)
    }
}
