package com.oka1da.songsuite.auth

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val auth: FirebaseAuth? = runCatching {
        FirebaseApp.initializeApp(application)?.let { FirebaseAuth.getInstance(it) }
    }.getOrNull()
    private val credentials = CredentialManager.create(application)
    private val clientId = application.resources.getIdentifier("default_web_client_id", "string", application.packageName)
        .takeIf { it != 0 }?.let(application::getString).orEmpty()

    val configured: Boolean = auth != null && clientId.isNotBlank()
    var user by mutableStateOf<FirebaseUser?>(auth?.currentUser)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }

    init { auth?.addAuthStateListener(listener) }

    fun signIn(activity: Activity) {
        if (busy) return
        if (!configured) {
            error = "O login ainda não está disponível nesta versão. Tente novamente após atualizar o aplicativo."
            return
        }
        busy = true
        error = null
        viewModelScope.launch {
            try {
                // Firebase verifies the Google token on its servers before creating a session.
                val nonce = MessageDigest.getInstance("SHA-256")
                    .digest(UUID.randomUUID().toString().toByteArray())
                    .joinToString("") { "%02x".format(it) }
                val option = GetSignInWithGoogleOption.Builder(clientId).setNonce(nonce).build()
                val result = credentials.getCredential(activity, GetCredentialRequest(listOf(option)))
                val credential = result.credential
                if (credential !is CustomCredential ||
                    credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    error = "Não foi possível confirmar sua conta Google. Tente novamente."
                    return@launch
                }
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                auth!!.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            } catch (_: GetCredentialCancellationException) {
                // Dismissing the native account picker is not an authentication error.
            } catch (e: NoCredentialException) {
                Log.w("AuthViewModel", "Google Sign-In: no credential available", e)
                error = "Nenhuma conta disponível. Adicione uma conta Google ao aparelho e tente novamente."
            } catch (e: FirebaseNetworkException) {
                Log.w("AuthViewModel", "Google Sign-In: network error", e)
                error = "Não foi possível conectar. Verifique sua internet e tente novamente."
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                Log.e("AuthViewModel", "Google Sign-In: invalid credentials", e)
                error = "Não foi possível validar sua conta. Tente entrar novamente."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Google Sign-In failed", e)
                error = "Não foi possível entrar com o Google agora. Tente novamente."
            } finally {
                busy = false
            }
        }
    }

    fun signOut() {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                auth?.signOut()
                user = null
                credentials.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Firebase session is already closed. Clearing provider hints is best-effort.
                error = "Você saiu. Na próxima entrada, escolha a conta desejada."
            } finally {
                busy = false
            }
        }
    }

    override fun onCleared() {
        auth?.removeAuthStateListener(listener)
        super.onCleared()
    }
}
