package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import com.onrender.cifras_app2.twa.LibraryViewModel

@Composable
fun CifraMasterApp(viewModel: LibraryViewModel) {
    var songId by rememberSaveable { mutableStateOf<String?>(null) }
    var playlistId by rememberSaveable { mutableStateOf<String?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importBackup)
    }
    // Preserva a rolagem e a busca da tela inicial enquanto o leitor está aberto
    val screens = rememberSaveableStateHolder()

    val library = viewModel.library
    val song = library.songs.firstOrNull { it.id == songId }

    if (song != null) {
        BackHandler { songId = null }
        ReaderScreen(song, onBack = { songId = null })
    } else {
        screens.SaveableStateProvider("home") {
            HomeScreen(
                library = library,
                loading = viewModel.loading,
                message = viewModel.message,
                onMessageShown = { viewModel.message = null },
                openPlaylist = library.playlists.firstOrNull { it.id == playlistId },
                onOpenPlaylist = { playlistId = it?.id },
                onOpenSong = { songId = it.id },
                // Alguns gerenciadores de arquivos não marcam .json como application/json
                onImport = { importer.launch(arrayOf("*/*")) },
            )
        }
    }
}
