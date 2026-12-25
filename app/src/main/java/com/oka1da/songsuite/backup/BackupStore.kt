package com.oka1da.songsuite.backup

import android.content.Context

/** Status describes a completed Drive write only after Drive confirms the response. */
data class BackupStatus(
    val enabled: Boolean = false,
    val phase: String = "disabled",
    val lastSuccess: Long = 0,
    val songs: Int = 0,
    val setlists: Int = 0,
    val bytes: Long = 0,
    val uploadedRevision: Long = -1,
    val error: String? = null,
    val remoteTime: Long = 0,
    val remoteSongs: Int = 0,
    val remoteSetlists: Int = 0,
)

internal class BackupStore(context: Context, uid: String) {
    val prefs = context.getSharedPreferences("drive_backup_$uid", Context.MODE_PRIVATE)
    fun status() = BackupStatus(prefs.getBoolean("enabled", false), prefs.getString("phase", "disabled")!!,
        prefs.getLong("lastSuccess", 0), prefs.getInt("songs", 0), prefs.getInt("setlists", 0),
        prefs.getLong("bytes", 0), prefs.getLong("uploadedRevision", -1), prefs.getString("error", null),
        prefs.getLong("remoteTime", 0), prefs.getInt("remoteSongs", 0), prefs.getInt("remoteSetlists", 0))
    fun phase(value: String, error: String? = null) { prefs.edit().putString("phase", value).putString("error", error).commit() }
    fun isUserPaused(): Boolean = prefs.getBoolean("userPaused", false)
    fun enabled(value: Boolean, userInitiated: Boolean = false) {
        prefs.edit()
            .putBoolean("enabled", value)
            .putString("phase", if (value) "pending" else "disabled")
            .apply {
                if (value) remove("userPaused")
                else if (userInitiated) putBoolean("userPaused", true)
            }
            .remove("error")
            .commit()
    }
    fun remote(time: Long, songs: Int, setlists: Int) {
        prefs.edit().putLong("remoteTime", time).putInt("remoteSongs", songs).putInt("remoteSetlists", setlists).commit()
    }
    fun success(file: DriveFile, revision: Long, songs: Int, lists: Int, bytes: Long, time: Long) {
        prefs.edit().putString("fileId", file.id).putString("remoteModified", file.modified)
            .putLong("uploadedRevision", revision).putLong("lastSuccess", time)
            .putInt("songs", songs).putInt("setlists", lists).putLong("bytes", bytes)
            .putString("phase", "ready").remove("error").remove("remoteTime").remove("remoteSongs").remove("remoteSetlists").commit()
    }
}
