package com.oka1da.songsuite

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.oka1da.songsuite.auth.AuthViewModel
import com.oka1da.songsuite.ui.CifraMasterApp
import com.oka1da.songsuite.ui.CifraMasterTheme
import com.oka1da.songsuite.ui.LoginScreen
import com.oka1da.songsuite.ui.TermsScreen
import com.oka1da.songsuite.ui.AccessScreen

class MainActivity : ComponentActivity() {
    private val auth by viewModels<AuthViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            CifraMasterTheme {
                val prefs = remember { getSharedPreferences("onboarding", MODE_PRIVATE) }
                var guest by remember { mutableStateOf(prefs.getBoolean("guest", false)) }
                val user = auth.user
                LaunchedEffect(user?.uid) {
                    if (user != null) {
                        prefs.edit().putBoolean("guest", false).apply()
                        guest = false
                    }
                }
                val accountId = user?.uid ?: "local-guest"
                var accepted by remember(accountId) { mutableStateOf(prefs.getInt("terms-$accountId", 0) == 1) }
                var accessDone by remember(accountId) { mutableStateOf(prefs.getBoolean("access-$accountId", false)) }
                if (!accepted || !accessDone || (user == null && !guest)) SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = false
                        isAppearanceLightNavigationBars = false
                    }
                }
                val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    prefs.edit().putBoolean("access-$accountId", true).apply()
                    accessDone = true
                }
                when {
                    user == null && !guest -> LoginScreen(auth.busy, auth.configured, auth.error,
                        onGoogleSignIn = { auth.signIn(this) }, onLater = {
                            prefs.edit().putBoolean("guest", true).apply()
                            guest = true
                        })
                    !accepted -> TermsScreen(onAccept = {
                        prefs.edit().putInt("terms-$accountId", 1).apply()
                        accepted = true
                    }, onBack = { if (user == null) {
                        prefs.edit().putBoolean("guest", false).apply()
                        guest = false
                    } else auth.signOut() })
                    !accessDone -> AccessScreen(onContinue = {
                        prefs.edit().putBoolean("access-$accountId", true).apply()
                        accessDone = true
                    }, onRequestMic = {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            prefs.edit().putBoolean("access-$accountId", true).apply()
                            accessDone = true
                        } else microphone.launch(Manifest.permission.RECORD_AUDIO)
                    })
                    else -> {
                    key(accountId) {
                        val factory = remember(accountId) {
                            viewModelFactory { initializer { LibraryViewModel(application, accountId, user?.email.orEmpty()) } }
                        }
                        val library: LibraryViewModel = viewModel(key = accountId, factory = factory)
                        val autoDriveConsent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
                            if (result.resultCode == Activity.RESULT_OK) library.driveAuthorizationResult(result.data)
                        }
                        LaunchedEffect(accountId) {
                            if (user != null) {
                                library.ensureAutoSync(this@MainActivity) { pending ->
                                    autoDriveConsent.launch(IntentSenderRequest.Builder(pending).build())
                                }
                            }
                        }
                        CifraMasterTheme(library.library.settings.theme) {
                            val lightBars = library.library.settings.theme == "light" ||
                                (library.library.settings.theme == "system" && !isSystemInDarkTheme())
                            SideEffect {
                                WindowCompat.getInsetsController(window, window.decorView).apply {
                                    isAppearanceLightStatusBars = lightBars
                                    isAppearanceLightNavigationBars = lightBars
                                }
                            }
                            CifraMasterApp(library, user?.displayName ?: "Convidado", user?.email.orEmpty(), user?.photoUrl?.toString(), user == null) {
                                library.prepareSignOut()
                                if (user == null) {
                                    prefs.edit().putBoolean("guest", false).apply()
                                    guest = false
                                } else auth.signOut()
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
