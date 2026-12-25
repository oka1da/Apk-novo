package com.oka1da.songsuite.data

import org.json.JSONArray
import org.json.JSONObject

/** All durable presentation preferences live beside the library and are backed up with it. */
data class UserSettings(
    val theme: String = "dark",
    val pillOrder: List<String> = DEFAULT_PILLS,
    val readerFontSize: Int = 16,
    val readerSpeed: Int = 3,
    val recentSearches: List<String> = emptyList(),
    val showRecent: Boolean = true,
    val recentDefaultCount: Int = 4,
    val pillSorts: Map<String, String> = emptyMap(),
) {
    fun normalized() = copy(
        theme = theme.takeIf { it in listOf("dark", "light", "system", "graphite") } ?: "dark",
        pillOrder = (pillOrder.filter { it in DEFAULT_PILLS } + DEFAULT_PILLS).distinct(),
        readerFontSize = readerFontSize.coerceIn(10, 30),
        readerSpeed = readerSpeed.coerceIn(1, 10),
        recentSearches = recentSearches.filter { it.isNotBlank() }.distinct().take(8),
        recentDefaultCount = recentDefaultCount.takeIf { it in listOf(2, 4, 6) } ?: 4,
        pillSorts = pillSorts.filter { (key, value) -> key.isNotBlank() && key.length <= 80 && value in PILL_SORT_MODES }.toList().take(32).toMap(),
    )

    fun toJson(): JSONObject = JSONObject().put("theme", theme).put("pillOrder", JSONArray(pillOrder))
        .put("readerFontSize", readerFontSize).put("readerSpeed", readerSpeed)
        .put("recentSearches", JSONArray(recentSearches))
        .put("showRecent", showRecent).put("recentDefaultCount", recentDefaultCount)
        .put("pillSorts", JSONObject(pillSorts))

    companion object {
        val DEFAULT_PILLS = listOf("Todas", "Setlists", "Favoritas", "Estilo", "Afinação", "Tom", "Artista")
        private val PILL_SORT_MODES = setOf("az", "za", "recent", "freq", "artist", "key", "capo", "count")
        fun fromJson(json: JSONObject?): UserSettings {
            if (json == null) return UserSettings()
            fun strings(key: String): List<String> = json.optJSONArray(key)?.let { a ->
                List(a.length()) { a.optString(it) }
            }.orEmpty()
            return UserSettings(json.optString("theme", "dark"), strings("pillOrder"),
                json.optInt("readerFontSize", 16), json.optInt("readerSpeed", 3), strings("recentSearches"),
                json.optBoolean("showRecent", true), json.optInt("recentDefaultCount", 4),
                json.optJSONObject("pillSorts")?.let { sorts -> sorts.keys().asSequence().associateWith { sorts.optString(it) } }.orEmpty()).normalized()
        }
    }
}
