package com.oka1da.songsuite.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * [json] guarda o objeto original do backup, para que campos ainda não usados
 * pelo app nativo (scrollTiming, originalContent etc.) não se percam.
 */
data class Song(val json: JSONObject) {
    val id: String = json.text("id")
    val title: String = json.text("title")
    val artist: String = json.text("artist")
    val style: String = json.text("style")
    val key: String = json.text("key")
    val tuning: String = json.text("tuning")
    val capo: Int = json.optInt("capo")
    val bpm: Int = json.optInt("bpm")
    val duration: String = json.text("duration")
    val coverUrl: String = json.text("coverUrl")
    val artistImageUrl: String = json.text("artistImageUrl")
    val previewUrl: String = json.text("previewUrl")
    val metadataFetchedAt: Long = json.optLong("metadataFetchedAt")
    val notes: String = json.text("notes")
    val content: String = json.text("content")
    val updatedAt: Long = json.optLong("updatedAt")

    fun needsMetadata(): Boolean =
        title.isNotBlank() && (
            (coverUrl.isBlank() && artistImageUrl.isBlank()) ||
                previewUrl.isBlank() ||
                (metadataFetchedAt == 0L && (duration.isBlank() || style.isBlank() || style == "Outros"))
            )
}

/** Campos editáveis de uma cifra, como texto digitado no formulário. */
data class SongDraft(
    val title: String = "",
    val artist: String = "",
    val style: String = "",
    val key: String = "C",
    val tuning: String = "",
    val bpm: String = "",
    val notes: String = "",
    val duration: String = "",
    val refUrl: String = "",
    val content: String = "",
) {
    companion object {
        fun of(song: Song) = SongDraft(
            title = song.title,
            artist = song.artist,
            style = song.style,
            key = song.key.ifEmpty { "C" },
            tuning = song.tuning,
            bpm = if (song.bpm > 0) song.bpm.toString() else "",
            notes = song.notes,
            duration = song.json.text("duration"),
            refUrl = song.json.text("refUrl"),
            content = song.content,
        )
    }
}

data class Playlist(val json: JSONObject) {
    val id: String = json.text("id")
    val name: String = json.text("name")
    val songIds: List<String> = json.optJSONArray("songIds").strings()
    val updatedAt: Long = json.optLong("updatedAt")
}

/** Pílula criada pelo usuário na tela inicial, com músicas e setlists escolhidos. */
data class CustomTab(
    val id: String,
    val name: String,
    val songIds: List<String> = emptyList(),
    val playlistIds: List<String> = emptyList(),
    val createdAt: Long = 0,
)

data class Library(
    val revision: Long = 0,
    val settings: UserSettings = UserSettings(),
    val songs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val favorites: List<String> = emptyList(),
    val recents: List<String> = emptyList(),
    // Registro de exclusões, no formato usado pela sincronização do app antigo
    val deletedSongs: Map<String, Long> = emptyMap(),
    val deletedPlaylists: Map<String, Long> = emptyMap(),
    val customTabs: List<CustomTab> = emptyList(),
    val quickQueue: List<String> = emptyList(),
) {

    /** Cria a pílula ou renomeia a que já usa o [id]. */
    fun saveTab(id: String, name: String, now: Long): Library {
        val tab = customTabs.firstOrNull { it.id == id } ?: CustomTab(id, "", createdAt = now)
        return copy(customTabs = customTabs.upsert(tab.copy(name = name.trim().take(MAX_TAB_NAME))) { it.id })
    }

    fun setTabContent(id: String, songIds: List<String>, playlistIds: List<String>): Library = copy(
        customTabs = customTabs.map { if (it.id == id) it.copy(songIds = songIds, playlistIds = playlistIds) else it },
    )

    fun deleteTab(id: String): Library = copy(customTabs = customTabs.filterNot { it.id == id })

    fun enqueue(ids: List<String>): Library = copy(quickQueue = (quickQueue + ids).distinct())

    fun dequeue(id: String): Library = copy(quickQueue = quickQueue - id)

    fun moveInQueue(id: String, offset: Int): Library {
        val from = quickQueue.indexOf(id)
        val to = from + offset
        if (from < 0 || to !in quickQueue.indices) return this
        return copy(quickQueue = quickQueue.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun song(id: String?): Song? = songs.firstOrNull { it.id == id }

    fun songsByIds(ids: List<String>): List<Song> {
        val byId = songs.associateBy { it.id }
        return ids.mapNotNull(byId::get)
    }

    fun songsOf(playlist: Playlist): List<Song> = songsByIds(playlist.songIds)

    /** Cria a cifra com o [id] informado ou atualiza a que já o usa. */
    fun saveSong(id: String, draft: SongDraft, now: Long): Library {
        val existing = song(id)
        val json = existing?.json.copy()
            .put("id", id)
            .put("title", draft.title.trim())
            .put("artist", draft.artist.trim())
            .put("style", draft.style.trim().ifEmpty { "Outros" })
            .put("key", draft.key)
            .put("tuning", draft.tuning)
            .put("notes", draft.notes.trim())
            .put("content", draft.content)
            .put("updatedAt", now)
        val bpm = draft.bpm.trim().toIntOrNull()?.takeIf { it in 30..240 }
        val refUrl = draft.refUrl.trim().takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
        json.putOrRemove("bpm", bpm)
        json.putOrRemove("duration", draft.duration.trim().ifEmpty { null })
        json.putOrRemove("refUrl", refUrl)
        if (existing == null) {
            json.put("originalKey", draft.key)
                .put("originalContent", draft.content)
                .put("capo", 0)
                .put("originalCapo", 0)
        }
        return copy(songs = songs.upsert(Song(json)) { it.id }, deletedSongs = deletedSongs - id)
    }

    /** Preenche apenas metadados ausentes obtidos de APIs oficiais sem sobrescrever edições manuais. */
    fun enrichSong(id: String, metadata: SongMetadata, now: Long): Library {
        val existing = song(id) ?: return this
        if (!metadata.hasAny()) return this
        val json = existing.json.copy()
        if (metadata.coverUrl.isNotBlank() || metadata.artistImageUrl.isNotBlank()) {
            json.put("metadataFetchedAt", now)
        }
        if ((existing.style.isBlank() || existing.style == "Outros") && metadata.style.isNotBlank()) {
            json.put("style", metadata.style)
        }
        if (existing.duration.isBlank() && metadata.duration.isNotBlank()) {
            json.put("duration", metadata.duration)
        }
        if (existing.bpm <= 0 && metadata.bpm in 30..240) {
            json.put("bpm", metadata.bpm)
        }
        if (existing.coverUrl.isBlank() && metadata.coverUrl.isNotBlank()) {
            json.put("coverUrl", metadata.coverUrl)
        }
        if (existing.artistImageUrl.isBlank() && metadata.artistImageUrl.isNotBlank()) {
            json.put("artistImageUrl", metadata.artistImageUrl)
        }
        if (existing.previewUrl.isBlank() && metadata.previewUrl.isNotBlank()) {
            json.put("previewUrl", metadata.previewUrl)
        }
        return copy(songs = songs.upsert(Song(json)) { it.id })
    }

    fun deleteSong(id: String, now: Long): Library = copy(
        songs = songs.filterNot { it.id == id },
        playlists = playlists.map {
            if (id in it.songIds) it.with(it.name, it.songIds - setOf(id), now) else it
        },
        favorites = favorites - id,
        recents = recents - id,
        deletedSongs = deletedSongs + (id to now),
        customTabs = customTabs.map { it.copy(songIds = it.songIds - id) },
        quickQueue = quickQueue - id,
    )

    fun savePlaylist(id: String, name: String, songIds: List<String>, now: Long): Library {
        val base = playlists.firstOrNull { it.id == id } ?: Playlist(JSONObject().put("id", id))
        return copy(
            playlists = playlists.upsert(base.with(name.trim(), songIds, now)) { it.id },
            deletedPlaylists = deletedPlaylists - id,
        )
    }

    fun deletePlaylist(id: String, now: Long): Library = copy(
        playlists = playlists.filterNot { it.id == id },
        deletedPlaylists = deletedPlaylists + (id to now),
        customTabs = customTabs.map { it.copy(playlistIds = it.playlistIds - id) },
    )

    fun toggleFavorite(id: String): Library =
        copy(favorites = if (id in favorites) favorites - id else listOf(id) + favorites)

    fun markPlayed(id: String): Library = copy(recents = (listOf(id) + (recents - id)).take(MAX_RECENTS))

    /** Junta um backup à biblioteca; em conflito vence o item alterado por último. */
    fun merge(other: Library): Library {
        val mergedSongs = mergeById(songs, other.songs, { it.id }, { it.updatedAt })
        val mergedPlaylists = mergeById(playlists, other.playlists, { it.id }, { it.updatedAt })
        // Importar um backup traz de volta o que havia sido excluído
        return Library(
            songs = mergedSongs,
            playlists = mergedPlaylists,
            favorites = (favorites + other.favorites).distinct(),
            recents = (recents + other.recents).distinct().take(MAX_RECENTS),
            deletedSongs = (deletedSongs + other.deletedSongs) - mergedSongs.map { it.id }.toSet(),
            deletedPlaylists = (deletedPlaylists + other.deletedPlaylists) - mergedPlaylists.map { it.id }.toSet(),
            // Uma pílula já existente fica como está no aparelho
            customTabs = (customTabs + other.customTabs).distinctBy { it.id },
            quickQueue = quickQueue.ifEmpty { other.quickQueue },
            revision = revision,
            settings = settings,
        )
    }

    fun toJson(): String = JSONObject()
        .put("version", 3)
        .put("revision", revision)
        .put("settings", settings.toJson())
        .put("songs", JSONArray(songs.map { it.json }))
        .put("playlists", JSONArray(playlists.map { it.json }))
        .put("favorites", JSONObject().put("songIds", JSONArray(favorites)))
        .put("recents", JSONArray(recents))
        .put("deleted", JSONObject().put("songs", JSONObject(deletedSongs)).put("playlists", JSONObject(deletedPlaylists)))
        .put(
            "customTabs",
            JSONArray(
                customTabs.map {
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("songIds", JSONArray(it.songIds))
                        .put("playlistIds", JSONArray(it.playlistIds))
                        .put("createdAt", it.createdAt)
                },
            ),
        )
        .put("quickQueue", JSONArray(quickQueue))
        .toString()

    companion object {
        private const val MAX_RECENTS = 10
        const val MAX_TABS = 20
        const val MAX_TAB_NAME = 32

        /** Aceita o "Exportar JSON" e o arquivo de sincronização do Google Drive. */
        fun fromJson(text: String): Library {
            val root = JSONObject(text.removePrefix("\uFEFF"))
            require(root.has("songs") || root.has("playlists")) { "Arquivo não é um backup do CifraMaster" }
            // O arquivo do Drive guarda as favoritas dentro de "prefs"
            val favorites = root.optJSONObject("favorites") ?: root.optJSONObject("prefs")?.optJSONObject("favorites")
            val deleted = root.optJSONObject("deleted")
            return Library(
                revision = root.optLong("revision"),
                settings = UserSettings.fromJson(root.optJSONObject("settings")),
                songs = root.objects("songs").map(::Song).filter { it.id.isNotEmpty() },
                playlists = root.objects("playlists").map(::Playlist).filter { it.id.isNotEmpty() },
                favorites = favorites?.optJSONArray("songIds").strings(),
                recents = root.optJSONArray("recents").strings(),
                deletedSongs = deleted?.optJSONObject("songs").timestamps(),
                deletedPlaylists = deleted?.optJSONObject("playlists").timestamps(),
                // Como as favoritas, as pílulas do arquivo do Drive ficam em "prefs"
                customTabs = (if (root.has("customTabs")) root else root.optJSONObject("prefs"))
                    ?.objects("customTabs").orEmpty()
                    .map {
                        CustomTab(
                            id = it.text("id"),
                            name = it.text("name"),
                            songIds = it.optJSONArray("songIds").strings(),
                            playlistIds = it.optJSONArray("playlistIds").strings(),
                            createdAt = it.optLong("createdAt"),
                        )
                    }
                    .filter { it.id.isNotEmpty() && it.name.isNotBlank() },
                quickQueue = root.optJSONArray("quickQueue").strings(),
            )
        }

        private fun JSONObject.objects(name: String): List<JSONObject> {
            val array = optJSONArray(name) ?: return emptyList()
            return (0 until array.length()).mapNotNull(array::optJSONObject)
        }

        private fun JSONObject?.timestamps(): Map<String, Long> =
            this?.keys()?.asSequence()?.associateWith { optLong(it) }.orEmpty()

        private fun <T> mergeById(current: List<T>, incoming: List<T>, id: (T) -> String, updatedAt: (T) -> Long): List<T> {
            val result = LinkedHashMap<String, T>()
            current.forEach { result[id(it)] = it }
            incoming.forEach { item ->
                val existing = result[id(item)]
                if (existing == null || updatedAt(item) >= updatedAt(existing)) result[id(item)] = item
            }
            return result.values.toList()
        }
    }
}

private fun <T> List<T>.upsert(item: T, id: (T) -> String): List<T> =
    if (any { id(it) == id(item) }) map { if (id(it) == id(item)) item else it } else this + item

private fun Playlist.with(name: String, songIds: List<String>, now: Long): Playlist {
    val copy = json.copy().put("name", name).put("songIds", JSONArray(songIds)).put("updatedAt", now)
    copy.optJSONArray("skippedSongIds")?.let { skipped ->
        copy.put("skippedSongIds", JSONArray(skipped.strings().filter { it in songIds }))
    }
    // Capas em cache no app antigo deixam de valer quando as músicas mudam
    copy.remove("coverArtsSig")
    return Playlist(copy)
}

private fun JSONObject?.copy(): JSONObject = if (this == null) JSONObject() else JSONObject(toString())

private fun JSONObject.putOrRemove(name: String, value: Any?) {
    if (value == null) remove(name) else put(name, value)
}

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else List(length()) { optString(it) }

// optString devolveria o texto "null" para valores nulos no JSON
private fun JSONObject.text(name: String): String = if (isNull(name)) "" else optString(name)
