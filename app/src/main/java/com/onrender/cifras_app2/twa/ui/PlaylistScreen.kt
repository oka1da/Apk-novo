package com.onrender.cifras_app2.twa.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onrender.cifras_app2.twa.data.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    name: String,
    songs: List<Song>,
    onOpen: (Int, Song) -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Voltar") } },
                actions = { TextButton(onClick = onEdit) { Text("Editar") } },
            )
        },
    ) { padding ->
        if (songs.isEmpty()) {
            Text(
                "Setlist vazio. Toque em Editar para adicionar músicas.",
                Modifier.padding(padding).padding(24.dp),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            // Um setlist pode repetir músicas, por isso não usamos o id como chave
            itemsIndexed(songs) { index, song -> SongRow(song) { onOpen(index, song) } }
        }
    }
}
