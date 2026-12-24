package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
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
    draft: List<String> = emptyList(),
) {
    val initialIds = playlist?.let { library.songsOf(it).map { song -> song.id } }.orEmpty()
    var name by rememberSaveable { mutableStateOf(playlist?.name.orEmpty()) }
    var ids by rememberSaveable { mutableStateOf(if (playlist == null) draft else initialIds) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var beforePicking by rememberSaveable { mutableStateOf(listOf<String>()) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val changed = name != playlist?.name.orEmpty() || ids != initialIds
    val close = { if (changed) confirmDiscard = true else onClose() }
    BackHandler(enabled = !picking, onBack = close)

    if (picking) {
        SongPicker(
            title = "Adicionar músicas",
            library = library,
            selected = ids,
            onAdd = { ids = (ids + it).distinct() },
            onRemove = { id -> ids = ids - id },
            onBack = { picking = false },
            confirmLabel = "Concluir",
            onConfirm = { picking = false },
            cancelLabel = "Cancelar",
            onCancel = {
                ids = beforePicking
                picking = false
            },
        )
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
            Button(
                onClick = {
                    beforePicking = ids
                    picking = true
                },
                Modifier.padding(16.dp),
            ) { Text("+ Adicionar músicas") }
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
