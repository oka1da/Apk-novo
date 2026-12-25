package com.oka1da.songsuite.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class SongMetadata(
    val style: String = "",
    val duration: String = "",
    val bpm: Int = 0,
    val coverUrl: String = "",
    val artistImageUrl: String = "",
    val previewUrl: String = "",
) {
    fun hasAny(): Boolean =
        style.isNotBlank() || duration.isNotBlank() || bpm > 0 ||
            coverUrl.isNotBlank() || artistImageUrl.isNotBlank() || previewUrl.isNotBlank()
}

data class StyleTrack(
    val title: String,
    val artist: String,
    val duration: String = "",
    val coverUrl: String = "",
    val artistImageUrl: String = "",
)

/**
 * Serviço oficial de metadados musicais (sem scraping):
 * - iTunes Search API: capa do álbum em alta resolução, estilo principal e duração.
 * - Deezer Public API: foto do artista, BPM, catálogo de estilos e músicas por estilo.
 * - MusicBrainz API: fallback aberto para duração e tags de estilo.
 */
object MetadataService {
    private const val USER_AGENT = "SongSuite/1.0 (https://github.com/oka1da/Apk-novo)"
    private var cachedGenres: List<Pair<Int, String>>? = null

    suspend fun fetchSongMetadata(title: String, artist: String): SongMetadata = withContext(Dispatchers.IO) {
        val cleanTitle = cleanSearchTitle(title)
        val cleanArtist = artist.trim()
        if (cleanTitle.isEmpty() && cleanArtist.isEmpty()) return@withContext SongMetadata()

        val query = listOf(cleanTitle.ifEmpty { title.trim() }, cleanArtist).filter { it.isNotEmpty() }.joinToString(" ")
        val (itunes, deezer) = coroutineScope {
            val itunesTask = async { runCatching { queryItunes(query, cleanTitle, cleanArtist) }.getOrNull() ?: SongMetadata() }
            val deezerTask = async { runCatching { queryDeezer(cleanTitle.ifEmpty { title.trim() }, cleanArtist) }.getOrNull() ?: SongMetadata() }
            itunesTask.await() to deezerTask.await()
        }

        var merged = SongMetadata(
            style = itunes.style.ifBlank { deezer.style },
            duration = itunes.duration.ifBlank { deezer.duration },
            bpm = deezer.bpm.takeIf { it in 30..240 } ?: itunes.bpm,
            coverUrl = itunes.coverUrl.ifBlank { deezer.coverUrl },
            artistImageUrl = deezer.artistImageUrl.ifBlank { itunes.artistImageUrl },
            previewUrl = itunes.previewUrl.ifBlank { deezer.previewUrl },
        )

        if (merged.duration.isBlank() || merged.style.isBlank()) {
            val mb = runCatching { queryMusicBrainz(cleanTitle, cleanArtist) }.getOrNull()
            if (mb != null) {
                merged = merged.copy(
                    style = merged.style.ifBlank { mb.style },
                    duration = merged.duration.ifBlank { mb.duration },
                )
            }
        }
        merged
    }

    suspend fun fetchGenres(): List<Pair<Int, String>> = withContext(Dispatchers.IO) {
        cachedGenres?.let { return@withContext it }
        val body = getJson("https://api.deezer.com/genre") ?: return@withContext emptyList()
        parseDeezerGenres(body).also { if (it.isNotEmpty()) cachedGenres = it }
    }

    suspend fun fetchSongsByStyle(styleName: String, limit: Int = 15): List<StyleTrack> = withContext(Dispatchers.IO) {
        val normalized = normalizeTerm(styleName)
        if (normalized.isEmpty()) return@withContext emptyList()

        val genres = fetchGenres()
        val match = genres.firstOrNull { (_, name) ->
            val g = normalizeTerm(name)
            g == normalized || normalized in g || g in normalized
        }

        if (match != null) {
            val artistsBody = getJson("https://api.deezer.com/genre/${match.first}/artists")
            val artists = artistsBody?.optJSONArray("data")
            if (artists != null && artists.length() > 0) {
                val tracks = mutableListOf<StyleTrack>()
                val maxArtists = minOf(artists.length(), 4)
                for (i in 0 until maxArtists) {
                    val artistId = artists.optJSONObject(i)?.optLong("id") ?: continue
                    val topBody = getJson("https://api.deezer.com/artist/$artistId/top?limit=5") ?: continue
                    tracks += parseDeezerTracks(topBody)
                    if (tracks.size >= limit) break
                }
                if (tracks.isNotEmpty()) return@withContext tracks.take(limit)
            }
        }

        val encoded = URLEncoder.encode(styleName.trim(), "UTF-8")
        val searchBody = getJson("https://api.deezer.com/search?q=$encoded&limit=$limit") ?: return@withContext emptyList()
        parseDeezerTracks(searchBody).take(limit)
    }

    private fun cleanSearchTitle(raw: String): String =
        raw.replace(Regex("\\s*[(\\[].*?[)\\]]"), "")
            .replace(Regex("\\s*-\\s*(ao vivo|acustico|acústico|cifra|versao|versão).*$", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifEmpty { raw.trim() }

    private fun queryItunes(query: String, title: String, artist: String): SongMetadata {
        val encoded = URLEncoder.encode(query, "UTF-8")
        var meta = getJson("https://itunes.apple.com/search?term=$encoded&entity=song&country=BR&limit=3")
            ?.let(::parseItunesSong) ?: SongMetadata()

        if (meta.coverUrl.isBlank() && artist.isNotEmpty()) {
            val albumQuery = URLEncoder.encode("$title $artist", "UTF-8")
            val albumMeta = getJson("https://itunes.apple.com/search?term=$albumQuery&entity=album&country=BR&limit=1")
                ?.let(::parseItunesAlbum)
            val fallbackArt = albumMeta?.coverUrl?.takeIf { it.isNotBlank() }
                ?: getJson("https://itunes.apple.com/search?term=${URLEncoder.encode(artist, "UTF-8")}&entity=album&country=BR&limit=1")
                    ?.let(::parseItunesAlbum)?.coverUrl.orEmpty()
            if (fallbackArt.isNotBlank()) meta = meta.copy(coverUrl = fallbackArt)
        }
        return meta
    }

    private fun queryDeezer(title: String, artist: String): SongMetadata {
        val strict = if (artist.isNotEmpty()) {
            "track:\"${title.replace("\"", "")}\" artist:\"${artist.replace("\"", "")}\""
        } else {
            title
        }
        var body = getJson("https://api.deezer.com/search?q=${URLEncoder.encode(strict, "UTF-8")}&limit=3")
        var first = body?.optJSONArray("data")?.optJSONObject(0)
        if (first == null && artist.isNotEmpty()) {
            val loose = "${title.replace("\"", "")} ${artist.replace("\"", "")}"
            body = getJson("https://api.deezer.com/search?q=${URLEncoder.encode(loose, "UTF-8")}&limit=3")
            first = body?.optJSONArray("data")?.optJSONObject(0)
        }
        var meta = if (first != null) parseDeezerTrackObject(first) else SongMetadata()
        val trackId = first?.optLong("id") ?: 0L
        if (trackId > 0 && meta.bpm <= 0) {
            val detail = getJson("https://api.deezer.com/track/$trackId")
            val bpm = detail?.optDouble("bpm", 0.0)?.toInt() ?: 0
            if (bpm in 30..240) meta = meta.copy(bpm = bpm)
        }
        if (meta.coverUrl.isBlank() && artist.isNotEmpty()) {
            val albumBody = getJson("https://api.deezer.com/search/album?q=${URLEncoder.encode("$title $artist", "UTF-8")}&limit=1")
            val albumCover = albumBody?.optJSONArray("data")?.optJSONObject(0)?.let { album ->
                album.optString("cover_big").ifBlank { album.optString("cover_medium") }.replace("http://", "https://")
            }.orEmpty()
            if (albumCover.isNotBlank()) meta = meta.copy(coverUrl = albumCover)
        }
        if (meta.artistImageUrl.isBlank() && artist.isNotEmpty()) {
            val artistBody = getJson("https://api.deezer.com/search/artist?q=${URLEncoder.encode(artist, "UTF-8")}&limit=1")
            val artistPic = artistBody?.optJSONArray("data")?.optJSONObject(0)?.let { a ->
                a.optString("picture_big").ifBlank { a.optString("picture_medium") }.replace("http://", "https://")
            }.orEmpty()
            if (artistPic.isNotBlank()) meta = meta.copy(artistImageUrl = artistPic)
        }
        return meta
    }

    private fun queryMusicBrainz(title: String, artist: String): SongMetadata {
        val q = buildString {
            append("recording:\"")
            append(title.replace("\"", ""))
            append("\"")
            if (artist.isNotEmpty()) {
                append(" AND artist:\"")
                append(artist.replace("\"", ""))
                append("\"")
            }
        }
        val encoded = URLEncoder.encode(q, "UTF-8")
        val body = getJson("https://musicbrainz.org/ws/2/recording?query=$encoded&fmt=json&limit=3")
            ?: return SongMetadata()
        return parseMusicBrainzRecording(body)
    }

    internal fun parseItunesSong(root: JSONObject): SongMetadata {
        val first = root.optJSONArray("results")?.optJSONObject(0) ?: return SongMetadata()
        val genre = first.optString("primaryGenreName").trim()
        val duration = formatDurationMs(first.optLong("trackTimeMillis"))
        val art = first.optString("artworkUrl100").trim()
            .replace("100x100bb", "600x600bb")
            .replace("http://", "https://")
        val preview = first.optString("previewUrl").trim().replace("http://", "https://")
        return SongMetadata(style = genre, duration = duration, coverUrl = art, previewUrl = preview)
    }

    internal fun parseItunesAlbum(root: JSONObject): SongMetadata {
        val first = root.optJSONArray("results")?.optJSONObject(0) ?: return SongMetadata()
        val genre = first.optString("primaryGenreName").trim()
        val art = first.optString("artworkUrl100").trim()
            .replace("100x100bb", "600x600bb")
            .replace("http://", "https://")
        return SongMetadata(style = genre, coverUrl = art)
    }

    internal fun parseDeezerTrackObject(track: JSONObject): SongMetadata {
        val duration = formatDurationMs(track.optLong("duration") * 1000L)
        val bpm = track.optDouble("bpm", 0.0).toInt().takeIf { it in 30..240 } ?: 0
        val album = track.optJSONObject("album")
        val cover = album?.optString("cover_big").orEmpty()
            .ifBlank { album?.optString("cover_medium").orEmpty() }
            .replace("http://", "https://")
        val artist = track.optJSONObject("artist")
        val artistImg = artist?.optString("picture_big").orEmpty()
            .ifBlank { artist?.optString("picture_medium").orEmpty() }
            .replace("http://", "https://")
        val preview = track.optString("preview").trim().replace("http://", "https://")
        return SongMetadata(duration = duration, bpm = bpm, coverUrl = cover, artistImageUrl = artistImg, previewUrl = preview)
    }

    internal fun parseDeezerTracks(root: JSONObject): List<StyleTrack> {
        val arr = root.optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val artistObj = item.optJSONObject("artist")
                val artist = artistObj?.optString("name")?.trim().orEmpty()
                if (title.isEmpty() || artist.isEmpty()) continue
                val meta = parseDeezerTrackObject(item)
                add(
                    StyleTrack(
                        title = title,
                        artist = artist,
                        duration = meta.duration,
                        coverUrl = meta.coverUrl,
                        artistImageUrl = meta.artistImageUrl,
                    ),
                )
            }
        }
    }

    internal fun parseDeezerGenres(root: JSONObject): List<Pair<Int, String>> {
        val arr = root.optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val id = item.optInt("id")
                val name = item.optString("name").trim()
                if (id > 0 && name.isNotEmpty()) add(id to name)
            }
        }
    }

    internal fun parseMusicBrainzRecording(root: JSONObject): SongMetadata {
        val first = root.optJSONArray("recordings")?.optJSONObject(0) ?: return SongMetadata()
        val duration = formatDurationMs(first.optLong("length"))
        val tags = first.optJSONArray("tags")
        var bestTag = ""
        var bestCount = -1
        if (tags != null) {
            for (i in 0 until tags.length()) {
                val tag = tags.optJSONObject(i) ?: continue
                val count = tag.optInt("count", 0)
                val name = tag.optString("name").trim()
                if (name.isNotEmpty() && count > bestCount) {
                    bestCount = count
                    bestTag = name.replaceFirstChar { it.titlecase(Locale.getDefault()) }
                }
            }
        }
        return SongMetadata(style = bestTag, duration = duration)
    }

    internal fun formatDurationMs(ms: Long): String {
        if (ms <= 0L) return ""
        val totalSeconds = (ms / 1000L).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(Locale.US, minutes, seconds)
    }

    private fun normalizeTerm(value: String): String = value.trim().lowercase(Locale.ROOT)

    private fun getJson(url: String): JSONObject? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 7000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }
}
