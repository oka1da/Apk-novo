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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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

internal fun groupLabel(pill: String, song: Song) = when (pill) {
    "Estilo" -> song.style.ifBlank { "Outros" }
    "Afinação" -> tuningLabel(song.tuning)
    "Tom" -> song.key.ifBlank { "Sem tom" }
    else -> song.artist.ifBlank { "Sem artista" }
}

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
    searching: Boolean,
    onSearchingChange: (Boolean) -> Unit,
    onOpenMenu: () -> Unit,
    onCreateTab: (String) -> Unit,
    onRenameTab: (String, String) -> Unit,
    onDeleteTab: (String) -> Unit,
    onAddToTab: (String) -> Unit,
    focusTabId: String?,
    onTabFocused: () -> Unit,
) {
    // "" = criando uma pílula; um id = renomeando
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val tabs = library.customTabs
    var query by rememberSaveable { mutableStateOf("") }
    // Cada aba guarda a própria pesquisa
    var tabQueries by rememberSaveable { mutableStateOf(mapOf<Int, String>()) }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    val pager = rememberPagerState { PILLS.size + library.customTabs.size }
    val pills = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sorted = remember(library.songs) { library.songs.sortedBy { searchable(it.title) } }

    val context = LocalContext.current
    val recentSearches = remember { RecentSearches(context) }
    val focus = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }
    val tab = pager.targetPage
    val tabQuery = tabQueries[tab].orEmpty()

    fun closeSearch() {
        recentSearches.add(query)
        query = ""
        onSearchingChange(false)
    }
    BackHandler(enabled = searching || tabQuery.isNotEmpty() || pager.currentPage != 0) {
        when {
            searching -> closeSearch()
            tabQuery.isNotEmpty() -> {
                tabQueries = tabQueries - tab
                focus.clearFocus()
            }
            else -> scope.launch { pager.animateScrollToPage(0) }
        }
    }
    LaunchedEffect(pager.targetPage) {
        focus.clearFocus()
        pills.animateScrollToItem((pager.targetPage - 1).coerceAtLeast(0))
    }
    LaunchedEffect(focusTabId, tabs) {
        val index = tabs.indexOfFirst { it.id == focusTabId }
        if (index >= 0) {
            onTabFocused()
            pager.scrollToPage(PILLS.size + index)
        }
    }
    Scaffold(
        topBar = {
            if (searching) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(start = 4.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = ::closeSearch) { Icon(AppIcons.Back, contentDescription = "Fechar busca") }
                    PillSearch(
                        query,
                        { query = it },
                        Modifier.weight(1f),
                        searchFocus,
                        onSearch = { recentSearches.add(query) },
                    )
                    // Dentro do topBar porque o campo precisa existir antes do foco.
                    // O teclado só abre numa busca nova, não ao voltar de uma música.
                    LaunchedEffect(Unit) { if (query.isEmpty()) searchFocus.requestFocus() }
                }
            } else {
                // Na tela inicial o nome fica ao lado do menu; nas demais abas vira a pesquisa da aba
                val home = PILLS.getOrNull(tab).let { it == "Início" || it == "Todas" }
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onOpenMenu) { Icon(AppIcons.Menu, contentDescription = "Abrir menu") }
                    },
                    title = {
                        if (home) {
                            Text("CifraMaster", fontWeight = FontWeight.Bold)
                        } else {
                            PillSearch(
                                tabQuery,
                                { tabQueries = if (it.isEmpty()) tabQueries - tab else tabQueries + (tab to it) },
                                Modifier.fillMaxWidth().padding(end = 12.dp),
                            )
                        }
                    },
                    actions = {
                        if (home) {
                            IconButton(onClick = { onSearchingChange(true) }) {
                                Icon(AppIcons.Search, contentDescription = "Buscar")
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                searching -> Box(Modifier.imePadding()) {
                    val term = searchable(query.trim())
                    Page {
                        if (term.isEmpty()) {
                            if (recentSearches.terms.isNotEmpty()) {
                                item { RecentHeader(recentSearches::clear) }
                                items(recentSearches.terms) { recent ->
                                    RecentRow(recent, onPick = { query = recent }, onRemove = { recentSearches.remove(recent) })
                                }
                            }
                        } else {
                            val songs = sorted.filter { term in searchable("${it.title} ${it.artist}") }
                            val playlists = library.playlists
                                .filter {
                                    val name = searchable(it.name)
                                    if (term.length == 1) name.startsWith(term) else term in name
                                }
                                .sortedBy { searchable(it.name) }
                            if (songs.isEmpty() && playlists.isEmpty()) empty("Nenhuma música encontrada no repertório.")
                            if (songs.isNotEmpty()) {
                                header("Músicas", songs.size)
                                songRows(songs, "") {
                                    recentSearches.add(query)
                                    onOpenSong(it)
                                }
                            }
                            if (playlists.isNotEmpty()) {
                                header("Setlists", playlists.size)
                                items(playlists) { playlist ->
                                    PlaylistCard(
                                        playlist,
                                        library.songsOf(playlist).size,
                                        onOpen = {
                                            recentSearches.add(query)
                                            onOpenPlaylist(playlist)
                                        },
                                        onPlay = { onPlayPlaylist(playlist) },
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyRow(
                        state = pills,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(PILLS + tabs.map { it.name }) { index, label ->
                            FilterChip(
                                selected = pager.targetPage == index,
                                onClick = { scope.launch { pager.animateScrollToPage(index) } },
                                label = { Text(label) },
                                shape = CircleShape,
                            )
                        }
                        if (tabs.size < Library.MAX_TABS) {
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { naming = "" },
                                    label = { Icon(AppIcons.Plus, contentDescription = "Nova pílula", Modifier.size(18.dp)) },
                                    shape = CircleShape,
                                )
                            }
                        }
                    }
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        val term = searchable(tabQueries[page].orEmpty().trim())
                        fun matches(song: Song) = term in searchable("${song.title} ${song.artist}")
                        Page {
                            val playlists =
                                if (page == 1) library.playlists.filter { term in searchable(it.name) } else library.playlists
                            val noMatch = "Nada encontrado."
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
                                        if (playlists.isEmpty()) empty(if (term.isEmpty()) "Nenhum setlist ainda." else noMatch)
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
                                    val favorites = library.songsByIds(library.favorites).filter(::matches)
                                    header("Favoritas", favorites.size)
                                    songRows(
                                        favorites,
                                        if (term.isEmpty()) "Toque em ☆ numa cifra para favoritar." else noMatch,
                                        onOpenSong,
                                    )
                                }
                                in PILLS.indices -> groups(PILLS[page], sorted, term, expanded, { expanded = it }, onOpenSong)
                                else -> {
                                    val pill = tabs.getOrNull(page - PILLS.size) ?: return@Page
                                    val songs = library.songsByIds(pill.songIds)
                                    val lists = library.playlists.filter { it.id in pill.playlistIds }
                                    header(pill.name, songs.size + lists.size, "+ Adicionar") { onAddToTab(pill.id) }
                                    item(key = "actions:${pill.id}") {
                                        Row(Modifier.padding(horizontal = 4.dp)) {
                                            TextButton(onClick = { naming = pill.id }) { Text("Renomear") }
                                            TextButton(onClick = { deleting = pill.id }) { Text("Excluir pílula") }
                                        }
                                    }
                                    val foundLists = lists.filter { term in searchable(it.name) }
                                    val foundSongs = songs.filter(::matches)
                                    if (foundLists.isEmpty() && foundSongs.isEmpty()) {
                                        empty(if (term.isEmpty()) "Pílula vazia. Toque em + Adicionar." else noMatch)
                                    }
                                    items(foundLists, key = { "pl:${it.id}" }) { playlist ->
                                        PlaylistCard(
                                            playlist,
                                            library.songsOf(playlist).size,
                                            onOpen = { onOpenPlaylist(playlist) },
                                            onPlay = { onPlayPlaylist(playlist) },
                                        )
                                    }
                                    items(foundSongs, key = { "song:${it.id}" }) { song ->
                                        SongCard(song) { onOpenSong(song) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    naming?.let { id ->
        NameDialog(
            title = if (id.isEmpty()) "Nova pílula" else "Renomear pílula",
            initial = tabs.firstOrNull { it.id == id }?.name.orEmpty(),
            onConfirm = {
                naming = null
                if (id.isEmpty()) onCreateTab(it) else onRenameTab(id, it)
            },
            onDismiss = { naming = null },
        )
    }
    deleting?.let { id ->
        ConfirmDialog(
            "Excluir pílula",
            "As músicas e os setlists continuam na biblioteca.",
            "Excluir",
            onConfirm = {
                deleting = null
                // As pesquisas são guardadas por posição, que muda ao excluir
                tabQueries = tabQueries.filterKeys { it < PILLS.size }
                scope.launch {
                    pager.scrollToPage(0)
                    onDeleteTab(id)
                }
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(Library.MAX_TAB_NAME) },
                label = { Text("Nome da pílula") },
                placeholder = { Text("Ex: Barzinho, Acústico, Igreja...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun LazyListScope.groups(
    pill: String,
    songs: List<Song>,
    term: String,
    expanded: List<String>,
    onExpand: (List<String>) -> Unit,
    onOpen: (Song) -> Unit,
) {
    val groups = songs
        .filter { term in searchable("${it.title} ${it.artist} ${groupLabel(pill, it)}") }
        .groupBy { groupLabel(pill, it) }
        .toSortedMap(compareBy<String> { searchable(it) }.thenBy { it })

    header(pill, groups.size)
    if (groups.isEmpty()) empty(if (term.isEmpty()) "Nenhuma música ainda." else "Nada encontrado.")
    groups.forEach { (name, members) ->
        val id = "$pill:$name"
        // Durante a pesquisa os grupos abrem para mostrar o que foi encontrado
        val open = term.isNotEmpty() || id in expanded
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
