package com.onrender.cifras_app2.twa

import android.app.Application
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onrender.cifras_app2.twa.data.Library
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val file = AtomicFile(File(application.filesDir, "library.json"))
    private val mutex = Mutex()

    var library by mutableStateOf(Library())
        private set
    var loading by mutableStateOf(true)
        private set
    var message by mutableStateOf<String?>(null)

    init {
        viewModelScope.launch {
            mutex.withLock {
                runCatching { withContext(Dispatchers.IO) { read() } }
                    .onSuccess { library = it }
                    .onFailure { message = "Não foi possível ler a biblioteca salva." }
                loading = false
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            mutex.withLock {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val text = getApplication<Application>().contentResolver.openInputStream(uri)!!
                            .bufferedReader().use { it.readText() }
                        val backup = Library.fromJson(text)
                        // Relê o disco para nunca sobrescrever um arquivo que não foi carregado
                        read().merge(backup).also(::write) to backup
                    }
                }.onSuccess { (merged, backup) ->
                    library = merged
                    message = "${backup.songs.size} músicas e ${backup.playlists.size} setlists importadas."
                }.onFailure {
                    message = "Não foi possível importar este arquivo."
                }
            }
        }
    }

    private fun read(): Library =
        if (file.baseFile.exists()) Library.fromJson(file.readFully().decodeToString()) else Library()

    private fun write(library: Library) {
        val stream = file.startWrite()
        try {
            stream.write(library.toJson().encodeToByteArray())
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }
}
