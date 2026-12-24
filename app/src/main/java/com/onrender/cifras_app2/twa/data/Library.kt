package com.onrender.cifras_app2.twa.data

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
    val key: String = json.text("key")
    val capo: Int = json.optInt("capo")
    val content: String = json.text("content")
    val updatedAt: Long = json.optLong("updatedAt")
}

data class Playlist(val json: JSONObject) {
    val id: String = json.text("id")
    val name: String = json.text("name")
    val songIds: List<String> = json.optJSONArray("songIds")
        ?.let { ids -> List(ids.length()) { ids.optString(it) } }
        .orEmpty()
    val updatedAt: Long = json.optLong("updatedAt")
}

data class Library(val songs: List<Song> = emptyList(), val playlists: List<Playlist> = emptyList()) {

    fun songsOf(playlist: Playlist): List<Song> {
        val byId = songs.associateBy { it.id }
        return playlist.songIds.mapNotNull(byId::get)
    }

    /** Junta um backup à biblioteca; em conflito vence o item alterado por último. */
    fun merge(other: Library) = Library(
        songs = mergeById(songs, other.songs, { it.id }, { it.updatedAt }),
        playlists = mergeById(playlists, other.playlists, { it.id }, { it.updatedAt }),
    )

    fun toJson(): String = JSONObject()
        .put("version", 2)
        .put("songs", JSONArray(songs.map { it.json }))
        .put("playlists", JSONArray(playlists.map { it.json }))
        .toString()

    companion object {
        /** Aceita o "Exportar JSON" e o arquivo de sincronização do Google Drive. */
        fun fromJson(text: String): Library {
            val root = JSONObject(text.removePrefix("\uFEFF"))
            require(root.has("songs") || root.has("playlists")) { "Arquivo não é um backup do CifraMaster" }
            return Library(
                songs = root.objects("songs").map(::Song).filter { it.id.isNotEmpty() },
                playlists = root.objects("playlists").map(::Playlist).filter { it.id.isNotEmpty() },
            )
        }

        private fun JSONObject.objects(name: String): List<JSONObject> {
            val array = optJSONArray(name) ?: return emptyList()
            return (0 until array.length()).mapNotNull(array::optJSONObject)
        }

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

// optString devolveria o texto "null" para valores nulos no JSON
private fun JSONObject.text(name: String): String = if (isNull(name)) "" else optString(name)
