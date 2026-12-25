package com.oka1da.songsuite.backup

import android.content.Context
import android.util.AtomicFile
import com.oka1da.songsuite.data.Library
import kotlinx.coroutines.sync.Mutex
import java.io.File
import java.util.concurrent.ConcurrentHashMap

internal class AccountStorage(context: Context, uid: String) {
    private val file = AtomicFile(File(File(context.filesDir, "accounts/$uid").apply { mkdirs() }, "library.json"))
    val mutex: Mutex = locks.getOrPut(uid) { Mutex() }
    val backupMutex: Mutex = backupLocks.getOrPut(uid) { Mutex() }
    fun read(): Library = if (file.baseFile.exists()) Library.fromJson(file.readFully().decodeToString()) else Library()
    fun write(library: Library) {
        val output = file.startWrite()
        try { output.write(library.toJson().toByteArray()); file.finishWrite(output) }
        catch (e: Exception) { file.failWrite(output); throw e }
    }
    companion object {
        private val locks = ConcurrentHashMap<String, Mutex>()
        private val backupLocks = ConcurrentHashMap<String, Mutex>()
    }
}
