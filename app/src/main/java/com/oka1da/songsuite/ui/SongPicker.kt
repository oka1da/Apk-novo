package com.oka1da.songsuite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.oka1da.songsuite.data.Library
import com.oka1da.songsuite.data.Playlist
import com.oka1da.songsuite.data.Song
import kotlinx.coroutines.launch

private val SOURCES = listOf("Todas", "Setlists", "Favoritas", "Estilo", "Afinação", "Tom", "Artista")

private enum class SongSort(val label: String, val field: (Song) -> String) {
    Title("Título", { it.title }),
    Artist("Artista", { it.artist }),
    Key("Tom", { it.key }),
}

/**
 * Menu de adicionar músicas, o mesmo para setlist, fila rápida e pílulas.
 * O que já foi adicionado sai da lista.
 *
 * Com [onAddPlaylist], o "+" de um setlist inclui o próprio setlist em vez das músicas dele.
 * Com [onViewSelected], o botão "Ver" da barra inferior chama quem abriu o menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongPicker(
    title: String,
    library: Library,
    selected: List<String>,
    onAdd: (List<String>) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    cancelLabel: String,
    onCancel: () -> Unit,
    selectedPlaylists: List<String> = emptyList(),
    onAddPlaylist: ((String) -> Unit)? = null,
    onRemovePlaylist: (String) -> Unit = {},
    onViewSelected: (() -> Unit)? = null,
    viewLabel: String = "Ver adicionadas",
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(SongSort.Title) }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    var viewing by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var inlineFocused by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var imeWasVisible by remember { mutableStateOf(false) }
    val pager = rememberPagerState { SOURCES.size }
    val pills = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var collapsedPages by remember { mutableStateOf(mapOf<Int, Boolean>()) }
    val collapsed = !viewing && collapsedPages[pager.targetPage] == true

    LaunchedEffect(pager.targetPage) {
        pills.animateScrollToItem((pager.targetPage - 1).coerceAtLeast(0))
    }
    LaunchedEffect(searchExpanded) {
        if (searchExpanded) searchFocus.requestFocus()
    }
    LaunchedEffect(imeVisible) {
        if (imeWasVisible && !imeVisible && inlineFocused) {
            inlineFocused = false
            focus.clearFocus()
        }
        imeWasVisible = imeVisible
    }

    BackHandler {
        when {
            searchExpanded -> {
                searchExpanded = false
                focus.clearFocus()
            }
            inlineFocused -> {
                inlineFocused = false
                focus.clearFocus()
            }
            viewing -> viewing = false
            else -> onBack()
        }
    }

    val chosen = selected.toSet()
    val available = library.songs
        .filterNot { it.id in chosen }
        .sortedBy { searchable(sort.field(it)) }
    val count = library.songsByIds(selected).size + library.playlists.count { it.id in selectedPlaylists }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        AnimatedVisibility(
                            visible = !searchExpanded,
                            enter = fadeIn(tween(250)),
                            exit = fadeOut(tween(200)),
                        ) {
                            Text(
                                if (viewing) "Adicionadas" else title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AnimatedVisibility(
                            visible = searchExpanded,
                            enter = expandHorizontally(
                                expandFrom = Alignment.End,
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                            ) + fadeIn(tween(300)),
                            exit = shrinkHorizontally(
                                shrinkTowards = Alignment.End,
                                animationSpec = tween(250, easing = FastOutSlowInEasing),
                            ) + fadeOut(tween(200)),
                        ) {
                            PillSearch(
                                query,
                                { query = it },
                                Modifier.fillMaxWidth().padding(end = 12.dp),
                                focusRequester = searchFocus,
                                onClear = { searchExpanded = false },
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            searchExpanded -> {
                                searchExpanded = false
                                focus.clearFocus()
                            }
                            viewing -> viewing = false
                            else -> onBack()
                        }
                    }) {
                        Icon(AppIcons.Back, contentDescription = "Voltar")
                    }
                },
                actions = {
                    AnimatedVisibility(
                        visible = collapsed && !searchExpanded,
                        enter = expandHorizontally(tween(450, easing = FastOutSlowInEasing)) + fadeIn(tween(450, easing = FastOutSlowInEasing)),
                        exit = shrinkHorizontally(tween(250, easing = FastOutSlowInEasing)) + fadeOut(tween(200)),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { searchExpanded = true }) {
                                Icon(AppIcons.Search, contentDescription = "Pesquisar")
                            }
                            PickerSortButton(sort) { sort = it }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (count > 0) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            onViewSelected?.invoke() ?: run {
                                viewing = !viewing
                                if (viewing) searchExpanded = false
                            }
                        }) {
                            Text("$viewLabel ($count)", fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.weight(1f))
                        TextButton(onClick = {
                            viewing = false
                            onCancel()
                        }) { Text(cancelLabel) }
                        Button(onClick = onConfirm) { Text(confirmLabel) }
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (viewing) {
                LazyColumn(Modifier.fillMaxSize().fadingEdges()) {
                    items(library.playlists.filter { it.id in selectedPlaylists }) { playlist ->
                        RemovableRow(playlist.name, songCount(library.songsOf(playlist).size)) { onRemovePlaylist(playlist.id) }
                    }
                    items(library.songsByIds(selected)) { song ->
                        RemovableRow(song.title, song.artist) { onRemove(song.id) }
                    }
                }
                return@Column
            }

            val pillColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
            )
            LazyRow(
                state = pills,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(SOURCES) { index, name ->
                    FilterChip(
                        selected = pager.targetPage == index,
                        onClick = { scope.launch { pager.animateScrollToPage(index) } },
                        label = { Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium) },
                        shape = CircleShape,
                        border = null,
                        colors = pillColors,
                    )
                }
            }

            val term = searchable(query.trim())
            fun matches(song: Song) = matchesQuery(term, song.title, song.artist)
            val collapsePx = with(LocalDensity.current) { 48.dp.toPx() }

            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                val source = SOURCES[page]
                val listState = rememberLazyListState()
                LaunchedEffect(listState, collapsePx) {
                    snapshotFlow { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset >= collapsePx }
                        .collect { scrolled ->
                            if (collapsedPages[page] != scrolled) {
                                collapsedPages = collapsedPages + (page to scrolled)
                            }
                        }
                }
                LazyColumn(Modifier.fillMaxSize().fadingEdges(), state = listState) {
                    item(key = "search-bar") {
                        Row(
                            Modifier
                                .padding(start = 16.dp, end = if (inlineFocused) 16.dp else 4.dp)
                                .graphicsLayer {
                                    alpha = if (listState.firstVisibleItemIndex > 0) 0f
                                    else (1f - listState.firstVisibleItemScrollOffset / collapsePx).coerceIn(0f, 1f)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PillSearch(
                                query,
                                { query = it },
                                Modifier.weight(1f).onFocusChanged { inlineFocused = it.isFocused },
                                onClear = { inlineFocused = false },
                            )
                            AnimatedVisibility(
                                visible = !inlineFocused,
                                enter = expandHorizontally(tween(350, easing = FastOutSlowInEasing)) + fadeIn(tween(350, easing = FastOutSlowInEasing)),
                                exit = shrinkHorizontally(tween(280, easing = FastOutSlowInEasing)) + fadeOut(tween(220)),
                            ) {
                                PickerSortButton(sort) { sort = it }
                            }
                        }
                    }
                    when (source) {
                        "Todas", "Favoritas" -> {
                            val favorites = library.favorites.toSet()
                            val songs = available.filter { matches(it) && (source == "Todas" || it.id in favorites) }
                            if (songs.isEmpty()) emptyRow()
                            songRows(songs, highlightQuery = query) { onAdd(listOf(it)) }
                        }
                        else -> {
                            val groups = if (source == "Setlists") {
                                playlistGroups(library, available, selectedPlaylists, onAdd, onAddPlaylist, term)
                            } else {
                                available
                                    .groupBy { groupLabel(source, it) }
                                    .filterKeys { matchesQuery(term, it) }
                                    .toSortedMap(compareBy<String> { searchable(it) }.thenBy { it })
                                    .map { (name, songs) -> PickerGroup(name, name, songs) { onAdd(songs.map { it.id }) } }
                            }
                            if (groups.isEmpty()) emptyRow()
                            groups.forEach { group ->
                                val id = "$source:${group.id}"
                                val open = term.isNotEmpty() || id in expanded
                                item(key = id) {
                                    ListItem(
                                        headlineContent = {
                                            Text(highlightQueryText(group.name, query), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        },
                                        supportingContent = {
                                            Text(
                                                "${songCount(group.songs.size)}  ${if (open) "▲" else "▼"}",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        },
                                        trailingContent = { AddButton(group.name, group.add) },
                                        modifier = Modifier.clickable { expanded = if (id in expanded) expanded - id else expanded + id },
                                    )
                                    HorizontalDivider()
                                }
                                if (open) songRows(group.songs, indent = true, highlightQuery = query) { onAdd(listOf(it)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerSortButton(sort: SongSort, onSelect: (SongSort) -> Unit) {
    var sortMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { sortMenu = true }) { Icon(AppIcons.Sort, contentDescription = "Ordenar") }
        DropdownMenu(
            expanded = sortMenu,
            onDismissRequest = { sortMenu = false },
            shape = RoundedCornerShape(14.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            SongSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label, fontWeight = if (sort == option) FontWeight.Bold else null) },
                    onClick = {
                        onSelect(option)
                        sortMenu = false
                    },
                )
            }
        }
    }
}

private class PickerGroup(val id: String, val name: String, val songs: List<Song>, val add: () -> Unit)

private fun playlistGroups(
    library: Library,
    available: List<Song>,
    selectedPlaylists: List<String>,
    onAdd: (List<String>) -> Unit,
    onAddPlaylist: ((String) -> Unit)?,
    term: String,
): List<PickerGroup> {
    val byId = available.associateBy { it.id }
    return library.playlists
        .filterNot { it.id in selectedPlaylists }
        .sortedBy { searchable(it.name) }
        .mapNotNull { playlist: Playlist ->
            val songs = playlist.songIds.distinct().mapNotNull(byId::get)
            val playlistMatches = matchesQuery(term, playlist.name)
            val matchedSongs = if (playlistMatches) songs else songs.filter { matchesQuery(term, it.title, it.artist) }
            // Sem músicas novas, o setlist só interessa se puder entrar inteiro
            if (matchedSongs.isEmpty() && (onAddPlaylist == null || !playlistMatches)) return@mapNotNull null
            PickerGroup(playlist.id, playlist.name, matchedSongs) {
                if (onAddPlaylist != null) onAddPlaylist(playlist.id) else onAdd(matchedSongs.map { it.id })
            }
        }
}

private fun LazyListScope.emptyRow() {
    item { Text("Nada para adicionar.", Modifier.padding(16.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
}

private fun LazyListScope.songRows(
    songs: List<Song>,
    indent: Boolean = false,
    highlightQuery: String = "",
    onAdd: (String) -> Unit,
) {
    itemsIndexed(songs) { _, song ->
        CompactRow(
            title = song.title,
            subtitle = listOf(song.artist, song.key).filter { it.isNotBlank() }.joinToString(" · "),
            modifier = Modifier.clickable { onAdd(song.id) }.padding(start = if (indent) 16.dp else 0.dp),
            highlightQuery = highlightQuery,
            leading = {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(AppIcons.Note, contentDescription = null, Modifier.padding(8.dp).size(20.dp))
                }
            },
            trailing = { AddButton(song.title) { onAdd(song.id) } },
        )
        HorizontalDivider(Modifier.padding(start = if (indent) 80.dp else 64.dp, end = 16.dp))
    }
}

@Composable
private fun AddButton(name: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(AppIcons.Plus, contentDescription = "Adicionar $name") }
}

@Composable
private fun RemovableRow(title: String, subtitle: String, onRemove: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            IconButton(onClick = onRemove) { Icon(AppIcons.Close, contentDescription = "Remover $title", Modifier.size(20.dp)) }
        },
    )
}
