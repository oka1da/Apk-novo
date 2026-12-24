package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onrender.cifras_app2.twa.data.Library
import com.onrender.cifras_app2.twa.data.Playlist
import com.onrender.cifras_app2.twa.data.Song
import kotlinx.coroutines.launch
import java.text.Normalizer

private val PILLS = listOf("Início", "Setlists", "Todas", "Favoritas", "Estilo", "Afinação", "Tom", "Artista")
private val ACCENTS = Regex("\\p{Mn}+")
private const val PREVIEW_SIZE = 4
private val CARD_MODIFIER = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)

internal fun searchable(text: String) =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()

internal fun songCount(count: Int) = if (count == 1) "1 música" else "$count músicas"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    library: Library,
    loading: Boolean,
    onOpenSong: (Song) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onNewSong: () -> Unit,
    onNewPlaylist: () -> Unit,
    onImport: () -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    val pager = rememberPagerState { PILLS.size }
    val pills = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sorted = remember(library.songs) { library.songs.sortedBy { searchable(it.title) } }

    fun closeSearch() {
        searching = false
        query = ""
    }
    BackHandler(enabled = searching || pager.currentPage != 0) {
        if (searching) closeSearch() else scope.launch { pager.animateScrollToPage(0) }
    }
    LaunchedEffect(pager.targetPage) { pills.animateScrollToItem((pager.targetPage - 1).coerceAtLeast(0)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CifraMaster", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = onImport, enabled = !loading) { Text("Importar") }
                    TextButton(onClick = { if (searching) closeSearch() else searching = true }) {
                        Text(if (searching) "Fechar" else "Buscar")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                searching -> {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("Buscar música ou artista") },
                        singleLine = true,
                        shape = CircleShape,
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                    val term = searchable(query.trim())
                    val results = sorted.filter { term in searchable("${it.title} ${it.artist}") }
                    Page { songRows(results, "Nenhuma música encontrada.", onOpenSong) }
                }

                else -> {
                    LazyRow(
                        state = pills,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(PILLS) { index, label ->
                            FilterChip(
                                selected = pager.targetPage == index,
                                onClick = { scope.launch { pager.animateScrollToPage(index) } },
                                label = { Text(label) },
                                shape = CircleShape,
                            )
                        }
                    }
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        Page {
                            val playlists = library.playlists
                            when (page) {
                                0, 1 -> {
                                    val playlistCard: @Composable (Playlist) -> Unit = { playlist ->
                                        PlaylistCard(
                                            playlist,
                                            library.songsOf(playlist).size,
                                            onOpen = { onOpenPlaylist(playlist) },
                                            onPlay = { onPlayPlaylist(playlist) },
                                        )
                                    }
                                    val songCard: @Composable (Song) -> Unit = { song ->
                                        SongCard(song) { onOpenSong(song) }
                                    }
                                    header("Meus setlists", playlists.size, "+ Novo", onNewPlaylist)
                                    if (page == 1) {
                                        if (playlists.isEmpty()) empty("Nenhum setlist ainda.")
                                        items(playlists, key = { "pl:${it.id}" }) { playlistCard(it) }
                                    } else {
                                        preview("setlists", playlists, "Nenhum setlist ainda.", expanded, { expanded = it }, playlistCard)
                                        if (library.songs.isEmpty()) {
                                            item { Welcome(onImport) }
                                        } else {
                                            val inPlaylists = playlists.flatMapTo(HashSet()) { it.songIds }
                                            val loose = sorted.filterNot { it.id in inPlaylists }
                                            header("Sem setlist", loose.size)
                                            preview("loose", loose, "Todas as músicas estão em setlists.", expanded, { expanded = it }, songCard)

                                            val recents = library.songsByIds(library.recents)
                                            header("Últimas tocadas", recents.size)
                                            preview("recents", recents, "Nenhuma música tocada ainda.", expanded, { expanded = it }, songCard)
                                        }
                                    }
                                }
                                2 -> {
                                    header("Todas as músicas", sorted.size, "+ Nova", onNewSong)
                                    songRows(sorted, "Nenhuma música ainda.", onOpenSong)
                                }
                                3 -> {
                                    val favorites = library.songsByIds(library.favorites)
                                    header("Favoritas", favorites.size)
                                    songRows(favorites, "Toque em ☆ numa cifra para favoritar.", onOpenSong)
                                }
                                else -> groups(PILLS[page], sorted, expanded, { expanded = it }, onOpenSong)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.groups(
    pill: String,
    songs: List<Song>,
    expanded: List<String>,
    onExpand: (List<String>) -> Unit,
    onOpen: (Song) -> Unit,
) {
    val groups = songs.groupBy { song ->
        when (pill) {
            "Estilo" -> song.style.ifBlank { "Outros" }
            "Afinação" -> tuningLabel(song.tuning)
            "Tom" -> song.key.ifBlank { "Sem tom" }
            else -> song.artist.ifBlank { "Sem artista" }
        }
    }.toSortedMap(compareBy<String> { searchable(it) }.thenBy { it })

    header(pill, groups.size)
    if (groups.isEmpty()) empty("Nenhuma música ainda.")
    groups.forEach { (name, members) ->
        val id = "$pill:$name"
        val open = id in expanded
        item(key = id) {
            Card(
                onClick = { onExpand(if (open) expanded - id else expanded + id) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                ListItem(
                    headlineContent = { Text(name, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(songCount(members.size)) },
                    trailingContent = { Text(if (open) "▲" else "▼") },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
        if (open) songRows(members, "", onOpen)
    }
}

/** Seção da tela inicial: mostra os primeiros itens e o botão "Ver mais". */
private fun <T> LazyListScope.preview(
    id: String,
    list: List<T>,
    emptyText: String,
    expanded: List<String>,
    onExpand: (List<String>) -> Unit,
    row: @Composable (T) -> Unit,
) {
    if (list.isEmpty()) empty(emptyText)
    val key = "home:$id"
    val open = key in expanded
    items(if (open) list else list.take(PREVIEW_SIZE)) { row(it) }
    if (list.size > PREVIEW_SIZE) {
        item(key = key) {
            TextButton(
                onClick = { onExpand(if (open) expanded - key else expanded + key) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) { Text(if (open) "Ver menos" else "Ver mais (${list.size - PREVIEW_SIZE})") }
        }
    }
}

@Composable
private fun SongCard(song: Song, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = CARD_MODIFIER) {
        ListItem(
            headlineContent = { Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingContent = { Text(song.key, fontWeight = FontWeight.Bold) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun Welcome(onImport: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Traga seu repertório com o \"Exportar JSON\" do app atual.")
        Button(onClick = onImport, Modifier.padding(top = 16.dp)) { Text("Importar backup") }
    }
}

@Composable
private fun Page(content: LazyListScope.() -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 104.dp), content = content) // espaço do dock
}

private fun LazyListScope.header(title: String, count: Int, action: String? = null, onAction: () -> Unit = {}) {
    item(key = "header:$title") {
        Row(
            // Altura mínima igual com ou sem botão, para as margens das seções ficarem iguais
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$title ($count)", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

private fun LazyListScope.empty(text: String) {
    item { Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
}

private fun LazyListScope.songRows(songs: List<Song>, emptyText: String, onOpen: (Song) -> Unit) {
    if (songs.isEmpty()) empty(emptyText)
    items(songs) { song -> SongRow(song) { onOpen(song) } }
}

@Composable
internal fun SongRow(song: Song, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(song.title) },
        supportingContent = { Text(song.artist) },
        trailingContent = { Text(song.key, fontWeight = FontWeight.Bold) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun PlaylistCard(playlist: Playlist, count: Int, onOpen: () -> Unit, onPlay: () -> Unit) {
    Card(onClick = onOpen, modifier = CARD_MODIFIER) {
        ListItem(
            headlineContent = { Text(playlist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(songCount(count)) },
            trailingContent = { if (count > 0) TextButton(onClick = onPlay) { Text("▶") } },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
