package com.oka1da.songsuite.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oka1da.songsuite.data.Chords
import com.oka1da.songsuite.data.Song

private fun highlightChords(content: String, lyricColor: Color): AnnotatedString = buildAnnotatedString {
    content.split('\n').forEachIndexed { index, line ->
        if (index > 0) append('\n')
        if (Chords.isChordLine(line)) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(line) }
        } else {
            withStyle(SpanStyle(color = lyricColor)) { append(line) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    song: Song,
    favorite: Boolean,
    next: Song?,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
    fontSize: Int, speed: Int, onFontSize: (Int) -> Unit, onSpeed: (Int) -> Unit, onTranspose: (Int) -> Unit,
) {
    val semitones = song.json.optInt("readerTranspose")
    var playing by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val density = LocalDensity.current.density
    val view = LocalView.current

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(playing, speed) {
        if (!playing) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (scroll.value < scroll.maxValue) {
            val now = withFrameNanos { it }
            // dispatchRawDelta não cancela a rolagem quando o usuário toca na tela
            scroll.dispatchRawDelta(speed * 8f * density * (now - last) / 1_000_000_000f)
            last = now
        }
        playing = false
    }

    val lyricColor = MaterialTheme.colorScheme.onSurfaceVariant
    val text = remember(song, semitones, lyricColor) {
        highlightChords(Chords.transpose(song.content, semitones, song.key), lyricColor)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Voltar") } },
                actions = {
                    TextButton(onClick = onToggleFavorite) { Text(if (favorite) "★" else "☆", fontSize = 22.sp) }
                    TextButton(onClick = onEdit) { Text("Editar") }
                },
            )
        },
        bottomBar = {
            BottomAppBar {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    TextButton(onClick = { onTranspose((semitones - 1) % 12) }) { Text("Tom −") }
                    TextButton(onClick = { onTranspose((semitones + 1) % 12) }) { Text("Tom +") }
                    TextButton(onClick = { playing = !playing }) { Text(if (playing) "Pausar" else "Rolar") }
                    TextButton(onClick = { onSpeed(speed % 10 + 1) }) { Text("Vel. $speed") }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(scroll).padding(16.dp)) {
            val info = listOfNotNull(
                song.artist.ifBlank { null },
                song.key.ifBlank { null }?.let { "Tom: ${Chords.transposeKey(it, semitones)}" },
                if (song.capo > 0) "Capo: ${song.capo}" else null,
                if (song.bpm > 0) "BPM: ${song.bpm}" else null,
                if (song.tuning.isNotEmpty()) tuningLabel(song.tuning) else null,
            ).joinToString("  •  ")
            Text(info, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (song.notes.isNotBlank()) Text(song.notes, Modifier.padding(top = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onFontSize((fontSize - 1).coerceAtLeast(10)) }) { Text("A−") }
                TextButton(onClick = { onFontSize((fontSize + 1).coerceAtMost(30)) }) { Text("A+") }
            }
            Text(
                text = text,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                fontFamily = FontFamily.Monospace,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.5f).sp,
                softWrap = false,
            )
            if (next != null) {
                OutlinedButton(onClick = onNext, Modifier.fillMaxWidth().padding(top = 24.dp)) {
                    Text("Próxima: ${next.title}")
                }
            }
        }
    }
}
