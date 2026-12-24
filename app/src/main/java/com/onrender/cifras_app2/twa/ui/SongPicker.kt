package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onrender.cifras_app2.twa.data.Library
import com.onrender.cifras_app2.twa.data.Playlist
import com.onrender.cifras_app2.twa.data.Song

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
    var source by rememberSaveable { mutableStateOf(SOURCES.first()) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(SongSort.Title) }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    var viewing by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    BackHandler { if (viewing) viewing = false else onBack() }

    val chosen = selected.toSet()
    val available = library.songs
        .filterNot { it.id in chosen }
        .sortedBy { searchable(sort.field(it)) }
    val count = library.songsByIds(selected).size + library.playlists.count { it.id in selectedPlaylists }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (viewing) "Adicionadas" else title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = { if (viewing) viewing = false else onBack() }) {
                        Icon(AppIcons.Back, contentDescription = "Voltar")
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
                        TextButton(onClick = { onViewSelected?.invoke() ?: run { viewing = !viewing } }) {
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
                LazyColumn(Modifier.fillMaxSize()) {
                    items(library.playlists.filter { it.id in selectedPlaylists }) { playlist ->
                        RemovableRow(playlist.name, songCount(library.songsOf(playlist).size)) { onRemovePlaylist(playlist.id) }
                    }
                    items(library.songsByIds(selected)) { song ->
                        RemovableRow(song.title, song.artist) { onRemove(song.id) }
                    }
                }
                return@Column
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SOURCES) { name ->
                    FilterChip(selected = source == name, onClick = { source = name }, label = { Text(name) }, shape = CircleShape)
                }
            }
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PillSearch(query, { query = it }, Modifier.weight(1f))
                Box {
                    IconButton(onClick = { sortMenu = true }) { Icon(AppIcons.Sort, contentDescription = "Ordenar") }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        SongSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label, fontWeight = if (sort == option) FontWeight.Bold else null) },
                                onClick = {
                                    sort = option
                                    sortMenu = false
                                },
                            )
                        }
                    }
                }
            }

            val term = searchable(query.trim())
            fun matches(song: Song) = term in searchable("${song.title} ${song.artist}")

            LazyColumn(Modifier.fillMaxSize()) {
                when (source) {
                    "Todas", "Favoritas" -> {
                        val favorites = library.favorites.toSet()
                        val songs = available.filter { matches(it) && (source == "Todas" || it.id in favorites) }
                        if (songs.isEmpty()) emptyRow()
                        songRows(songs) { onAdd(listOf(it)) }
                    }
                    else -> {
                        val groups = if (source == "Setlists") {
                            playlistGroups(library, available, selectedPlaylists, onAdd, onAddPlaylist, term)
                        } else {
                            available.filter { term in searchable("${it.title} ${it.artist} ${groupLabel(source, it)}") }
                                .groupBy { groupLabel(source, it) }
                                .toSortedMap(compareBy<String> { searchable(it) }.thenBy { it })
                                .map { (name, songs) -> PickerGroup(name, name, songs) { onAdd(songs.map { it.id }) } }
                        }
                        if (groups.isEmpty()) emptyRow()
                        groups.forEach { group ->
                            val id = "$source:${group.id}"
                            val open = term.isNotEmpty() || id in expanded
                            item(key = id) {
                                ListItem(
                                    headlineContent = { Text(group.name, fontWeight = FontWeight.SemiBold) },
                                    supportingContent = { Text("${songCount(group.songs.size)}  ${if (open) "▲" else "▼"}") },
                                    trailingContent = { AddButton(group.name, group.add) },
                                    modifier = Modifier.clickable { expanded = if (id in expanded) expanded - id else expanded + id },
                                )
                                HorizontalDivider()
                            }
                            if (open) songRows(group.songs, indent = true) { onAdd(listOf(it)) }
                        }
                    }
                }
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
                .filter { term in searchable("${it.title} ${it.artist} ${playlist.name}") }
            // Sem músicas novas, o setlist só interessa se puder entrar inteiro
            if (songs.isEmpty() && (onAddPlaylist == null || term !in searchable(playlist.name))) return@mapNotNull null
            PickerGroup(playlist.id, playlist.name, songs) {
                if (onAddPlaylist != null) onAddPlaylist(playlist.id) else onAdd(songs.map { it.id })
            }
        }
}

private fun LazyListScope.emptyRow() {
    item { Text("Nada para adicionar.", Modifier.padding(16.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
}

private fun LazyListScope.songRows(songs: List<Song>, indent: Boolean = false, onAdd: (String) -> Unit) {
    itemsIndexed(songs) { _, song ->
        ListItem(
            leadingContent = {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(AppIcons.Note, contentDescription = null, Modifier.padding(8.dp).size(20.dp))
                }
            },
            headlineContent = { Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Text(
                    listOf(song.artist, song.key).filter { it.isNotBlank() }.joinToString(" · "),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = { AddButton(song.title) { onAdd(song.id) } },
            modifier = Modifier.clickable { onAdd(song.id) }.padding(start = if (indent) 16.dp else 0.dp),
        )
        HorizontalDivider(Modifier.padding(start = 72.dp, end = 16.dp))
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
