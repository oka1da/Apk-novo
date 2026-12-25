package com.oka1da.songsuite

import android.app.Application
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oka1da.songsuite.data.Library
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class LibraryViewModel(application: Application, accountId: String) : AndroidViewModel(application) {
    private val file = AtomicFile(File(File(application.filesDir, "accounts/$accountId").apply { mkdirs() }, "library.json"))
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

    /** Aplica a mudança sobre o que está salvo; [onSaved] só roda se a gravação funcionar. */
    fun update(successMessage: String? = null, onSaved: () -> Unit = {}, change: (Library) -> Library) {
        viewModelScope.launch {
            mutex.withLock {
                // Relê o disco para nunca sobrescrever um arquivo que não foi carregado
                runCatching { withContext(Dispatchers.IO) { change(read()).also(::write) } }
                    .onSuccess {
                        library = it
                        if (successMessage != null) message = successMessage
                        onSaved()
                    }
                    .onFailure { message = "Não foi possível salvar." }
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val backup = runCatching {
                withContext(Dispatchers.IO) {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)!!
                        .bufferedReader().use { it.readText() }
                    Library.fromJson(text)
                }
            }.getOrElse {
                message = "Não foi possível importar este arquivo."
                return@launch
            }
            update("${backup.songs.size} músicas e ${backup.playlists.size} setlists importadas.") { it.merge(backup) }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            mutex.withLock {
                runCatching {
                    withContext(Dispatchers.IO) {
                        // "wt" trunca o arquivo caso o usuário sobrescreva um backup maior
                        getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!
                            .use { it.write(read().toJson().encodeToByteArray()) }
                    }
                }
                    .onSuccess { message = "Backup exportado." }
                    .onFailure { message = "Não foi possível exportar o backup." }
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
