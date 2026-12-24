package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.onrender.cifras_app2.twa.data.Library
import com.onrender.cifras_app2.twa.data.Playlist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistEditorScreen(
    playlist: Playlist?,
    library: Library,
    onClose: () -> Unit,
    onSave: (String, List<String>) -> Unit,
    onDelete: () -> Unit,
) {
    val initialIds = playlist?.let { library.songsOf(it).map { song -> song.id } }.orEmpty()
    var name by rememberSaveable { mutableStateOf(playlist?.name.orEmpty()) }
    var ids by rememberSaveable { mutableStateOf(initialIds) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val changed = name != playlist?.name.orEmpty() || ids != initialIds
    val close = { if (changed) confirmDiscard = true else onClose() }
    BackHandler(onBack = { if (picking) picking = false else close() })

    if (picking) {
        Scaffold(
            modifier = Modifier.imePadding(),
            topBar = {
                TopAppBar(
                    title = { Text("Adicionar músicas") },
                    actions = { TextButton(onClick = { picking = false }) { Text("Concluir") } },
                )
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text("Buscar música ou artista") },
                    singleLine = true,
                )
                val term = searchable(query.trim())
                val songs = library.songs
                    .filter { term in searchable("${it.title} ${it.artist}") }
                    .sortedBy { searchable(it.title) }
                if (songs.isEmpty()) Text("Nenhuma música encontrada.", Modifier.padding(16.dp))
                LazyColumn(Modifier.fillMaxSize()) {
                    items(songs) { song ->
                        val selected = song.id in ids
                        val toggle = { ids = if (selected) ids.filterNot { it == song.id } else ids + song.id }
                        ListItem(
                            headlineContent = { Text(song.title) },
                            supportingContent = { Text(song.artist) },
                            trailingContent = { Checkbox(checked = selected, onCheckedChange = { toggle() }) },
                            modifier = Modifier.clickable(onClick = toggle),
                        )
                    }
                }
            }
        }
        return
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (playlist == null) "Novo setlist" else "Editar setlist") },
                navigationIcon = { TextButton(onClick = close) { Text("Voltar") } },
                actions = {
                    if (playlist != null) TextButton(onClick = { confirmDelete = true }) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                },
            )
        },
        bottomBar = { SaveBar("Salvar setlist", name.isNotBlank(), close) { onSave(name, ids) } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome do setlist") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Button(onClick = { picking = true }, Modifier.padding(16.dp)) { Text("+ Adicionar músicas") }
            fun move(from: Int, to: Int) {
                ids = ids.toMutableList().apply { add(to, removeAt(from)) }
            }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(ids) { index, id ->
                    val song = library.song(id) ?: return@itemsIndexed
                    ListItem(
                        headlineContent = { Text("${index + 1}. ${song.title}") },
                        supportingContent = { Text(song.artist) },
                        trailingContent = {
                            Row {
                                TextButton(onClick = { move(index, index - 1) }, enabled = index > 0) { Text("↑") }
                                TextButton(onClick = { move(index, index + 1) }, enabled = index < ids.lastIndex) { Text("↓") }
                                TextButton(onClick = { ids = ids.filterIndexed { i, _ -> i != index } }) { Text("✕") }
                            }
                        },
                    )
                }
            }
        }
    }

    if (confirmDiscard) {
        ConfirmDialog("Descartar alterações?", "As mudanças no setlist não serão salvas.", "Descartar", onClose) {
            confirmDiscard = false
        }
    }
    if (confirmDelete) {
        ConfirmDialog("Excluir setlist", "As músicas continuam na biblioteca.", "Excluir", onDelete) {
            confirmDelete = false
        }
    }
}
