package com.oka1da.songsuite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.oka1da.songsuite.auth.AuthViewModel
import com.oka1da.songsuite.ui.CifraMasterApp
import com.oka1da.songsuite.ui.CifraMasterTheme
import com.oka1da.songsuite.ui.LoginScreen

class MainActivity : ComponentActivity() {
    private val auth by viewModels<AuthViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            CifraMasterTheme {
                val user = auth.user
                if (user == null) {
                    LoginScreen(auth.busy, auth.configured, auth.error) { auth.signIn(this) }
                } else {
                    key(user.uid) {
                        val factory = remember(user.uid) {
                            viewModelFactory { initializer { LibraryViewModel(application, user.uid, user.email.orEmpty()) } }
                        }
                        val library: LibraryViewModel = viewModel(key = user.uid, factory = factory)
                        LaunchedEffect(user.uid) { library.resumeBackup() }
                        CifraMasterTheme(library.library.settings.theme) {
                            CifraMasterApp(library, user.displayName.orEmpty(), user.email.orEmpty(), user.photoUrl?.toString()) {
                                library.prepareSignOut()
                                auth.signOut()
                            }
                        }
                    }
                }
            }
        }
    }
}
