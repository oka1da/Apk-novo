package com.oka1da.songsuite.backup

import android.accounts.Account
import android.content.Context
import androidx.work.*
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

class DriveBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uid = inputData.getString("uid") ?: return@withContext Result.failure()
        val email = inputData.getString("email") ?: return@withContext Result.failure()
        val action = inputData.getString("action") ?: "upload"
        val store = BackupStore(applicationContext, uid)
        val storage = AccountStorage(applicationContext, uid)
        fun active(): Boolean = store.status().enabled && FirebaseAuth.getInstance().currentUser?.let { it.uid == uid && it.email == email } == true
        storage.backupMutex.withLock {
            if (!active()) return@withContext Result.success()
            if (store.status().phase == "conflict" && action == "upload") return@withContext Result.success()
            try {
                val snapshot = storage.mutex.withLock { storage.read() }
                if (action == "restore") check(snapshot.revision == inputData.getLong("expectedRevision", -1)) {
                    "A biblioteca mudou após a confirmação. Confirme a restauração novamente."
                }
                store.phase(if (action == "restore") "restoring" else "uploading")
                val authorization = Identity.getAuthorizationClient(applicationContext).authorize(
                    AuthorizationRequest.builder().setAccount(Account(email, "com.google"))
                        .setRequestedScopes(listOf(Scope(DRIVE_SCOPE))).build(),
                ).await()
                if (authorization.hasResolution() || authorization.accessToken.isNullOrBlank()) {
                    store.phase("permission", "Autorize o Drive novamente para continuar o backup.")
                    return@withContext Result.success()
                }
                val drive = DriveClient(authorization.accessToken!!)
                val remote = drive.latest()
                if (!active()) return@withContext Result.success()
                if (action == "restore") {
                    require(remote != null) { "Nenhum backup encontrado nesta conta Google." }
                    val (restored, backupTime) = BackupArchive.decode(uid, drive.download(remote))
                    storage.mutex.withLock {
                        check(active()) { "A conta foi desconectada." }
                        check(storage.read().revision == snapshot.revision) { "A biblioteca mudou durante a restauração. Tente novamente." }
                        val result = restored.copy(revision = snapshot.revision + 1)
                        storage.write(result)
                        store.success(remote, result.revision, result.songs.size, result.playlists.size, result.toJson().toByteArray().size.toLong(), backupTime)
                        store.prefs.edit().putLong("restoreSignal", System.currentTimeMillis()).commit()
                    }
                    return@withContext Result.success()
                }
                var currentSnapshot = snapshot
                val knownModified = store.prefs.getString("remoteModified", null)
                if (remote != null && remote.modified != knownModified && action != "replace") {
                    val details = runCatching { BackupArchive.decode(uid, drive.download(remote)) }.getOrNull()
                    if (details != null) {
                        val (restored, backupTime) = details
                        val hasLocalChanges = currentSnapshot.revision > store.status().uploadedRevision && currentSnapshot.revision > 0
                        if (!hasLocalChanges) {
                            storage.mutex.withLock {
                                check(active()) { "A conta foi desconectada." }
                                if (storage.read().revision != currentSnapshot.revision) {
                                    store.phase("pending")
                                    DriveBackups.enqueue(applicationContext, uid, email)
                                    return@withContext Result.success()
                                }
                                val result = restored.copy(revision = currentSnapshot.revision + 1)
                                storage.write(result)
                                store.success(remote, result.revision, result.songs.size, result.playlists.size, result.toJson().toByteArray().size.toLong(), backupTime)
                                store.prefs.edit().putLong("restoreSignal", System.currentTimeMillis()).commit()
                            }
                            return@withContext Result.success()
                        }
                        // Both local and remote changed: merge automatically and upload the combined result.
                        storage.mutex.withLock {
                            check(active()) { "A conta foi desconectada." }
                            val latestLocal = storage.read()
                            currentSnapshot = latestLocal.merge(restored).copy(revision = latestLocal.revision + 1)
                            storage.write(currentSnapshot)
                            store.prefs.edit().putLong("restoreSignal", System.currentTimeMillis()).commit()
                        }
                    }
                }
                if (action == "upload" && remote != null && store.status().uploadedRevision == currentSnapshot.revision) {
                    store.phase("ready"); return@withContext Result.success()
                }
                val now = System.currentTimeMillis()
                val text = BackupArchive.encode(uid, currentSnapshot, now)
                if (!active()) return@withContext Result.success()
                val saved = drive.upload(remote, text)
                store.success(saved, currentSnapshot.revision, currentSnapshot.songs.size, currentSnapshot.playlists.size, text.toByteArray().size.toLong(), System.currentTimeMillis())
                if (storage.mutex.withLock { storage.read().revision } != currentSnapshot.revision) {
                    store.phase("pending")
                    DriveBackups.enqueue(applicationContext, uid, email)
                }
                Result.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: DriveFailure) {
                if (active()) store.phase(if (e.status == 401) "permission" else "error", e.message)
                if (e.retryable && active()) Result.retry() else Result.failure()
            } catch (e: java.io.IOException) {
                if (active()) store.phase("pending", "Sem conexão com o Drive. O backup será tentado novamente.")
                Result.retry()
            } catch (e: Exception) {
                if (active()) store.phase("error", if (e is IllegalArgumentException || e is IllegalStateException) e.message else "Não foi possível acessar o Drive. Autorize novamente e tente outra vez.")
                Result.failure()
            }
        }
    }
}

internal object DriveBackups {
    fun start(context: Context, uid: String, email: String) {
        val periodic = PeriodicWorkRequestBuilder<DriveBackupTriggerWorker>(15, TimeUnit.MINUTES)
            .setInputData(workDataOf("uid" to uid, "email" to email)).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("drive-backup-periodic-$uid", ExistingPeriodicWorkPolicy.KEEP, periodic)
        enqueue(context, uid, email)
    }
    fun enqueue(context: Context, uid: String, email: String, action: String = "upload", expectedRevision: Long = -1) {
        val work = OneTimeWorkRequestBuilder<DriveBackupWorker>()
            .setInputData(workDataOf("uid" to uid, "email" to email, "action" to action, "expectedRevision" to expectedRevision))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // A serialized chain avoids an older upload completing after a more recent one.
        WorkManager.getInstance(context).enqueueUniqueWork("drive-backup-$uid", ExistingWorkPolicy.APPEND_OR_REPLACE, work)
    }
    fun stop(context: Context, uid: String) {
        WorkManager.getInstance(context).cancelUniqueWork("drive-backup-$uid")
        WorkManager.getInstance(context).cancelUniqueWork("drive-backup-periodic-$uid")
    }
}

/** Periodic recovery only enqueues the serialized uploader; it never uploads in parallel. */
class DriveBackupTriggerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        val email = inputData.getString("email") ?: return Result.failure()
        val state = BackupStore(applicationContext, uid).status()
        if (state.enabled && state.phase !in listOf("permission", "conflict") && FirebaseAuth.getInstance().currentUser?.uid == uid) {
            DriveBackups.enqueue(applicationContext, uid, email)
        }
        return Result.success()
    }
}
