package com.oka1da.songsuite

import android.app.Application
import android.net.Uri
import android.accounts.Account
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.app.PendingIntent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.oka1da.songsuite.backup.*
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oka1da.songsuite.data.Library
import com.oka1da.songsuite.data.MetadataService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LibraryViewModel(application: Application, private val accountId: String, private val accountEmail: String) : AndroidViewModel(application) {
    private val storage = AccountStorage(application, accountId)
    private val mutex = storage.mutex
    private val backupStore = BackupStore(application, accountId)
    var backup by mutableStateOf(backupStore.status())
        private set
    var authorizingDrive by mutableStateOf(false)
        private set
    private var metadataJob: Job? = null
    private val checkedMetadataIds = mutableSetOf<String>()
    private val backupListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        viewModelScope.launch {
            backup = backupStore.status()
            if (key == "restoreSignal") {
                mutex.withLock {
                    library = withContext(Dispatchers.IO) { storage.read() }
                }
                enrichPendingMetadata()
            }
        }
    }

    var library by mutableStateOf(Library())
        private set
    var loading by mutableStateOf(true)
        private set
    var message by mutableStateOf<String?>(null)

    init {
        backupStore.prefs.registerOnSharedPreferenceChangeListener(backupListener)
        viewModelScope.launch {
            mutex.withLock {
                runCatching { withContext(Dispatchers.IO) { read() } }
                    .onSuccess {
                        library = it
                        enrichPendingMetadata()
                    }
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
                runCatching { withContext(Dispatchers.IO) { read().let { before -> change(before).copy(revision = before.revision + 1) }.also(::write) } }
                    .onSuccess {
                        library = it
                        if (backupStore.status().enabled) {
                            if (backupStore.status().phase !in listOf("conflict", "permission")) backupStore.phase("pending")
                            DriveBackups.enqueue(getApplication(), accountId, accountEmail)
                        }
                        if (successMessage != null) message = successMessage
                        onSaved()
                        enrichPendingMetadata()
                    }
                    .onFailure { message = "Não foi possível salvar." }
            }
        }
    }

    private fun enrichPendingMetadata() {
        if (metadataJob?.isActive == true) return
        val priorityIds = (library.recents + library.playlists.flatMap { it.songIds }).toSet()
        val pending = library.songs
            .filter { it.needsMetadata() && it.id !in checkedMetadataIds }
            .sortedByDescending { it.id in priorityIds }
        if (pending.isEmpty()) return
        metadataJob = viewModelScope.launch {
            for (song in pending) {
                checkedMetadataIds += song.id
                val meta = runCatching { MetadataService.fetchSongMetadata(song.title, song.artist) }.getOrNull()
                if (meta != null && meta.hasAny()) {
                    val now = System.currentTimeMillis()
                    mutex.withLock {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                read().enrichSong(song.id, meta, now).also(::write)
                            }
                        }.onSuccess { updated ->
                            library = updated
                        }
                    }
                }
                delay(150)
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

    fun authorizeDrive(activity: Activity, resolve: (PendingIntent) -> Unit) {
        if (authorizingDrive) return
        authorizingDrive = true
        viewModelScope.launch {
            try {
                val result = Identity.getAuthorizationClient(activity).authorize(
                    AuthorizationRequest.builder().setAccount(Account(accountEmail, "com.google"))
                        .setRequestedScopes(listOf(Scope(DRIVE_SCOPE))).build(),
                ).await()
                if (result.hasResolution()) {
                    result.pendingIntent?.let(resolve) ?: error("Autorização indisponível.")
                } else if (!result.accessToken.isNullOrBlank()) {
                    enableDrive()
                } else error("Autorização não recebida.")
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Não foi possível autorizar o Drive. Tente novamente." }
            finally { authorizingDrive = false }
        }
    }

    fun driveAuthorizationResult(intent: Intent?) {
        try {
            require(intent != null)
            val result = Identity.getAuthorizationClient(getApplication<Application>()).getAuthorizationResultFromIntent(intent)
            require(!result.accessToken.isNullOrBlank())
            enableDrive()
        } catch (_: Exception) { message = "O acesso ao Drive não foi autorizado. Seus dados continuam salvos no aparelho." }
    }

    private fun enableDrive() {
        backupStore.enabled(true)
        DriveBackups.start(getApplication(), accountId, accountEmail)
    }
    fun ensureAutoSync(activity: Activity, resolve: (PendingIntent) -> Unit) {
        if (backupStore.status().enabled) {
            resumeBackup()
        } else if (!backupStore.isUserPaused()) {
            authorizeDrive(activity, resolve)
        }
    }
    fun pauseBackup() { backupStore.enabled(false, userInitiated = true); DriveBackups.stop(getApplication(), accountId) }
    fun backupNow(replace: Boolean = false) {
        if (!backupStore.status().enabled) return
        backupStore.phase("pending")
        DriveBackups.enqueue(getApplication(), accountId, accountEmail, if (replace) "replace" else "manual")
    }
    fun restoreBackup() {
        if (!backupStore.status().enabled) return
        DriveBackups.enqueue(getApplication(), accountId, accountEmail, "restore", expectedRevision = library.revision)
    }
    fun resumeBackup() { if (backupStore.status().enabled) DriveBackups.start(getApplication(), accountId, accountEmail) }
    fun prepareSignOut() { DriveBackups.stop(getApplication(), accountId) }
    private fun read(): Library = storage.read()
    private fun write(library: Library) = storage.write(library)
    override fun onCleared() {
        backupStore.prefs.unregisterOnSharedPreferenceChangeListener(backupListener)
        super.onCleared()
    }
}
