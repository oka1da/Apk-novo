package com.oka1da.songsuite.backup

import com.oka1da.songsuite.data.Library
import org.json.JSONObject

/** No credentials, access tokens, keystores or device-wide preferences enter the archive. */
internal object BackupArchive {
    const val MAX_BYTES = 20 * 1024 * 1024
    fun encode(uid: String, library: Library, now: Long): String = JSONObject()
        .put("format", "songsuite-backup").put("schema", 1).put("ownerUid", uid).put("createdAt", now)
        .put("library", JSONObject(library.toJson())).toString().also {
            require(it.toByteArray().size <= MAX_BYTES) { "Backup maior que o limite de 20 MB." }
        }

    fun decode(uid: String, text: String): Pair<Library, Long> {
        require(text.toByteArray().size <= MAX_BYTES) { "Backup maior que o limite de 20 MB." }
        val json = JSONObject(text)
        require(json.optString("format") == "songsuite-backup" && json.optInt("schema") == 1) { "Formato de backup incompatível." }
        require(json.getString("ownerUid") == uid) { "O backup pertence a outra conta do aplicativo." }
        return Library.fromJson(json.getJSONObject("library").toString()) to json.getLong("createdAt")
    }
}
