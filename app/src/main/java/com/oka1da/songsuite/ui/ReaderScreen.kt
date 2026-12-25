package com.oka1da.songsuite.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import coil.compose.AsyncImage
import com.oka1da.songsuite.data.Chords
import com.oka1da.songsuite.data.Song

private val READER_KEY_BLUE = Color(0xFF38BDF8)

private data class SongSection(val label: String?, val body: String)

private val BRACKET_SECTION = Regex("""^\[([^\]]+)]\s*$""")
private val COLON_SECTION = Regex(
    """^(intro|introdução|introducao|solo|refrão|refrao|ponte|final|base|riff|parte\s*\d*|primeira\s+parte|segunda\s+parte|terceira\s+parte|pré-refrão|pre-refrao|verso|estrofe|passagem|interlúdio|interludio|coda|outro)\s*:\s*(.*)$""",
    RegexOption.IGNORE_CASE,
)

private fun splitSections(content: String): List<SongSection> {
    val lines = content.split('\n')
    val result = mutableListOf<SongSection>()
    var currentLabel: String? = null
    val buffer = mutableListOf<String>()

    fun flush() {
        val text = buffer.joinToString("\n").trim('\n')
        if (text.isNotBlank()) result += SongSection(currentLabel, text)
        buffer.clear()
    }

    for (raw in lines) {
        val trimmed = raw.trim()
        val bracket = BRACKET_SECTION.matchEntire(trimmed)
        if (bracket != null) {
            flush()
            currentLabel = bracket.groupValues[1].trim()
            continue
        }
        val colon = COLON_SECTION.matchEntire(trimmed)
        if (colon != null) {
            flush()
            currentLabel = colon.groupValues[1].trim()
            val rest = colon.groupValues[2].trimEnd()
            if (rest.isNotEmpty()) buffer += rest
            continue
        }
        if (trimmed.isEmpty() && currentLabel != null && buffer.isNotEmpty()) {
            flush()
            currentLabel = null
            continue
        }
        buffer += raw
    }
    flush()
    return result
}

private fun highlightChords(content: String, lyricColor: Color): AnnotatedString = buildAnnotatedString {
    content.split('\n').forEachIndexed { index, line ->
        if (index > 0) append('\n')
        if (Chords.isChordLine(line)) {
            withStyle(SpanStyle(color = HIGHLIGHT_ORANGE, fontWeight = FontWeight.Bold)) { append(line) }
        } else {
            withStyle(SpanStyle(color = lyricColor)) { append(line) }
        }
    }
}

/** Diagramas básicos de violão (-1 = abafada, 0 = solta, 1..12 = casa). */
private val CHORD_SHAPES = mapOf(
    "C" to intArrayOf(-1, 3, 2, 0, 1, 0),
    "Cm" to intArrayOf(-1, 3, 5, 5, 4, 3),
    "C7" to intArrayOf(-1, 3, 2, 3, 1, 0),
    "Cmaj7" to intArrayOf(-1, 3, 2, 0, 0, 0),
    "C7M" to intArrayOf(-1, 3, 2, 0, 0, 0),
    "C9" to intArrayOf(-1, 3, 2, 0, 3, 0),
    "C6" to intArrayOf(-1, 3, 2, 2, 1, 0),
    "D" to intArrayOf(-1, -1, 0, 2, 3, 2),
    "Dm" to intArrayOf(-1, -1, 0, 2, 3, 1),
    "D7" to intArrayOf(-1, -1, 0, 2, 1, 2),
    "Dm7" to intArrayOf(-1, -1, 0, 2, 1, 1),
    "Dmaj7" to intArrayOf(-1, -1, 0, 2, 2, 2),
    "D9" to intArrayOf(-1, -1, 0, 2, 3, 0),
    "E" to intArrayOf(0, 2, 2, 1, 0, 0),
    "Em" to intArrayOf(0, 2, 2, 0, 0, 0),
    "Em7" to intArrayOf(0, 2, 0, 0, 0, 0),
    "Em7M" to intArrayOf(0, 2, 1, 0, 0, 0),
    "E7" to intArrayOf(0, 2, 0, 1, 0, 0),
    "F" to intArrayOf(1, 3, 3, 2, 1, 1),
    "Fm" to intArrayOf(1, 3, 3, 1, 1, 1),
    "F7" to intArrayOf(1, 3, 1, 2, 1, 1),
    "Fmaj7" to intArrayOf(-1, -1, 3, 2, 1, 0),
    "F7M" to intArrayOf(-1, -1, 3, 2, 1, 0),
    "G" to intArrayOf(3, 2, 0, 0, 0, 3),
    "G4" to intArrayOf(3, 2, 0, 0, 1, 3),
    "G5+" to intArrayOf(3, 2, 1, 0, 0, 3),
    "G6" to intArrayOf(3, 2, 0, 0, 0, 0),
    "G7" to intArrayOf(3, 2, 0, 0, 0, 1),
    "G9" to intArrayOf(3, 2, 0, 2, 0, 3),
    "Gm" to intArrayOf(3, 5, 5, 3, 3, 3),
    "A" to intArrayOf(-1, 0, 2, 2, 2, 0),
    "Am" to intArrayOf(-1, 0, 2, 2, 1, 0),
    "Am7" to intArrayOf(-1, 0, 2, 0, 1, 0),
    "A7" to intArrayOf(-1, 0, 2, 0, 2, 0),
    "Amaj7" to intArrayOf(-1, 0, 2, 1, 2, 0),
    "A9" to intArrayOf(-1, 0, 2, 2, 0, 0),
    "B" to intArrayOf(-1, 2, 4, 4, 4, 2),
    "Bm" to intArrayOf(-1, 2, 4, 4, 3, 2),
    "B7" to intArrayOf(-1, 2, 1, 2, 0, 2),
    "Bb" to intArrayOf(-1, 1, 3, 3, 3, 1),
    "Eb" to intArrayOf(-1, -1, 1, 3, 4, 3),
    "Ab" to intArrayOf(4, 6, 6, 5, 4, 4),
    "F#m" to intArrayOf(2, 4, 4, 2, 2, 2),
    "C#m" to intArrayOf(-1, 4, 6, 6, 5, 4),
    "G#m" to intArrayOf(4, 6, 6, 4, 4, 4),
)

@Composable
private fun ChordDiagram(chord: String) {
    val baseChord = chord.substringBefore("/")
    val frets = CHORD_SHAPES[baseChord] ?: CHORD_SHAPES[baseChord.take(2)] ?: CHORD_SHAPES[baseChord.take(1)]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(64.dp),
    ) {
        Text(
            chord,
            color = HIGHLIGHT_ORANGE,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        if (frets != null) {
            val positive = frets.filter { it > 0 }
            val minFret = positive.minOrNull() ?: 1
            val maxFret = positive.maxOrNull() ?: 1
            val startFret = if (maxFret > 4) minFret else 1
            val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            val dotColor = MaterialTheme.colorScheme.onSurface
            Canvas(Modifier.size(width = 48.dp, height = 56.dp)) {
                val topPad = 10.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val hPad = 4.dp.toPx()
                val gridW = size.width - hPad * 2
                val gridH = size.height - topPad - bottomPad
                val colStep = gridW / 5f
                val rowStep = gridH / 4f

                // Cordas verticais
                for (s in 0..5) {
                    val x = hPad + s * colStep
                    drawLine(lineColor, Offset(x, topPad), Offset(x, topPad + gridH), strokeWidth = 1.dp.toPx())
                }
                // Trastes horizontais
                for (f in 0..4) {
                    val y = topPad + f * rowStep
                    val stroke = if (f == 0 && startFret == 1) 2.5.dp.toPx() else 1.dp.toPx()
                    drawLine(lineColor, Offset(hPad, y), Offset(hPad + gridW, y), strokeWidth = stroke)
                }
                // Marcadores e dedos
                for (s in 0..5) {
                    val x = hPad + s * colStep
                    val fret = frets[s]
                    if (fret == -1) {
                        val r = 2.2.dp.toPx()
                        val cy = topPad - 5.dp.toPx()
                        drawLine(lineColor, Offset(x - r, cy - r), Offset(x + r, cy + r), strokeWidth = 1.2.dp.toPx())
                        drawLine(lineColor, Offset(x - r, cy + r), Offset(x + r, cy - r), strokeWidth = 1.2.dp.toPx())
                    } else if (fret == 0) {
                        drawCircle(
                            lineColor,
                            radius = 2.5.dp.toPx(),
                            center = Offset(x, topPad - 5.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx()),
                        )
                    } else {
                        val rel = fret - startFret + 1
                        if (rel in 1..4) {
                            val cy = topPad + (rel - 0.5f) * rowStep
                            drawCircle(dotColor, radius = 3.8.dp.toPx(), center = Offset(x, cy))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewAudioCard(coverUrl: String, previewUrl: String) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(previewUrl) {
        onDispose {
            player.value?.runCatching {
                if (isPlaying) stop()
                release()
            }
            player.value = null
            playing = false
            loading = false
        }
    }

    fun toggle() {
        if (previewUrl.isBlank()) {
            Toast.makeText(context, "Prévia de áudio indisponível para esta música.", Toast.LENGTH_SHORT).show()
            return
        }
        val active = player.value
        if (active != null) {
            if (active.isPlaying) {
                active.pause()
                playing = false
            } else {
                active.start()
                playing = true
            }
            return
        }
        loading = true
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            setOnPreparedListener {
                loading = false
                it.start()
                playing = true
            }
            setOnCompletionListener {
                playing = false
            }
            setOnErrorListener { _, _, _ ->
                loading = false
                playing = false
                Toast.makeText(context, "Não foi possível tocar a prévia.", Toast.LENGTH_SHORT).show()
                true
            }
            runCatching {
                setDataSource(previewUrl)
                prepareAsync()
            }.onFailure {
                loading = false
                Toast.makeText(context, "Não foi possível tocar a prévia.", Toast.LENGTH_SHORT).show()
            }
        }
        player.value = mp
    }

    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .size(width = 92.dp, height = 56.dp)
            .clip(shape)
            .clickable(onClick = ::toggle),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = "Capa da música",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            if (playing) AppIcons.Pause else AppIcons.Play,
                            contentDescription = if (playing) "Pausar prévia" else "Ouvir prévia",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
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
    fontSize: Int,
    speed: Int,
    onFontSize: (Int) -> Unit,
    onSpeed: (Int) -> Unit,
    onTranspose: (Int) -> Unit,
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

    val transposedContent = remember(song.content, semitones, song.key) {
        Chords.transpose(song.content, semitones, song.key)
    }
    val chords = remember(transposedContent) { Chords.extractChords(transposedContent) }
    val sections = remember(transposedContent) { splitSections(transposedContent) }
    val lyricColor = MaterialTheme.colorScheme.onSurface
    val displayKey = remember(song.key, semitones) {
        song.key.ifBlank { "C" }.let { Chords.transposeKey(it, semitones) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Música", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = "Voltar") }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            AppIcons.Star,
                            contentDescription = if (favorite) "Remover dos favoritos" else "Favoritar",
                            tint = if (favorite) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(AppIcons.Edit, contentDescription = "Editar cifra", modifier = Modifier.size(20.dp))
                    }
                },
            )
        },
        bottomBar = {
            BottomAppBar {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { onTranspose((semitones - 1) % 12) }) { Text("Tom −") }
                    TextButton(onClick = { onTranspose((semitones + 1) % 12) }) { Text("Tom +") }
                    TextButton(onClick = { playing = !playing }) { Text(if (playing) "Pausar" else "Rolar") }
                    TextButton(onClick = { onSpeed(speed % 10 + 1) }) { Text("Vel. $speed") }
                    TextButton(onClick = { onFontSize((fontSize - 1).coerceAtLeast(10)) }) { Text("A−") }
                    TextButton(onClick = { onFontSize((fontSize + 1).coerceAtMost(30)) }) { Text("A+") }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (song.artist.isNotBlank()) {
                        Text(
                            song.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = HIGHLIGHT_ORANGE,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                PreviewAudioCard(
                    coverUrl = song.coverUrl.ifBlank { song.artistImageUrl },
                    previewUrl = song.previewUrl,
                )
            }

            val metaParts = listOfNotNull(
                if (song.tuning.isNotEmpty()) tuningLabel(song.tuning) else "Violão",
                if (song.capo > 0) "Capo ${song.capo}" else null,
                if (song.bpm > 0) "${song.bpm} BPM" else null,
                song.duration.ifBlank { null },
            )
            Text(
                metaParts.joinToString("  •  "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )

            if (chords.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(chords, key = { it }) { chord -> ChordDiagram(chord) }
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                Text("Tom: ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    displayKey,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = READER_KEY_BLUE,
                )
            }

            if (song.notes.isNotBlank()) {
                Text(
                    song.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                sections.forEach { section ->
                    val highlighted = remember(section.body, lyricColor) {
                        highlightChords(section.body, lyricColor)
                    }
                    if (section.label != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(Modifier.fillMaxWidth()) {
                                Text(
                                    text = highlighted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 42.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize * 1.5f).sp,
                                    softWrap = false,
                                )
                                Box(
                                    Modifier
                                        .matchParentSize(),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Box(
                                        Modifier
                                            .width(28.dp)
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            section.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier
                                                .wrapContentWidth(unbounded = true)
                                                .graphicsLayer { rotationZ = 90f },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = highlighted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 4.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 1.5f).sp,
                            softWrap = false,
                        )
                    }
                }
            }

            if (next != null) {
                OutlinedButton(onClick = onNext, Modifier.fillMaxWidth().padding(top = 24.dp)) {
                    Text("Próxima: ${next.title}")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
