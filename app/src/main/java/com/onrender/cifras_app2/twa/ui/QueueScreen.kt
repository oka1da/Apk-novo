package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onrender.cifras_app2.twa.data.Library

/** Fila rápida: monta pelo menu de adição e mostra a sequência em "Ver fila". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QueueScreen(
    library: Library,
    onChange: ((Library) -> Library) -> Unit,
    onPlay: (Int) -> Unit,
    onCreatePlaylist: (List<String>) -> Unit,
    onBack: () -> Unit,
) {
    var viewing by rememberSaveable { mutableStateOf(false) }
    val songs = library.songsByIds(library.quickQueue)
    val clear = { onChange { it.copy(quickQueue = emptyList()) } }

    if (!viewing) {
        SongPicker(
            title = "Montar fila",
            library = library,
            selected = library.quickQueue,
            onAdd = { ids -> onChange { it.enqueue(ids) } },
            onRemove = { id -> onChange { it.dequeue(id) } },
            onBack = onBack,
            confirmLabel = "▶ Tocar",
            onConfirm = { onPlay(0) },
            cancelLabel = "Limpar",
            onCancel = clear,
            viewLabel = "Ver fila",
            onViewSelected = { viewing = true },
        )
        return
    }

    BackHandler { viewing = false }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fila rápida (${songs.size})") },
                navigationIcon = {
                    IconButton(onClick = { viewing = false }) { Icon(AppIcons.Back, contentDescription = "Voltar") }
                },
                actions = {
                    IconButton(onClick = { viewing = false }) { Icon(AppIcons.Plus, contentDescription = "Adicionar músicas") }
                },
            )
        },
        bottomBar = {
            if (songs.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically,
                ) {
                    TextButton(onClick = clear) { Text("Limpar") }
                    TextButton(onClick = { onCreatePlaylist(songs.map { it.id }) }) { Text("Criar setlist") }
                    Button(onClick = { onPlay(0) }) { Text("Tocar fila") }
                }
            }
        },
    ) { padding ->
        if (songs.isEmpty()) {
            Text(
                "Nenhuma música na fila ainda. Toque em + para montar sua fila.",
                Modifier.padding(padding).padding(24.dp),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                ListItem(
                    headlineContent = { Text("${index + 1}. ${song.title}") },
                    supportingContent = { Text(song.artist) },
                    modifier = Modifier.clickable { onPlay(index) },
                    trailingContent = {
                        Row {
                            TextButton(onClick = { onChange { it.moveInQueue(song.id, -1) } }, enabled = index > 0) { Text("↑") }
                            TextButton(
                                onClick = { onChange { it.moveInQueue(song.id, 1) } },
                                enabled = index < songs.lastIndex,
                            ) { Text("↓") }
                            TextButton(onClick = { onChange { it.dequeue(song.id) } }) { Text("✕") }
                        }
                    },
                )
            }
        }
    }
}
