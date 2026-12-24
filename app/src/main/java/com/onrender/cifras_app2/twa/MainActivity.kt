package com.onrender.cifras_app2.twa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.onrender.cifras_app2.twa.ui.CifraMasterApp
import com.onrender.cifras_app2.twa.ui.CifraMasterTheme

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<LibraryViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            CifraMasterTheme {
                CifraMasterApp(viewModel)
            }
        }
    }
}
