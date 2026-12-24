package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onrender.cifras_app2.twa.data.Library
import com.onrender.cifras_app2.twa.data.Playlist
import com.onrender.cifras_app2.twa.data.Song
import java.text.Normalizer

private val ACCENTS = Regex("\\p{Mn}+")

private fun searchable(text: String) =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    library: Library,
    loading: Boolean,
    message: String?,
    onMessageShown: () -> Unit,
    openPlaylist: Playlist?,
    onOpenPlaylist: (Playlist?) -> Unit,
    onOpenSong: (Song) -> Unit,
    onImport: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            onMessageShown()
        }
    }
    if (openPlaylist != null) BackHandler { onOpenPlaylist(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(openPlaylist?.name ?: "CifraMaster", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (openPlaylist != null) TextButton(onClick = { onOpenPlaylist(null) }) { Text("Voltar") }
                },
                actions = {
                    if (openPlaylist == null) TextButton(onClick = onImport, enabled = !loading) { Text("Importar") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                openPlaylist != null -> SongList(library.songsOf(openPlaylist), "Setlist vazia.", onOpenSong)

                library.songs.isEmpty() && library.playlists.isEmpty() -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    Arrangement.Center,
                    Alignment.CenterHorizontally,
                ) {
                    Text("No app atual, use \"Exportar JSON\" e importe o arquivo aqui.")
                    Button(onClick = onImport, Modifier.padding(top = 16.dp)) { Text("Importar backup") }
                }

                else -> {
                    TabRow(selectedTabIndex = tab) {
                        Tab(tab == 0, onClick = { tab = 0 }, text = { Text("Músicas") })
                        Tab(tab == 1, onClick = { tab = 1 }, text = { Text("Setlists") })
                    }
                    if (tab == 0) {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            placeholder = { Text("Buscar música ou artista") },
                            singleLine = true,
                            shape = CircleShape,
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                        )
                        val songs = remember(library, query) {
                            val term = searchable(query.trim())
                            library.songs
                                .filter { term in searchable("${it.title} ${it.artist}") }
                                .sortedBy { searchable(it.title) }
                        }
                        SongList(songs, "Nenhuma música encontrada.", onOpenSong)
                    } else {
                        PlaylistList(library, onOpenPlaylist)
                    }
                }
            }
        }
    }
}

@Composable
private fun SongList(songs: List<Song>, emptyText: String, onOpen: (Song) -> Unit) {
    if (songs.isEmpty()) {
        Text(emptyText, Modifier.padding(24.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        // Setlists podem repetir músicas, por isso não usamos o id como chave
        items(songs) { song ->
            ListItem(
                headlineContent = { Text(song.title) },
                supportingContent = { Text(song.artist) },
                trailingContent = { Text(song.key) },
                modifier = Modifier.clickable { onOpen(song) },
            )
        }
    }
}

@Composable
private fun PlaylistList(library: Library, onOpen: (Playlist) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(library.playlists, key = { it.id }) { playlist ->
            ListItem(
                headlineContent = { Text(playlist.name) },
                supportingContent = { Text("${library.songsOf(playlist).size} músicas") },
                modifier = Modifier.clickable { onOpen(playlist) },
            )
        }
    }
}
