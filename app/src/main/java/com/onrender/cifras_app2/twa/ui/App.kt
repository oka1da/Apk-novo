package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.onrender.cifras_app2.twa.LibraryViewModel
import com.onrender.cifras_app2.twa.data.Song
import kotlinx.coroutines.launch
import java.util.UUID

private fun newId(prefix: String) = "$prefix-${UUID.randomUUID()}"

@Composable
fun CifraMasterApp(viewModel: LibraryViewModel) {
    var songId by rememberSaveable { mutableStateOf<String?>(null) }
    // Setlist de onde a música foi aberta, para oferecer a próxima
    var queueId by rememberSaveable { mutableStateOf<String?>(null) }
    var queueIndex by rememberSaveable { mutableIntStateOf(0) }
    var playlistId by rememberSaveable { mutableStateOf<String?>(null) }
    var editSongId by rememberSaveable { mutableStateOf<String?>(null) }
    var editPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var dockTab by rememberSaveable { mutableStateOf(DockTab.Home) }
    val importer =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(viewModel::importBackup)
        }
    val exporter =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri?.let(viewModel::exportBackup)
        }
    var searching by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<DrawerAction?>(null) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Alguns gerenciadores de arquivos não marcam .json como application/json
    fun importBackup() = importer.launch(arrayOf("*/*"))
    // Preserva a aba, a rolagem e a busca da tela inicial enquanto outra tela está aberta
    val screens = rememberSaveableStateHolder()
    val snackbar = remember { SnackbarHostState() }

    val message = viewModel.message
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            viewModel.message = null
        }
    }

    val library = viewModel.library
    val queue =
        library.playlists
            .firstOrNull { it.id == queueId }
            ?.let(library::songsOf)
            .orEmpty()

    fun open(
        song: Song,
        fromPlaylist: String? = null,
        index: Int = 0,
    ) {
        songId = song.id
        queueId = fromPlaylist
        queueIndex = index
        viewModel.update { it.markPlayed(song.id) }
    }

    fun onDrawerAction(action: DrawerAction) {
        scope.launch { drawer.close() }
        when (action) {
            DrawerAction.NewSong -> editSongId = newId("song")
            DrawerAction.NewPlaylist -> editPlaylistId = newId("pl")
            DrawerAction.Import -> if (!viewModel.loading) importBackup()
            DrawerAction.Export -> if (!viewModel.loading) exporter.launch("ciframaster-backup.json")
            DrawerAction.Share -> shareApp(context)
            DrawerAction.Rate -> rateApp(context)
            DrawerAction.Settings, DrawerAction.Help, DrawerAction.Privacy, DrawerAction.About -> dialog = action
        }
    }

    // Arrastar só fecha o menu, para não disputar o gesto com as abas
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen,
        drawerContent = { AppDrawer(::onDrawerAction, onClose = { scope.launch { drawer.close() } }) },
    ) {
        Box(Modifier.fillMaxSize()) {
            val editingSong = editSongId
            val editingPlaylist = editPlaylistId
            val song = library.song(songId)
            val openPlaylist = library.playlists.firstOrNull { it.id == playlistId }

            when {
                editingSong != null -> {
                    key(editingSong) {
                        SongEditorScreen(
                            song = library.song(editingSong),
                            onClose = { editSongId = null },
                            onSave = { draft ->
                                viewModel.update("Cifra salva.", onSaved = { editSongId = null }) {
                                    it.saveSong(editingSong, draft, System.currentTimeMillis())
                                }
                            },
                            onDelete = {
                                viewModel.update("Cifra excluída.", onSaved = { editSongId = null }) {
                                    it.deleteSong(editingSong, System.currentTimeMillis())
                                }
                            },
                        )
                    }
                }

                editingPlaylist != null -> {
                    key(editingPlaylist) {
                        PlaylistEditorScreen(
                            playlist = library.playlists.firstOrNull { it.id == editingPlaylist },
                            library = library,
                            onClose = { editPlaylistId = null },
                            onSave = { name, ids ->
                                viewModel.update("Setlist salvo.", onSaved = { editPlaylistId = null }) {
                                    it.savePlaylist(editingPlaylist, name, ids, System.currentTimeMillis())
                                }
                            },
                            onDelete = {
                                viewModel.update("Setlist excluído.", onSaved = { editPlaylistId = null }) {
                                    it.deletePlaylist(editingPlaylist, System.currentTimeMillis())
                                }
                            },
                        )
                    }
                }

                song != null -> {
                    key(song.id, queueIndex) {
                        BackHandler { songId = null }
                        val next = queue.getOrNull(queueIndex + 1)
                        ReaderScreen(
                            song = song,
                            favorite = song.id in library.favorites,
                            next = next,
                            onNext = { next?.let { open(it, queueId, queueIndex + 1) } },
                            onToggleFavorite = { viewModel.update { it.toggleFavorite(song.id) } },
                            onEdit = { editSongId = song.id },
                            onBack = { songId = null },
                        )
                    }
                }

                openPlaylist != null -> {
                    BackHandler { playlistId = null }
                    PlaylistScreen(
                        name = openPlaylist.name,
                        songs = library.songsOf(openPlaylist),
                        onOpen = { index, item -> open(item, openPlaylist.id, index) },
                        onEdit = { editPlaylistId = openPlaylist.id },
                        onBack = { playlistId = null },
                    )
                }

                else -> {
                    if (dockTab == DockTab.Home) {
                        screens.SaveableStateProvider("home") {
                            HomeScreen(
                                library = library,
                                loading = viewModel.loading,
                                onOpenSong = { open(it) },
                                onOpenPlaylist = { playlistId = it.id },
                                onPlayPlaylist = { playlist ->
                                    library.songsOf(playlist).firstOrNull()?.let { open(it, playlist.id) }
                                },
                                onNewSong = { editSongId = newId("song") },
                                onNewPlaylist = { editPlaylistId = newId("pl") },
                                onImport = ::importBackup,
                                searching = searching,
                                onSearchingChange = { searching = it },
                                onOpenMenu = { scope.launch { drawer.open() } },
                            )
                        }
                    } else {
                        BackHandler { dockTab = DockTab.Home }
                        ComingSoonScreen(dockTab)
                    }
                    if (dockTab != DockTab.Home || !searching) {
                        FloatingDock(
                            selected = dockTab,
                            onSelect = { dockTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                        )
                    }
                }
            }
            SnackbarHost(
                snackbar,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 96.dp),
            )
        }
    }
    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
    dialog?.let { DrawerDialog(it, onDismiss = { dialog = null }) }
}
