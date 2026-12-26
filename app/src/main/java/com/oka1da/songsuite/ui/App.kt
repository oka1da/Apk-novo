package com.oka1da.songsuite.ui

import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import com.oka1da.songsuite.LibraryViewModel
import com.oka1da.songsuite.data.Song
import kotlinx.coroutines.launch
import java.util.UUID

private fun newId(prefix: String) = "$prefix-${UUID.randomUUID()}"

private const val QUICK_QUEUE = "quick-queue"
private val DOCK_HEIGHT = 86.dp

@Composable
fun CifraMasterApp(viewModel: LibraryViewModel, accountName: String, accountEmail: String, accountPhoto: String?, guest: Boolean = false, onSignOut: () -> Unit) {
    var accountOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var reopenDrawerOnSettingsBack by rememberSaveable { mutableStateOf(false) }
    var homeRequest by rememberSaveable { mutableIntStateOf(0) }
    var songId by rememberSaveable { mutableStateOf<String?>(null) }
    // Setlist de onde a música foi aberta, para oferecer a próxima
    var queueId by rememberSaveable { mutableStateOf<String?>(null) }
    var queueIndex by rememberSaveable { mutableIntStateOf(0) }
    var playlistId by rememberSaveable { mutableStateOf<String?>(null) }
    var editSongId by rememberSaveable { mutableStateOf<String?>(null) }
    var editPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var dockTab by rememberSaveable { mutableStateOf(DockTab.Home) }
    // Pílula que está recebendo itens, com o conteúdo anterior para o "Cancelar"
    var pickingTabId by rememberSaveable { mutableStateOf<String?>(null) }
    var previousSongs by rememberSaveable { mutableStateOf(listOf<String>()) }
    var previousPlaylists by rememberSaveable { mutableStateOf(listOf<String>()) }
    var focusTabId by rememberSaveable { mutableStateOf<String?>(null) }
    // Músicas de partida do setlist criado a partir da fila rápida
    var draftSongs by rememberSaveable { mutableStateOf(listOf<String>()) }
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

    val driveConsent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.driveAuthorizationResult(result.data)
        else viewModel.message = "O acesso ao Drive não foi autorizado."
    }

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
    fun goBack() {
        when {
            settingsOpen -> {
                settingsOpen = false
                if (reopenDrawerOnSettingsBack) {
                    reopenDrawerOnSettingsBack = false
                    scope.launch { drawer.open() }
                }
            }
            accountOpen -> accountOpen = false
            editSongId != null -> editSongId = null
            editPlaylistId != null -> editPlaylistId = null
            songId != null -> songId = null
            pickingTabId != null -> pickingTabId = null
            playlistId != null -> playlistId = null
            dockTab != DockTab.Home -> dockTab = DockTab.Home
        }
    }
    val queue =
        if (queueId == QUICK_QUEUE) {
            library.songsByIds(library.quickQueue)
        } else {
            library.playlists
                .firstOrNull { it.id == queueId }
                ?.let(library::songsOf)
                .orEmpty()
        }

    fun newPlaylist(songs: List<String> = emptyList()) {
        draftSongs = songs
        editPlaylistId = newId("pl")
    }

    fun addToTab(id: String) {
        val tab = viewModel.library.customTabs.firstOrNull { it.id == id }
        previousSongs = tab?.songIds.orEmpty()
        previousPlaylists = tab?.playlistIds.orEmpty()
        pickingTabId = id
    }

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
            DrawerAction.NewPlaylist -> newPlaylist()
            DrawerAction.Import -> if (!viewModel.loading) importBackup()
            DrawerAction.Export -> if (!viewModel.loading) exporter.launch("ciframaster-backup.json")
            DrawerAction.Share -> shareApp(context)
            DrawerAction.Rate -> rateApp(context)
            DrawerAction.Settings -> {
                reopenDrawerOnSettingsBack = true
                settingsOpen = true
            }
            DrawerAction.Help, DrawerAction.Privacy, DrawerAction.About -> dialog = action
        }
    }

    // Arrastar só fecha o menu, para não disputar o gesto com as abas
    BackHandler(enabled = (settingsOpen || accountOpen || editSongId != null || editPlaylistId != null || songId != null ||
        pickingTabId != null || playlistId != null || dockTab != DockTab.Home) && !drawer.isOpen) { goBack() }
    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen,
        drawerContent = { AppDrawer(::onDrawerAction, onClose = { scope.launch { drawer.close() } },
            theme = library.settings.theme,
            onTheme = { mode -> viewModel.update { it.copy(settings = it.settings.copy(theme = mode)) } },
            drawerOpen = drawer.isOpen) },
    ) {
        Box(Modifier.fillMaxSize()) {
            val editingSong = editSongId
            val editingPlaylist = editPlaylistId
            val song = library.song(songId)
            val openPlaylist = library.playlists.firstOrNull { it.id == playlistId }
            val pickingTab = library.customTabs.firstOrNull { it.id == pickingTabId }

            val screenKey = when {
                settingsOpen -> "settings"
                accountOpen -> "account"
                editingSong != null -> "editSong:$editingSong"
                editingPlaylist != null -> "editPlaylist:$editingPlaylist"
                song != null -> "reader:${song.id}:$queueIndex"
                pickingTab != null -> "pickTab:${pickingTab.id}"
                openPlaylist != null -> "playlist:${openPlaylist.id}"
                else -> "home"
            }

            AnimatedContent(
                targetState = screenKey,
                transitionSpec = {
                    fadeIn(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                },
                label = "screenTransition",
                modifier = Modifier.fillMaxSize(),
            ) { targetKey ->
                Box(Modifier.fillMaxSize()) {
                    when {
                        targetKey == "settings" -> AppSettingsScreen(
                    library = library,
                    onSettings = { settings -> viewModel.update { it.copy(settings = settings.normalized()) } },
                    onCustomTabs = { from, to -> viewModel.update { current ->
                        current.copy(customTabs = current.customTabs.toMutableList().apply { add(to, removeAt(from)) })
                    } },
                    onBack = ::goBack,
                )
                        targetKey == "account" -> AccountScreen(
                    name = accountName, email = accountEmail, photo = accountPhoto, library = library,
                    backup = viewModel.backup, authorizing = viewModel.authorizingDrive,
                    onAuthorize = {
                        (context as? Activity)?.let { activity ->
                            viewModel.authorizeDrive(activity) { pending ->
                                driveConsent.launch(IntentSenderRequest.Builder(pending).build())
                            }
                        }
                    },
                    onPause = viewModel::pauseBackup,
                    onBackup = { viewModel.backupNow() }, onRestore = viewModel::restoreBackup,
                    onReplace = { viewModel.backupNow(replace = true) },
                    onSignOut = onSignOut, onBack = ::goBack, guest = guest,
                )
                        targetKey.startsWith("editSong:") && editingSong != null -> {
                    key(editingSong) {
                        SongEditorScreen(
                            song = library.song(editingSong),
                            onClose = ::goBack,
                            onSave = { draft ->
                                viewModel.update("Cifra salva.", onSaved = ::goBack) {
                                    it.saveSong(editingSong, draft, System.currentTimeMillis())
                                }
                            },
                            onDelete = {
                                viewModel.update("Cifra excluída.", onSaved = ::goBack) {
                                    it.deleteSong(editingSong, System.currentTimeMillis())
                                }
                            },
                        )
                    }
                }

                        targetKey.startsWith("editPlaylist:") && editingPlaylist != null -> {
                    key(editingPlaylist) {
                        PlaylistEditorScreen(
                            playlist = library.playlists.firstOrNull { it.id == editingPlaylist },
                            library = library,
                            draft = draftSongs,
                            onClose = ::goBack,
                            onSave = { name, ids ->
                                viewModel.update("Setlist salvo.", onSaved = ::goBack) {
                                    it.savePlaylist(editingPlaylist, name, ids, System.currentTimeMillis())
                                }
                            },
                            onDelete = {
                                viewModel.update("Setlist excluído.", onSaved = ::goBack) {
                                    it.deletePlaylist(editingPlaylist, System.currentTimeMillis())
                                }
                            },
                        )
                    }
                }

                        targetKey.startsWith("reader:") -> {
                            val parts = targetKey.removePrefix("reader:").split(":")
                            val targetSong = library.song(parts.firstOrNull())
                            if (targetSong != null) {
                                key(targetSong.id, parts.getOrNull(1)) {
                                    val next = queue.getOrNull(queueIndex + 1)
                                    ReaderScreen(
                                        song = targetSong,
                                        favorite = targetSong.id in library.favorites,
                                        next = next,
                                        onNext = { next?.let { open(it, queueId, queueIndex + 1) } },
                                        onToggleFavorite = { viewModel.update { it.toggleFavorite(targetSong.id) } },
                                        onEdit = { editSongId = targetSong.id },
                                        onBack = ::goBack,
                                        onOpenMenu = { scope.launch { drawer.open() } },
                                        fontSize = library.settings.readerFontSize,
                                        speed = library.settings.readerSpeed,
                                        onFontSize = { value -> viewModel.update { it.copy(settings = it.settings.copy(readerFontSize = value)) } },
                                        onSpeed = { value -> viewModel.update { it.copy(settings = it.settings.copy(readerSpeed = value)) } },
                                        onTranspose = { value -> viewModel.update { current ->
                                            current.copy(songs = current.songs.map {
                                                if (it.id == targetSong.id) Song(org.json.JSONObject(it.json.toString()).put("readerTranspose", value)) else it
                                            })
                                        } },
                                        onCapo = { value -> viewModel.update { current ->
                                            current.copy(songs = current.songs.map {
                                                if (it.id == targetSong.id) Song(org.json.JSONObject(it.json.toString()).put("readerCapo", value)) else it
                                            })
                                        } },
                                        playlists = library.playlists,
                                        customTabs = library.customTabs,
                                        songsOfPlaylist = library::songsOf,
                                        onSaveToLists = { selectedPlIds, selectedTabIds ->
                                            viewModel.update("Salvo nas listas.") { current ->
                                                val now = System.currentTimeMillis()
                                                var nextLib = current
                                                current.playlists.forEach { pl ->
                                                    val has = targetSong.id in pl.songIds
                                                    val want = pl.id in selectedPlIds
                                                    when {
                                                        want && !has -> nextLib = nextLib.savePlaylist(pl.id, pl.name, pl.songIds + targetSong.id, now)
                                                        !want && has -> nextLib = nextLib.savePlaylist(pl.id, pl.name, pl.songIds.filterNot { it == targetSong.id }, now)
                                                    }
                                                }
                                                current.customTabs.forEach { tab ->
                                                    val has = targetSong.id in tab.songIds
                                                    val want = tab.id in selectedTabIds
                                                    when {
                                                        want && !has -> nextLib = nextLib.setTabContent(tab.id, tab.songIds + targetSong.id, tab.playlistIds)
                                                        !want && has -> nextLib = nextLib.setTabContent(tab.id, tab.songIds.filterNot { it == targetSong.id }, tab.playlistIds)
                                                    }
                                                }
                                                nextLib
                                            }
                                        },
                                        onCreatePlaylist = { newPlaylist(listOf(targetSong.id)) },
                                    )
                                }
                            }
                        }

                        targetKey.startsWith("pickTab:") && pickingTab != null -> {
                    val id = pickingTab.id
                    fun change(songs: (List<String>) -> List<String>, lists: (List<String>) -> List<String>) {
                        viewModel.update { current ->
                            val tab = current.customTabs.firstOrNull { it.id == id } ?: return@update current
                            current.setTabContent(id, songs(tab.songIds), lists(tab.playlistIds))
                        }
                    }
                    fun done() {
                        focusTabId = id
                        goBack()
                    }
                    key(id) {
                        SongPicker(
                            title = "Adicionar em ${pickingTab.name}",
                            library = library,
                            selected = pickingTab.songIds,
                            onAdd = { ids -> change({ (it + ids).distinct() }, { it }) },
                            onRemove = { songId -> change({ it - songId }, { it }) },
                            onBack = ::done,
                            confirmLabel = "Concluir",
                            onConfirm = ::done,
                            cancelLabel = "Cancelar",
                            onCancel = {
                                change({ previousSongs }, { previousPlaylists })
                                done()
                            },
                            selectedPlaylists = pickingTab.playlistIds,
                            onAddPlaylist = { list -> change({ it }, { (it + list).distinct() }) },
                            onRemovePlaylist = { list -> change({ it }, { it - list }) },
                        )
                    }
                }

                        targetKey.startsWith("playlist:") -> {
                            val targetPlaylist = library.playlists.firstOrNull { it.id == targetKey.removePrefix("playlist:") }
                            if (targetPlaylist != null) {
                                PlaylistScreen(
                                    name = targetPlaylist.name,
                                    songs = library.songsOf(targetPlaylist),
                                    onOpen = { index, item -> open(item, targetPlaylist.id, index) },
                                    onEdit = { editPlaylistId = targetPlaylist.id },
                                    onBack = ::goBack,
                                )
                            }
                        }

                        targetKey == "home" -> {
                    if (dockTab == DockTab.Home) {
                        screens.SaveableStateProvider("home") {
                            HomeScreen(
                                library = library,
                                loading = viewModel.loading,
                                onOpenSong = { open(it) },
                                onEditSong = { editSongId = it.id },
                                onDeleteSong = { song ->
                                    viewModel.update("Cifra excluída.") { it.deleteSong(song.id, System.currentTimeMillis()) }
                                },
                                onToggleFavorite = { song ->
                                    val fav = song.id in library.favorites
                                    viewModel.update(if (fav) "Removida dos favoritos." else "Adicionada aos favoritos.") {
                                        it.toggleFavorite(song.id)
                                    }
                                },
                                onToggleQueueSong = { song ->
                                    val queued = song.id in library.quickQueue
                                    viewModel.update(if (queued) "Removida da fila rápida." else "Adicionada à fila rápida.") {
                                        if (queued) it.dequeue(song.id) else it.enqueue(listOf(song.id))
                                    }
                                },
                                onAddSongToPlaylist = { song, playlist ->
                                    if (song.id in playlist.songIds) {
                                        viewModel.message = "Essa música já está em ${playlist.name}."
                                    } else {
                                        viewModel.update("Adicionada a ${playlist.name}.") {
                                            it.savePlaylist(playlist.id, playlist.name, playlist.songIds + song.id, System.currentTimeMillis())
                                        }
                                    }
                                },
                                onCreatePlaylistWithSong = { song ->
                                    val id = newId("pl")
                                    viewModel.update(onSaved = { editPlaylistId = id }) {
                                        it.savePlaylist(id, "Novo setlist", listOf(song.id), System.currentTimeMillis())
                                    }
                                },
                                onOpenPlaylist = { playlistId = it.id },
                                onPlayPlaylist = { playlist ->
                                    library.songsOf(playlist).firstOrNull()?.let { open(it, playlist.id) }
                                },
                                onEditPlaylist = { editPlaylistId = it.id },
                                onDeletePlaylist = { playlist ->
                                    viewModel.update("Setlist excluído.") { it.deletePlaylist(playlist.id, System.currentTimeMillis()) }
                                },
                                onEnqueuePlaylist = { playlist ->
                                    if (playlist.songIds.isNotEmpty()) {
                                        viewModel.update("Músicas adicionadas à fila rápida.") { it.enqueue(playlist.songIds) }
                                    }
                                },
                                onDuplicatePlaylist = { playlist ->
                                    val id = newId("pl")
                                    viewModel.update("Setlist duplicado.") {
                                        it.savePlaylist(id, "${playlist.name} (cópia)", playlist.songIds, System.currentTimeMillis())
                                    }
                                },
                                onNewPlaylist = { newPlaylist() },
                                onExport = { if (!viewModel.loading) exporter.launch("ciframaster-backup.json") },
                                searching = searching,
                                onSearchingChange = { searching = it },
                                onOpenMenu = { scope.launch { drawer.open() } },
                                onCreateTab = { name ->
                                    val id = newId("tab")
                                    viewModel.update(onSaved = { addToTab(id) }) {
                                        it.saveTab(id, name, System.currentTimeMillis())
                                    }
                                },
                                onRenameTab = { id, name ->
                                    viewModel.update { it.saveTab(id, name, System.currentTimeMillis()) }
                                },
                                onDeleteTab = { id -> viewModel.update("Pílula excluída.") { it.deleteTab(id) } },
                                onAddToTab = ::addToTab,
                                focusTabId = focusTabId,
                                onTabFocused = { focusTabId = null },
                                homeRequest = homeRequest, accountName = accountName, accountPhoto = accountPhoto,
                                onOpenAccount = { accountOpen = true },
                                onSearchHistory = { terms -> viewModel.update { it.copy(settings = it.settings.copy(recentSearches = terms)) } },
                                onSortChange = { pill, mode -> viewModel.update { current ->
                                    current.copy(settings = current.settings.copy(pillSorts = current.settings.pillSorts + (pill to mode)))
                                } },
                                drawerOpen = drawer.isOpen,
                            )
                        }
                    } else if (dockTab == DockTab.Queue) {
                        // O dock continua visível abaixo do menu, como no app antigo
                        Surface(Modifier.fillMaxSize()) {
                            screens.SaveableStateProvider("queue") {
                                Box(Modifier.navigationBarsPadding().padding(bottom = DOCK_HEIGHT)) {
                                    QueueScreen(
                                        library = library,
                                        onChange = { change -> viewModel.update(change = change) },
                                        onPlay = { index ->
                                            library.songsByIds(library.quickQueue).getOrNull(index)
                                                ?.let { open(it, QUICK_QUEUE, index) }
                                        },
                                        onCreatePlaylist = ::newPlaylist,
                                        onBack = ::goBack,
                                    )
                                }
                            }
                        }
                    } else {
                        ComingSoonScreen(dockTab)
                    }
                    if (dockTab != DockTab.Home || !searching) {
                        FloatingDock(
                            selected = dockTab,
                            onSelect = {
                                dockTab = it
                                if (it == DockTab.Home) { homeRequest++; searching = false }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                        )
                    }
                }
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
    dialog?.let { DrawerDialog(it, onDismiss = { dialog = null }) }
}
