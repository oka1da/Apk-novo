package com.oka1da.songsuite.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.oka1da.songsuite.R
import com.oka1da.songsuite.data.Chords
import com.oka1da.songsuite.data.CustomTab
import com.oka1da.songsuite.data.Playlist
import com.oka1da.songsuite.data.Song
import kotlinx.coroutines.delay

private val READER_KEY_BLUE = Color(0xFF38BDF8)

private val ReaderMonoFont = FontFamily(
    Font(R.font.roboto_mono_regular, FontWeight.Normal),
    Font(R.font.roboto_mono_bold, FontWeight.Bold),
)

private data class SongSection(val label: String?, val body: String)

private val BRACKET_SECTION = Regex("""^\[([^\]]+)]\s*(.*)$""")
private val SECTION_KEYWORDS =
    """intro|introdução|introducao|solo|refrão|refrao|ponte|final|base|riff|tab|parte\s*\d*|primeira\s+parte|segunda\s+parte|terceira\s+parte|quarta\s+parte|pré-refrão|pre-refrao|verso\s*\d*|estrofe\s*\d*|passagem|interlúdio|interludio|coda|outro|bridge|chorus|verse\s*\d*"""
private val COLON_SECTION = Regex("""^($SECTION_KEYWORDS)\s*:\s*(.*)$""", RegexOption.IGNORE_CASE)
private val BARE_SECTION = Regex("""^(?:($SECTION_KEYWORDS)|\(($SECTION_KEYWORDS)\))\s*$""", RegexOption.IGNORE_CASE)
private val KEY_META_LINE = Regex("""^(?:\[)?(?:tom(?:\s+original)?|key)\s*:.*$""", RegexOption.IGNORE_CASE)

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
        // Remove linha "Tom: ..." duplicada no topo da cifra (já exibida no cabeçalho)
        if (result.isEmpty() && currentLabel == null && buffer.isEmpty() && KEY_META_LINE.matches(trimmed)) {
            continue
        }
        val bracket = BRACKET_SECTION.matchEntire(trimmed)
        if (bracket != null) {
            flush()
            currentLabel = bracket.groupValues[1].trim()
            val rest = bracket.groupValues[2].trimEnd()
            if (rest.isNotEmpty()) buffer += rest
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
        val bare = BARE_SECTION.matchEntire(trimmed)
        if (bare != null) {
            flush()
            currentLabel = (bare.groupValues[1].ifBlank { bare.groupValues[2] }).trim()
            continue
        }
        if (trimmed.isEmpty() && buffer.isEmpty()) {
            continue
        }
        buffer += raw
    }
    flush()
    return result
}

private val INLINE_BRACKET_TAG = Regex("""\[[^\]]+]""")

private data class ChordInspectTarget(val chord: String, val occurrenceKey: String?)

private fun highlightChords(
    content: String,
    lyricColor: Color,
    lineKeyPrefix: String = "",
    onChordClick: ((String, String) -> Unit)? = null,
): AnnotatedString = buildAnnotatedString {
    content.split('\n').forEachIndexed { index, line ->
        if (index > 0) append('\n')
        val isChord = Chords.isChordLine(line)
        val baseStyle = if (isChord) {
            SpanStyle(color = HIGHLIGHT_ORANGE, fontWeight = FontWeight.Bold)
        } else {
            SpanStyle(color = lyricColor)
        }
        if (isChord && onChordClick != null) {
            var cursor = 0
            for (m in TOKEN_REGEX_READER.findAll(line)) {
                if (m.range.first > cursor) {
                    withStyle(baseStyle) { append(line.substring(cursor, m.range.first)) }
                }
                val token = m.value
                when {
                    INLINE_BRACKET_TAG.matches(token) -> {
                        withStyle(SpanStyle(color = READER_KEY_BLUE, fontWeight = FontWeight.Bold)) { append(token) }
                    }
                    Chords.isChord(token) -> {
                        val occKey = "$lineKeyPrefix:$index:${m.range.first}"
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "chord:$occKey",
                                styles = TextLinkStyles(style = baseStyle),
                            ) { onChordClick(token, occKey) },
                        ) { append(token) }
                    }
                    else -> withStyle(baseStyle) { append(token) }
                }
                cursor = m.range.last + 1
            }
            if (cursor < line.length) {
                withStyle(baseStyle) { append(line.substring(cursor)) }
            }
        } else {
            val matches = INLINE_BRACKET_TAG.findAll(line).toList()
            if (matches.isEmpty()) {
                withStyle(baseStyle) { append(line) }
            } else {
                var cursor = 0
                for (m in matches) {
                    if (m.range.first > cursor) {
                        withStyle(baseStyle) { append(line.substring(cursor, m.range.first)) }
                    }
                    withStyle(SpanStyle(color = READER_KEY_BLUE, fontWeight = FontWeight.Bold)) {
                        append(m.value)
                    }
                    cursor = m.range.last + 1
                }
                if (cursor < line.length) {
                    withStyle(baseStyle) { append(line.substring(cursor)) }
                }
            }
        }
    }
}

/** Quebra pares (linha de acordes + linha de letra) juntos no limite de colunas, mantendo cada acorde sobre a sílaba exata. */
private fun wrapSectionLines(lines: List<String>, maxCols: Int): List<String> {
    if (maxCols < 12) return lines
    val out = mutableListOf<String>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val next = lines.getOrNull(i + 1)
        val isPair = Chords.isChordLine(line) && next != null && next.isNotBlank() && !Chords.isChordLine(next)
        if (isPair) {
            var remChord = line
            var remLyric = next ?: ""
            while (remChord.length > maxCols || remLyric.length > maxCols) {
                // Escolhe ponto de quebra em espaço da letra, evitando cortar acorde no meio
                var split = maxCols.coerceAtMost(maxOf(remChord.length, remLyric.length))
                if (remLyric.length > maxCols) {
                    val spaceIdx = remLyric.lastIndexOf(' ', maxCols)
                    if (spaceIdx > maxCols / 3) split = spaceIdx + 1
                }
                // Se cair no meio de um acorde na linha de acordes, recua até o espaço anterior ao acorde
                if (split < remChord.length && remChord[split] != ' ' && (split > 0 && remChord[split - 1] != ' ')) {
                    val chordSpace = remChord.lastIndexOf(' ', split - 1)
                    if (chordSpace > 0) split = chordSpace + 1
                }
                val cPart = if (split <= remChord.length) remChord.substring(0, split).trimEnd() else remChord.trimEnd()
                val lPart = if (split <= remLyric.length) remLyric.substring(0, split).trimEnd() else remLyric.trimEnd()
                if (cPart.isNotEmpty()) out += cPart
                out += lPart
                remChord = if (split < remChord.length) remChord.substring(split) else ""
                remLyric = if (split < remLyric.length) remLyric.substring(split) else ""
                // Remove espaços iniciais comuns para o trecho seguinte começar alinhado à esquerda
                val leadC = remChord.indexOfFirst { it != ' ' }.let { if (it < 0) remChord.length else it }
                val leadL = remLyric.indexOfFirst { it != ' ' }.let { if (it < 0) remLyric.length else it }
                val commonLead = minOf(leadC, leadL)
                if (commonLead > 0) {
                    if (remChord.length >= commonLead) remChord = remChord.substring(commonLead)
                    if (remLyric.length >= commonLead) remLyric = remLyric.substring(commonLead)
                }
                if (remChord.isBlank() && remLyric.isBlank()) break
            }
            if (remChord.isNotBlank()) out += remChord.trimEnd()
            if (remLyric.isNotBlank()) out += remLyric.trimEnd()
            i += 2
        } else {
            out += line
            i += 1
        }
    }
    return out
}

@Composable
private fun SectionBodyText(
    body: String,
    sectionIndex: Int,
    lyricColor: Color,
    fontSize: Int,
    onChordClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val charWidthPx = remember(fontSize) {
        val style = TextStyle(fontFamily = ReaderMonoFont, fontSize = fontSize.sp, letterSpacing = 0.sp)
        textMeasurer.measure("MMMMMMMMMM", style).size.width / 10f
    }
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxCols = (maxWidthPx / charWidthPx.coerceAtLeast(1f)).toInt().coerceAtLeast(16)
        val rawLines = remember(body) { body.split('\n') }
        val bodyLines = remember(rawLines, maxCols) { wrapSectionLines(rawLines, maxCols) }
        Column(Modifier.fillMaxWidth()) {
            bodyLines.forEachIndexed { idx, line ->
                val isChord = Chords.isChordLine(line)
                if (idx > 0 && isChord) {
                    val prev = bodyLines[idx - 1]
                    if (prev.isNotBlank() && !Chords.isChordLine(prev)) {
                        Spacer(Modifier.height(10.dp))
                    }
                }
                val nextLine = bodyLines.getOrNull(idx + 1)
                val isStandaloneChordLine = isChord && (nextLine == null || nextLine.isBlank() || Chords.isChordLine(nextLine))
                val displayLine = if (isStandaloneChordLine) {
                    line.replace(Regex("""(?<=\S) (?=\S)"""), "   ")
                } else {
                    line
                }
                val highlighted = remember(displayLine, lyricColor, sectionIndex, idx, onChordClick) {
                    highlightChords(displayLine, lyricColor, "$sectionIndex:$idx", onChordClick)
                }
                Text(
                    text = highlighted,
                    modifier = Modifier.fillMaxWidth(),
                    fontFamily = ReaderMonoFont,
                    fontSize = fontSize.sp,
                    letterSpacing = 0.sp,
                    lineHeight = if (isChord) (fontSize * 1.15f).sp else (fontSize * 1.35f).sp,
                )
            }
        }
    }
}

private enum class ReaderDockPopup { Key, Capo }

private enum class VisualVisibilityMode(val shortLabel: String, val menuLabel: String, val hidden: Boolean) {
    Visible("Visível", "Mostrar normalmente", false),
    HideThis("Nesta", "Ocultar nesta música", true),
    HideAll("Todas", "Ocultar em todas", true),
}

private enum class ReaderVisualElement(
    val key: String,
    val title: String,
    val subtitle: String,
) {
    Diagrams("diagrams", "Diagramas no topo", "Desenhos dos acordes"),
    Sections("sections", "Seções da música", "Divisores de partes da música"),
    Duration("duration", "Duração da música", "Tempo exibido abaixo do tom"),
    IntroSolo("intro_solo", "Intro e solo", "Seções instrumentais"),
    Tabs("tabs", "Tablaturas", "Linhas de tablatura (e|---)"),
    Notes("notes", "Observações", "Anotações da cifra");

    fun icon() = when (this) {
        Diagrams -> AppIcons.Capo
        Sections -> AppIcons.Menu
        Duration -> AppIcons.Clock
        IntroSolo -> AppIcons.Note
        Tabs -> AppIcons.ListView
        Notes -> AppIcons.Info
    }
}

private val INTRO_SOLO_SECTION = Regex(
    """^(?:intro|introdução|introducao|solo|riff|interlúdio|interludio|passagem)\b.*""",
    RegexOption.IGNORE_CASE,
)
private val TAB_LINE_READER = Regex("""^\s*(?:[A-Ga-g][#b]?\s*)?(?:\|?-{2,}|\|-)|^\s*[A-Ga-g][#b]?\|[^A-G]*$""")

private enum class ReaderVersion(val label: String, val subtitle: String) {
    Principal("Principal", "Versão completa original"),
    Simplificada("Simplificada", "Acordes facilitados"),
}

private enum class ReaderInstrument(
    val label: String,
    val subtitle: String,
    val strings: Int,
    val hasDiagrams: Boolean = true,
) {
    Violao("Violão", "6 cordas · E A D G B E", 6),
    Teclado("Teclado", "Piano · Teclas", 0),
    Guitarra("Guitarra", "6 cordas · E A D G B E", 6),
    Baixo("Baixo", "4 cordas · E A D G", 4),
    Ukulele("Ukulele", "4 cordas · G C E A", 4),
    Cavaquinho("Cavaco", "4 cordas · D G B D", 4),
    ViolaCaipira("Viola Caipira", "10 cordas · Cebolão", 0, hasDiagrams = false),
    Bateria("Bateria", "Percussão · Ritmo", 0, hasDiagrams = false),
    Violino("Violino", "4 cordas · G D A E", 0, hasDiagrams = false),
    Flauta("Flauta", "Sopro · Melodia", 0, hasDiagrams = false),
    Trompete("Trompete", "Metais · Bb", 0, hasDiagrams = false),
    Clarinete("Clarinete", "Madeiras · Bb", 0, hasDiagrams = false),
    Harpa("Harpa", "Cordas dedilhadas", 0, hasDiagrams = false);

    fun icon() = when (this) {
        Violao -> AppIcons.AcousticGuitar
        Teclado -> AppIcons.Keyboard
        Guitarra -> AppIcons.ElectricGuitar
        Baixo -> AppIcons.Bass
        Ukulele -> AppIcons.Ukulele
        Cavaquinho -> AppIcons.Cavaquinho
        ViolaCaipira -> AppIcons.ViolaCaipira
        Bateria -> AppIcons.Drums
        Violino -> AppIcons.Violin
        Flauta -> AppIcons.Flute
        Trompete -> AppIcons.Trumpet
        Clarinete -> AppIcons.Clarinet
        Harpa -> AppIcons.Harp
    }
}

private val NOTE_TO_SEMITONE = mapOf(
    "C" to 0, "C#" to 1, "Db" to 1, "D" to 2, "D#" to 3, "Eb" to 3,
    "E" to 4, "F" to 5, "F#" to 6, "Gb" to 6, "G" to 7, "G#" to 8,
    "Ab" to 8, "A" to 9, "A#" to 10, "Bb" to 10, "B" to 11,
)

private val ROOT_REGEX = Regex("""^[A-G][#b]?""")
private val TOKEN_REGEX_READER = Regex("""\S+""")

private fun simplifyContent(content: String): String =
    content.split('\n').joinToString("\n") { line ->
        if (!Chords.isChordLine(line)) {
            line
        } else {
            val out = StringBuilder()
            for (m in TOKEN_REGEX_READER.findAll(line)) {
                var pad = m.range.first - out.length
                if (pad < 1 && out.isNotEmpty()) pad = 1
                repeat(pad.coerceAtLeast(0)) { out.append(' ') }
                val token = m.value
                out.append(if (Chords.isChord(token)) Chords.simplify(token.substringBefore("/")) else token)
            }
            out.toString()
        }
    }

private fun adaptChordForInstrument(token: String, instrument: ReaderInstrument): String {
    if (!Chords.isChord(token)) return token
    return when (instrument) {
        ReaderInstrument.Ukulele, ReaderInstrument.Cavaquinho -> {
            val base = token.substringBefore("/")
            val hasSeven = base.contains("7") && !base.contains("7M") && !base.contains("maj7")
            val simple = Chords.simplify(base)
            if (hasSeven && !simple.endsWith("7")) "${simple}7" else simple
        }
        ReaderInstrument.Baixo -> {
            val slashBass = token.substringAfter("/", "").let { ROOT_REGEX.find(it)?.value }
            slashBass ?: ROOT_REGEX.find(token)?.value ?: token
        }
        else -> token
    }
}

private fun adaptContentForInstrument(content: String, instrument: ReaderInstrument): String {
    if (instrument != ReaderInstrument.Ukulele &&
        instrument != ReaderInstrument.Cavaquinho &&
        instrument != ReaderInstrument.Baixo
    ) return content
    return content.split('\n').joinToString("\n") { line ->
        if (!Chords.isChordLine(line)) {
            line
        } else {
            val out = StringBuilder()
            for (m in TOKEN_REGEX_READER.findAll(line)) {
                var pad = m.range.first - out.length
                if (pad < 1 && out.isNotEmpty()) pad = 1
                repeat(pad.coerceAtLeast(0)) { out.append(' ') }
                out.append(adaptChordForInstrument(m.value, instrument))
            }
            out.toString()
        }
    }
}

/** Diagramas de violão/guitarra (6 cordas: E A D G B E; -1 = abafada, 0 = solta, 1..12 = casa). */
private val GUITAR_SHAPES = mapOf(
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

/** Diagramas de Ukulele (4 cordas: G C E A). */
private val UKULELE_SHAPES = mapOf(
    "C" to intArrayOf(0, 0, 0, 3),
    "Cm" to intArrayOf(0, 3, 3, 3),
    "C7" to intArrayOf(0, 0, 0, 1),
    "D" to intArrayOf(2, 2, 2, 0),
    "Dm" to intArrayOf(2, 2, 1, 0),
    "D7" to intArrayOf(2, 2, 2, 3),
    "E" to intArrayOf(4, 4, 4, 2),
    "Em" to intArrayOf(0, 4, 3, 2),
    "E7" to intArrayOf(1, 2, 0, 2),
    "F" to intArrayOf(2, 0, 1, 0),
    "Fm" to intArrayOf(1, 0, 1, 3),
    "F7" to intArrayOf(2, 3, 1, 0),
    "G" to intArrayOf(0, 2, 3, 2),
    "Gm" to intArrayOf(0, 2, 3, 1),
    "G7" to intArrayOf(0, 2, 1, 2),
    "A" to intArrayOf(2, 1, 0, 0),
    "Am" to intArrayOf(2, 0, 0, 0),
    "A7" to intArrayOf(0, 1, 0, 0),
    "B" to intArrayOf(4, 3, 2, 2),
    "Bm" to intArrayOf(4, 2, 2, 2),
    "B7" to intArrayOf(2, 3, 2, 2),
    "Bb" to intArrayOf(3, 2, 1, 1),
    "Eb" to intArrayOf(0, 3, 3, 1),
    "Ab" to intArrayOf(5, 3, 4, 3),
    "F#m" to intArrayOf(2, 1, 2, 0),
    "C#m" to intArrayOf(6, 4, 4, 4),
    "G#m" to intArrayOf(4, 3, 4, 2),
)

/** Diagramas de Cavaquinho (4 cordas: D G B D). */
private val CAVAQUINHO_SHAPES = mapOf(
    "C" to intArrayOf(2, 0, 1, 2),
    "Cm" to intArrayOf(1, 0, 1, 1),
    "C7" to intArrayOf(2, 3, 1, 2),
    "D" to intArrayOf(0, 2, 3, 4),
    "Dm" to intArrayOf(0, 2, 3, 3),
    "D7" to intArrayOf(0, 2, 1, 0),
    "E" to intArrayOf(2, 1, 0, 2),
    "Em" to intArrayOf(2, 0, 0, 2),
    "E7" to intArrayOf(2, 1, 3, 2),
    "F" to intArrayOf(3, 2, 1, 3),
    "Fm" to intArrayOf(3, 1, 1, 3),
    "F7" to intArrayOf(3, 2, 4, 3),
    "G" to intArrayOf(0, 0, 0, 0),
    "Gm" to intArrayOf(5, 3, 3, 5),
    "G7" to intArrayOf(0, 0, 0, 3),
    "A" to intArrayOf(2, 2, 2, 2),
    "Am" to intArrayOf(2, 2, 1, 2),
    "A7" to intArrayOf(2, 0, 2, 2),
    "B" to intArrayOf(4, 4, 4, 4),
    "Bm" to intArrayOf(4, 4, 3, 4),
    "B7" to intArrayOf(4, 2, 4, 4),
    "Bb" to intArrayOf(3, 3, 3, 3),
    "Eb" to intArrayOf(1, 3, 4, 5),
    "Ab" to intArrayOf(1, 1, 1, 1),
    "F#m" to intArrayOf(4, 2, 2, 4),
    "C#m" to intArrayOf(2, 1, 2, 2),
    "G#m" to intArrayOf(6, 4, 4, 6),
)

/** Variações (formas alternativas) de acordes no violão/guitarra para troca rápida no leitor. */
private val GUITAR_ALT_VOICINGS: Map<String, List<IntArray>> = mapOf(
    "C" to listOf(intArrayOf(-1, 3, 2, 0, 1, 0), intArrayOf(-1, 3, 5, 5, 5, 3), intArrayOf(8, 10, 10, 9, 8, 8)),
    "Cm" to listOf(intArrayOf(-1, 3, 5, 5, 4, 3), intArrayOf(8, 10, 10, 8, 8, 8)),
    "D" to listOf(intArrayOf(-1, -1, 0, 2, 3, 2), intArrayOf(-1, 5, 7, 7, 7, 5), intArrayOf(10, 12, 12, 11, 10, 10)),
    "Dm" to listOf(intArrayOf(-1, -1, 0, 2, 3, 1), intArrayOf(-1, 5, 7, 7, 6, 5)),
    "E" to listOf(intArrayOf(0, 2, 2, 1, 0, 0), intArrayOf(-1, 7, 9, 9, 9, 7)),
    "Em" to listOf(intArrayOf(0, 2, 2, 0, 0, 0), intArrayOf(-1, 7, 9, 9, 8, 7)),
    "F" to listOf(intArrayOf(1, 3, 3, 2, 1, 1), intArrayOf(-1, -1, 3, 2, 1, 1), intArrayOf(-1, 8, 10, 10, 10, 8)),
    "Fm" to listOf(intArrayOf(1, 3, 3, 1, 1, 1), intArrayOf(-1, 8, 10, 10, 9, 8)),
    "F#" to listOf(intArrayOf(2, 4, 4, 3, 2, 2), intArrayOf(-1, 9, 11, 11, 11, 9)),
    "F#m" to listOf(intArrayOf(2, 4, 4, 2, 2, 2), intArrayOf(-1, 9, 11, 11, 10, 9)),
    "G" to listOf(intArrayOf(3, 2, 0, 0, 0, 3), intArrayOf(3, 2, 0, 0, 3, 3), intArrayOf(3, 5, 5, 4, 3, 3)),
    "Gm" to listOf(intArrayOf(3, 5, 5, 3, 3, 3), intArrayOf(-1, 10, 12, 12, 11, 10)),
    "G#m" to listOf(intArrayOf(4, 6, 6, 4, 4, 4), intArrayOf(-1, 11, 13, 13, 12, 11)),
    "A" to listOf(intArrayOf(-1, 0, 2, 2, 2, 0), intArrayOf(5, 7, 7, 6, 5, 5)),
    "Am" to listOf(intArrayOf(-1, 0, 2, 2, 1, 0), intArrayOf(5, 7, 7, 5, 5, 5)),
    "Bb" to listOf(intArrayOf(-1, 1, 3, 3, 3, 1), intArrayOf(6, 8, 8, 7, 6, 6)),
    "B" to listOf(intArrayOf(-1, 2, 4, 4, 4, 2), intArrayOf(7, 9, 9, 8, 7, 7)),
    "Bm" to listOf(intArrayOf(-1, 2, 4, 4, 3, 2), intArrayOf(7, 9, 9, 7, 7, 7)),
    "C#m" to listOf(intArrayOf(-1, 4, 6, 6, 5, 4), intArrayOf(9, 11, 11, 9, 9, 9)),
    "Eb" to listOf(intArrayOf(-1, -1, 1, 3, 4, 3), intArrayOf(-1, 6, 8, 8, 8, 6)),
    "Ab" to listOf(intArrayOf(4, 6, 6, 5, 4, 4), intArrayOf(-1, 11, 13, 13, 13, 11)),
)

private fun lookupFrets(chord: String, shapes: Map<String, IntArray>): IntArray? {
    val base = chord.substringBefore("/")
    val simple = Chords.simplify(base)
    return shapes[base] ?: shapes[simple] ?: shapes[base.take(2)] ?: shapes[base.take(1)]
}

private fun lookupVoicings(chord: String, instrument: ReaderInstrument, maxCount: Int = 25): List<IntArray> {
    val base = chord.substringBefore("/")
    val simple = Chords.simplify(base)
    val seed: List<IntArray> = when (instrument) {
        ReaderInstrument.Violao, ReaderInstrument.Guitarra -> {
            GUITAR_ALT_VOICINGS[base]
                ?: GUITAR_ALT_VOICINGS[simple]
                ?: lookupFrets(chord, GUITAR_SHAPES)?.let { listOf(it) }
                ?: emptyList()
        }
        ReaderInstrument.Ukulele -> lookupFrets(chord, UKULELE_SHAPES)?.let { listOf(it) } ?: emptyList()
        ReaderInstrument.Cavaquinho -> lookupFrets(chord, CAVAQUINHO_SHAPES)?.let { listOf(it) } ?: emptyList()
        ReaderInstrument.Baixo -> {
            val open = intArrayOf(4, 9, 2, 7)
            val noteStr = chord.substringAfter("/", "").let { ROOT_REGEX.find(it)?.value }
                ?: ROOT_REGEX.find(chord)?.value
                ?: return emptyList()
            val target = NOTE_TO_SEMITONE[noteStr] ?: return emptyList()
            val out = mutableListOf<IntArray>()
            for (s in open.indices) {
                val f = Math.floorMod(target - open[s], 12)
                out += IntArray(4) { if (it == s) f else -1 }
                if (f + 12 <= 15) out += IntArray(4) { if (it == s) f + 12 else -1 }
            }
            return out.sortedBy { it.firstOrNull { v -> v >= 0 } ?: 99 }.take(maxCount)
        }
        else -> return emptyList()
    }

    val openNotes = when (instrument) {
        ReaderInstrument.Violao, ReaderInstrument.Guitarra -> intArrayOf(4, 9, 2, 7, 11, 4)
        ReaderInstrument.Ukulele -> intArrayOf(7, 0, 4, 9)
        ReaderInstrument.Cavaquinho -> intArrayOf(2, 7, 11, 2)
        else -> return seed
    }
    val required = chordPitchClasses(chord)
    if (required.isEmpty()) return seed

    val seen = LinkedHashSet<String>()
    val result = mutableListOf<IntArray>()
    seed.forEach { shape ->
        val key = shape.joinToString(",")
        if (seen.add(key)) result += shape
    }

    val nStrings = openNotes.size
    val candidates = Array(nStrings) { s ->
        buildList {
            for (f in 0..14) {
                if ((openNotes[s] + f) % 12 in required) add(f)
            }
        }
    }

    // Gera formas tocáveis ao longo do braço (janela de até 4 casas) até maxCount (25)
    for (winStart in 0..11) {
        if (result.size >= maxCount) break
        val winEnd = winStart + 3
        val perString = Array(nStrings) { s ->
            val opts = mutableListOf<Int>()
            for (f in candidates[s]) {
                if (f == 0 && winStart <= 1) opts += 0
                else if (f in winStart.coerceAtLeast(1)..winEnd) opts += f
            }
            if (nStrings == 6 && s < 2) opts += -1
            opts.distinct()
        }
        val current = IntArray(nStrings)
        fun dfs(s: Int) {
            if (result.size >= maxCount) return
            if (s == nStrings) {
                val played = current.indices.filter { current[it] >= 0 }
                if (played.size < if (nStrings == 6) 4 else 4) return
                // Evita cordas abafadas no meio das cordas tocadas
                val firstPlayed = played.first()
                if ((firstPlayed until nStrings).any { current[it] < 0 }) return
                val pitches = played.map { (openNotes[it] + current[it]) % 12 }.toSet()
                if (!pitches.containsAll(required)) return
                val key = current.joinToString(",")
                if (seen.add(key)) result += current.copyOf()
                return
            }
            for (f in perString[s]) {
                current[s] = f
                dfs(s + 1)
                if (result.size >= maxCount) return
            }
        }
        dfs(0)
    }
    return result.take(maxCount)
}

private fun playChordAudio(chord: String, instrument: ReaderInstrument, frets: IntArray?) {
    val midiNotes: List<Int> = when {
        instrument == ReaderInstrument.Teclado || frets == null -> {
            val pitches = chordPitchClasses(chord).sorted()
            pitches.map { 60 + it }
        }
        else -> {
            val openMidi = when (instrument) {
                ReaderInstrument.Violao, ReaderInstrument.Guitarra -> intArrayOf(40, 45, 50, 55, 59, 64)
                ReaderInstrument.Ukulele -> intArrayOf(67, 60, 64, 69)
                ReaderInstrument.Cavaquinho -> intArrayOf(62, 67, 71, 74)
                ReaderInstrument.Baixo -> intArrayOf(28, 33, 38, 43)
                else -> intArrayOf()
            }
            frets.indices.mapNotNull { s ->
                val f = frets[s]
                if (f >= 0 && s < openMidi.size) openMidi[s] + f else null
            }
        }
    }
    if (midiNotes.isEmpty()) return

    Thread {
        runCatching {
            val sampleRate = 44100
            val durationSec = 1.25
            val totalSamples = (sampleRate * durationSec).toInt()
            val mix = DoubleArray(totalSamples)
            val strumSamples = (sampleRate * 0.032).toInt()

            midiNotes.forEachIndexed { idx, midi ->
                val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
                val start = idx * strumSamples
                val twoPiF = 2.0 * Math.PI * freq / sampleRate
                for (i in start until totalSamples) {
                    val t = (i - start).toDouble() / sampleRate
                    val env = Math.exp(-3.2 * t) * (1.0 - Math.exp(-90.0 * t))
                    val wave = Math.sin(twoPiF * (i - start)) * 0.65 +
                        Math.sin(2.0 * twoPiF * (i - start)) * 0.25 +
                        Math.sin(3.0 * twoPiF * (i - start)) * 0.10
                    mix[i] += wave * env
                }
            }

            val maxAmp = mix.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
            val pcm = ShortArray(totalSamples) { i ->
                ((mix[i] / maxAmp) * 0.72 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 100)
            track.stop()
            track.release()
        }
    }.start()
}

private fun chordPitchClasses(chord: String): Set<Int> {
    val base = chord.substringBefore("/")
    val rootStr = ROOT_REGEX.find(base)?.value ?: return emptySet()
    val root = NOTE_TO_SEMITONE[rootStr] ?: return emptySet()
    val rest = base.drop(rootStr.length)
    val isMinor = rest.startsWith("m") && !rest.startsWith("maj")
    val isDim = rest.contains("dim") || rest.contains("°") || rest.contains("º")
    val isAug = rest.contains("aug") || rest.contains("5+") || rest.contains("+")
    val isSus4 = rest.contains("sus4") || rest == "4"
    val isSus2 = rest.contains("sus2")
    val third = when {
        isSus4 -> 5
        isSus2 -> 2
        isMinor || isDim -> 3
        else -> 4
    }
    val fifth = when {
        isDim -> 6
        isAug -> 8
        else -> 7
    }
    val notes = mutableSetOf(root, (root + third) % 12, (root + fifth) % 12)
    when {
        rest.contains("7M") || rest.contains("maj7") -> notes += (root + 11) % 12
        rest.contains("7") -> notes += (root + 10) % 12
        rest.contains("6") -> notes += (root + 9) % 12
    }
    return notes
}

private fun bassFretPosition(chord: String): IntArray {
    // Cordas do baixo: E(4), A(9), D(2), G(7)
    val open = intArrayOf(4, 9, 2, 7)
    val noteStr = chord.substringAfter("/", "").let { ROOT_REGEX.find(it)?.value }
        ?: ROOT_REGEX.find(chord)?.value
        ?: return intArrayOf(-1, -1, -1, -1)
    val target = NOTE_TO_SEMITONE[noteStr] ?: return intArrayOf(-1, -1, -1, -1)
    var bestString = 0
    var bestFret = 12
    for (s in open.indices) {
        val fret = Math.floorMod(target - open[s], 12)
        if (fret < bestFret) {
            bestFret = fret
            bestString = s
        }
    }
    return IntArray(4) { if (it == bestString) bestFret else -1 }
}

@Composable
private fun FretboardDiagram(
    frets: IntArray,
    chord: String = "",
    instrument: ReaderInstrument = ReaderInstrument.Violao,
    dotHighlight: Color? = null,
    large: Boolean = false,
    sizeScale: Float = 1f,
) {
    val stringCount = frets.size
    val positive = frets.filter { it > 0 }
    val minFret = positive.minOrNull() ?: 1
    val maxFret = positive.maxOrNull() ?: 1
    val startFret = if (maxFret > 4) minFret else 1
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val dotColor = dotHighlight ?: MaterialTheme.colorScheme.onSurface
    val fingerTextColor = if (dotHighlight != null) Color.Black else MaterialTheme.colorScheme.surface
    val fretLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val scale = (if (large) 1.75f else 1f) * sizeScale

    val openNotes = remember(instrument) {
        when (instrument) {
            ReaderInstrument.Violao, ReaderInstrument.Guitarra -> intArrayOf(4, 9, 2, 7, 11, 4)
            ReaderInstrument.Ukulele -> intArrayOf(7, 0, 4, 9)
            ReaderInstrument.Cavaquinho -> intArrayOf(2, 7, 11, 2)
            ReaderInstrument.Baixo -> intArrayOf(4, 9, 2, 7)
            else -> intArrayOf()
        }
    }
    val rootPitch = remember(chord) {
        ROOT_REGEX.find(chord.substringBefore("/"))?.value?.let { NOTE_TO_SEMITONE[it] }
    }
    val firstPlayedString = remember(frets) { frets.indexOfFirst { it >= 0 } }

    // Detecta pestana real (padrão comercial): evita mini-pestana falsa em acordes abertos como Em, A, D
    val barreRange: IntRange? = remember(frets) {
        val pressedCount = frets.count { it > 0 }
        val minPos = frets.filter { it > 0 }.minOrNull() ?: return@remember null
        val atMin = frets.indices.filter { frets[it] == minPos }
        if (atMin.size < 2) return@remember null
        val first = atMin.first()
        val last = atMin.last()
        val hasOpenOrMutedInside = (first..last).any { frets[it] <= 0 }
        if (hasOpenOrMutedInside) return@remember null
        val isFullOrRequiredBarre = pressedCount > 4
        val isTopStringsBarre = last == frets.lastIndex && (atMin.size >= 3 || (first == frets.lastIndex - 1 && pressedCount >= 4))
        if (isFullOrRequiredBarre || isTopStringsBarre) first..last else null
    }

    // Atribui dedos (1..4) de forma natural: pestana usa dedo 1; demais ordenados por casa e corda
    val fingerMap: Map<Int, Int> = remember(frets, barreRange) {
        val map = mutableMapOf<Int, Int>()
        var nextFinger = if (barreRange != null) 2 else 1
        val barreFret = if (barreRange != null) frets[barreRange.first] else -1
        frets.indices
            .filter { s ->
                val f = frets[s]
                f > 0 && !(barreRange != null && s in barreRange && f == barreFret)
            }
            .sortedWith(compareBy<Int> { frets[it] }.thenBy { it })
            .forEach { s ->
                map[s] = nextFinger.coerceAtMost(4)
                nextFinger++
            }
        map
    }

    val baseWidth = if (stringCount == 6) 68.dp else 58.dp
    Canvas(Modifier.size(width = baseWidth * scale, height = 68.dp * scale)) {
        val topPad = 4.dp.toPx() * scale
        val bottomPad = 14.dp.toPx() * scale
        val barH = 8.2.dp.toPx() * scale
        val leftPad = 17.dp.toPx() * scale
        val rightPad = 9.dp.toPx() * scale
        val gridW = size.width - leftPad - rightPad
        val gridH = size.height - topPad - bottomPad
        val colStep = gridW / (stringCount - 1).coerceAtLeast(1).toFloat()
        val rowStep = gridH / 4f

        // Indicação da casa inicial (ex.: 4ª) com folga à esquerda da pestana
        if (startFret > 1) {
            val labelLayout = textMeasurer.measure(
                text = "${startFret}ª",
                style = TextStyle(color = fretLabelColor, fontSize = (8.5f * scale).sp, fontWeight = FontWeight.SemiBold),
            )
            val labelRightEdge = leftPad - barH / 2f - 2.5.dp.toPx() * scale
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(
                    (labelRightEdge - labelLayout.size.width).coerceAtLeast(0f),
                    topPad + rowStep * 0.5f - labelLayout.size.height / 2f,
                ),
            )
        }

        // Cordas verticais
        for (s in 0 until stringCount) {
            val x = leftPad + s * colStep
            drawLine(lineColor, Offset(x, topPad), Offset(x, topPad + gridH), strokeWidth = 1.dp.toPx() * scale)
        }
        // Trastes horizontais (pestana superior mais grossa quando na 1ª casa)
        for (f in 0..4) {
            val y = topPad + f * rowStep
            val stroke = (if (f == 0 && startFret == 1) 2.8.dp.toPx() else 1.dp.toPx()) * scale
            drawLine(lineColor, Offset(leftPad, y), Offset(leftPad + gridW, y), strokeWidth = stroke)
        }

        // Desenha pestana (barre) se houver
        val barreFretVal = barreRange?.let { frets[it.first] }
        if (barreRange != null && barreFretVal != null) {
            val rel = barreFretVal - startFret + 1
            if (rel in 1..4) {
                val cy = topPad + (rel - 0.5f) * rowStep
                val x1 = leftPad + barreRange.first * colStep - barH / 2f
                val x2 = leftPad + barreRange.last * colStep + barH / 2f
                drawRoundRect(
                    color = dotColor,
                    topLeft = Offset(x1, cy - barH / 2f),
                    size = Size(x2 - x1, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                )
                val numLayout = textMeasurer.measure(
                    text = "1",
                    style = TextStyle(color = fingerTextColor, fontSize = (6.8f * scale).sp, fontWeight = FontWeight.Bold),
                )
                drawText(
                    textLayoutResult = numLayout,
                    topLeft = Offset((x1 + x2) / 2f - numLayout.size.width / 2f, cy - numLayout.size.height / 2f),
                )
            }
        }

        // Dedos no braço com numeração
        val dotRadius = 4.2.dp.toPx() * scale
        for (s in 0 until stringCount) {
            val x = leftPad + s * colStep
            val fret = frets[s]
            if (fret > 0) {
                if (barreRange != null && s in barreRange && fret == barreFretVal) continue
                val rel = fret - startFret + 1
                if (rel in 1..4) {
                    val cy = topPad + (rel - 0.5f) * rowStep
                    drawCircle(dotColor, radius = dotRadius, center = Offset(x, cy))
                    val finger = fingerMap[s]
                    if (finger != null && dotHighlight == null) {
                        val numLayout = textMeasurer.measure(
                            text = finger.toString(),
                            style = TextStyle(color = fingerTextColor, fontSize = (6.8f * scale).sp, fontWeight = FontWeight.Bold),
                        )
                        drawText(
                            textLayoutResult = numLayout,
                            topLeft = Offset(x - numLayout.size.width / 2f, cy - numLayout.size.height / 2f),
                        )
                    }
                }
            }
        }

        // Indicadores inferiores das cordas (× abafada, ● bordão/tônica, ○ corda tocada)
        val bottomY = topPad + gridH + 7.5.dp.toPx() * scale
        val markerR = 2.4.dp.toPx() * scale
        for (s in 0 until stringCount) {
            val x = leftPad + s * colStep
            val fret = frets[s]
            if (fret == -1) {
                val r = 2.2.dp.toPx() * scale
                drawLine(dotColor, Offset(x - r, bottomY - r), Offset(x + r, bottomY + r), strokeWidth = 1.3.dp.toPx() * scale)
                drawLine(dotColor, Offset(x - r, bottomY + r), Offset(x + r, bottomY - r), strokeWidth = 1.3.dp.toPx() * scale)
            } else {
                val isRootOrBass = s == firstPlayedString ||
                    (rootPitch != null && s < openNotes.size && (openNotes[s] + fret) % 12 == rootPitch)
                if (isRootOrBass) {
                    drawCircle(dotColor, radius = markerR, center = Offset(x, bottomY))
                } else {
                    drawCircle(
                        dotColor.copy(alpha = 0.85f),
                        radius = markerR,
                        center = Offset(x, bottomY),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1.dp.toPx() * scale),
                    )
                }
            }
        }
    }
}

@Composable
private fun PianoChordDiagram(chord: String, sizeScale: Float = 1f) {
    val scale = sizeScale.coerceIn(0.75f, 1.35f)
    val voicedSemitones: Set<Int> = remember(chord) {
        val pitches = chordPitchClasses(chord)
        val root = ROOT_REGEX.find(chord.substringBefore("/"))?.value?.let { NOTE_TO_SEMITONE[it] }
            ?: pitches.minOrNull()
            ?: return@remember emptySet()
        pitches.map { p -> if (p < root) p + 12 else p }.toSet()
    }
    // 2 oitavas (14 teclas brancas: C..B, C'..B')
    val whiteSemitones = intArrayOf(0, 2, 4, 5, 7, 9, 11, 12, 14, 16, 17, 19, 21, 23)
    val blackSpecs = listOf(
        1 to 0, 3 to 1, 6 to 3, 8 to 4, 10 to 5,
        13 to 7, 15 to 8, 18 to 10, 20 to 11, 22 to 12,
    )
    val borderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val keyFill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
    val dotFill = MaterialTheme.colorScheme.onSurface
    val surfaceBg = MaterialTheme.colorScheme.surface
    Canvas(Modifier.size(width = 154.dp * scale, height = 52.dp * scale)) {
        val wKeyW = size.width / whiteSemitones.size
        val h = size.height
        val strokeW = 0.9.dp.toPx() * scale
        val corner = CornerRadius(2.dp.toPx() * scale, 2.dp.toPx() * scale)

        // Moldura externa e divisórias das teclas brancas (visual limpo monocromático)
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(strokeW / 2f, strokeW / 2f),
            size = Size(size.width - strokeW, h - strokeW),
            cornerRadius = corner,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeW),
        )
        for (i in 1 until whiteSemitones.size) {
            val x = i * wKeyW
            drawLine(
                color = borderColor,
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = strokeW,
            )
        }

        // Teclas pretas preenchidas
        val bKeyW = wKeyW * 0.62f
        val bKeyH = h * 0.58f
        val blackRadius = CornerRadius(1.2.dp.toPx() * scale, 1.2.dp.toPx() * scale)
        blackSpecs.forEach { (semi, leftWhiteIdx) ->
            val x = (leftWhiteIdx + 1) * wKeyW - bKeyW / 2f
            drawRoundRect(
                color = keyFill,
                topLeft = Offset(x, 0f),
                size = Size(bKeyW, bKeyH),
                cornerRadius = blackRadius,
            )
            if (semi in voicedSemitones) {
                val cx = x + bKeyW / 2f
                val cy = bKeyH - 4.8.dp.toPx() * scale
                val r = 2.8.dp.toPx() * scale
                drawCircle(color = dotFill, radius = r + 1.1.dp.toPx() * scale, center = Offset(cx, cy))
                drawCircle(color = surfaceBg, radius = r * 0.68f, center = Offset(cx, cy))
            }
        }

        // Bolinhas das notas ativas nas teclas brancas
        val whiteDotR = 2.7.dp.toPx() * scale
        val whiteDotY = h - 7.5.dp.toPx() * scale
        whiteSemitones.forEachIndexed { idx, semi ->
            if (semi in voicedSemitones) {
                val cx = (idx + 0.5f) * wKeyW
                drawCircle(color = dotFill, radius = whiteDotR, center = Offset(cx, whiteDotY))
            }
        }
    }
}

@Composable
private fun ChordDiagram(
    chord: String,
    instrument: ReaderInstrument,
    voicingIndex: Int = 0,
    sizeScale: Float = 1f,
    onClick: (() -> Unit)? = null,
) {
    val voicings = remember(chord, instrument) { lookupVoicings(chord, instrument) }
    val activeFrets = voicings.getOrNull(voicingIndex.coerceIn(0, (voicings.size - 1).coerceAtLeast(0)))
    val cardWidth = if (instrument == ReaderInstrument.Teclado) 160.dp * sizeScale else 70.dp * sizeScale
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
    ) {
        Text(
            chord,
            color = HIGHLIGHT_ORANGE,
            fontWeight = FontWeight.Bold,
            fontSize = (14f * sizeScale.coerceIn(0.85f, 1.25f)).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        when (instrument) {
            ReaderInstrument.Violao, ReaderInstrument.Guitarra, ReaderInstrument.Ukulele, ReaderInstrument.Cavaquinho -> {
                activeFrets?.let { FretboardDiagram(it, chord = chord, instrument = instrument, sizeScale = sizeScale) }
            }
            ReaderInstrument.Teclado -> PianoChordDiagram(chord, sizeScale = sizeScale)
            ReaderInstrument.Baixo -> activeFrets?.let {
                FretboardDiagram(it, chord = chord, instrument = instrument, dotHighlight = HIGHLIGHT_ORANGE, sizeScale = sizeScale)
            }
            else -> Unit
        }
    }
}

@Composable
private fun ChordDiagramsStrip(
    chords: List<String>,
    instrument: ReaderInstrument,
    selectedVoicings: Map<String, Int>,
    twoRows: Boolean,
    sizeScale: Float,
    onChordClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedScale by animateFloatAsState(
        targetValue = sizeScale,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "DiagramScale",
    )
    Box(modifier.animateContentSize(tween(260, easing = FastOutSlowInEasing))) {
        if (twoRows && chords.size > 1) {
            val cols = remember(chords) { chords.chunked(2) }
            LazyRow(
                contentPadding = PaddingValues(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(cols, key = { col -> "${instrument.name}:col:${col.joinToString(":")}" }) { col ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        col.forEach { chord ->
                            ChordDiagram(
                                chord = chord,
                                instrument = instrument,
                                voicingIndex = selectedVoicings[chord] ?: 0,
                                sizeScale = animatedScale,
                                onClick = { onChordClick(chord) },
                            )
                        }
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(chords, key = { "${instrument.name}:$it" }) { chord ->
                    ChordDiagram(
                        chord = chord,
                        instrument = instrument,
                        voicingIndex = selectedVoicings[chord] ?: 0,
                        sizeScale = animatedScale,
                        onClick = { onChordClick(chord) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewAudioCard(
    coverUrl: String,
    previewUrl: String,
) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var durationMs by remember { mutableIntStateOf(0) }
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
            progress = 0f
            durationMs = 0
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            val mp = player.value
            if (mp != null && durationMs > 0) {
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                progress = (pos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            }
            delay(100)
        }
    }

    fun stopPlayback() {
        player.value?.runCatching {
            if (isPlaying) stop()
            release()
        }
        player.value = null
        playing = false
        loading = false
        progress = 0f
    }

    fun toggle() {
        if (previewUrl.isBlank()) {
            Toast.makeText(context, "Prévia de áudio indisponível para esta música.", Toast.LENGTH_SHORT).show()
            return
        }
        if (playing || loading) {
            stopPlayback()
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
                durationMs = it.duration.coerceAtLeast(1)
                progress = 0f
                it.start()
                playing = true
            }
            setOnCompletionListener {
                stopPlayback()
            }
            setOnErrorListener { _, _, _ ->
                stopPlayback()
                Toast.makeText(context, "Não foi possível tocar a prévia.", Toast.LENGTH_SHORT).show()
                true
            }
            runCatching {
                setDataSource(previewUrl)
                prepareAsync()
            }.onFailure {
                stopPlayback()
                Toast.makeText(context, "Não foi possível tocar a prévia.", Toast.LENGTH_SHORT).show()
            }
        }
        player.value = mp
    }

    val expanded = playing || loading
    val cardHeight = 46.dp
    val collapsedWidth = 76.dp
    val animatedWidth by animateDpAsState(
        targetValue = if (expanded) 172.dp else collapsedWidth,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "PreviewAudioWidth",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .height(cardHeight)
            .width(animatedWidth),
    ) {
        if (expanded) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Cover vem para a frente com o botão Stop dentro
                val thumbShape = RoundedCornerShape(9.dp)
                Surface(
                    onClick = ::toggle,
                    shape = thumbShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = "Parar prévia",
                                modifier = Modifier.fillMaxSize().clip(thumbShape),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)))
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                AppIcons.Stop,
                                contentDescription = "Parar prévia",
                                tint = HIGHLIGHT_ORANGE,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                // Barra de progresso clicável (seek)
                Box(
                    Modifier
                        .weight(1f)
                        .height(24.dp)
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (durationMs > 0 && size.width > 0) {
                                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val targetMs = (fraction * durationMs).toInt()
                                    player.value?.runCatching { seekTo(targetMs) }
                                    progress = fraction
                                }
                            }
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(HIGHLIGHT_ORANGE),
                        )
                    }
                }
            }
        } else {
            val coverShape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(coverShape)
                    .clickable(onClick = ::toggle),
                contentAlignment = Alignment.Center,
            ) {
                if (coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = "Capa da música",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.40f)))
                Surface(
                    shape = CircleShape,
                    color = if (playing || loading) HIGHLIGHT_ORANGE else Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                if (playing) AppIcons.Stop else AppIcons.Play,
                                contentDescription = if (playing) "Parar prévia" else "Ouvir prévia",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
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
    onOpenMenu: () -> Unit = {},
    fontSize: Int,
    speed: Int,
    onFontSize: (Int) -> Unit,
    onSpeed: (Int) -> Unit,
    onTranspose: (Int) -> Unit,
    onCapo: (Int) -> Unit,
    playlists: List<Playlist> = emptyList(),
    customTabs: List<CustomTab> = emptyList(),
    songsOfPlaylist: (Playlist) -> List<Song> = { emptyList() },
    onSaveToLists: (Set<String>, Set<String>) -> Unit = { _, _ -> },
    onCreatePlaylist: () -> Unit = {},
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

    var selectedVersion by rememberSaveable(song.id) { mutableStateOf(ReaderVersion.Principal) }
    var versionMenuOpen by remember { mutableStateOf(false) }
    var selectedInstrument by rememberSaveable { mutableStateOf(ReaderInstrument.Violao) }
    var instrumentMenuOpen by remember { mutableStateOf(false) }
    val readerCapo = if (song.json.has("readerCapo")) {
        song.json.optInt("readerCapo").coerceIn(0, 11)
    } else {
        song.capo.coerceIn(0, 11)
    }
    var activeDockPopup by remember { mutableStateOf<ReaderDockPopup?>(null) }
    var lastDockPopup by remember { mutableStateOf(ReaderDockPopup.Key) }
    var selectedVoicings by remember(song.id, selectedInstrument) { mutableStateOf(mapOf<String, Int>()) }
    var occurrenceVoicings by remember(song.id, selectedInstrument) { mutableStateOf(mapOf<String, Int>()) }
    var inspectingChord by remember { mutableStateOf<ChordInspectTarget?>(null) }
    var pendingVoicingChoice by remember { mutableStateOf<Pair<ChordInspectTarget, Int>?>(null) }
    var saveSheetOpen by remember { mutableStateOf(false) }
    var settingsSheetOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val visualPrefs = remember(context) {
        context.getSharedPreferences("reader_visuals", android.content.Context.MODE_PRIVATE)
    }
    var visualModes by remember(song.id) {
        mutableStateOf(
            ReaderVisualElement.entries.associateWith { elem ->
                when {
                    visualPrefs.getBoolean("all:${elem.key}", false) -> VisualVisibilityMode.HideAll
                    visualPrefs.getBoolean("song:${song.id}:${elem.key}", false) -> VisualVisibilityMode.HideThis
                    else -> VisualVisibilityMode.Visible
                }
            },
        )
    }
    fun setVisualMode(elem: ReaderVisualElement, mode: VisualVisibilityMode) {
        val editor = visualPrefs.edit()
        when (mode) {
            VisualVisibilityMode.Visible -> {
                editor.putBoolean("all:${elem.key}", false)
                editor.putBoolean("song:${song.id}:${elem.key}", false)
            }
            VisualVisibilityMode.HideThis -> {
                editor.putBoolean("all:${elem.key}", false)
                editor.putBoolean("song:${song.id}:${elem.key}", true)
            }
            VisualVisibilityMode.HideAll -> {
                editor.putBoolean("all:${elem.key}", true)
                editor.putBoolean("song:${song.id}:${elem.key}", false)
            }
        }
        editor.apply()
        visualModes = visualModes + (elem to mode)
    }
    val hideDiagrams = visualModes[ReaderVisualElement.Diagrams]?.hidden == true
    val hideSections = visualModes[ReaderVisualElement.Sections]?.hidden == true
    val hideDuration = visualModes[ReaderVisualElement.Duration]?.hidden == true
    val hideIntroSolo = visualModes[ReaderVisualElement.IntroSolo]?.hidden == true
    val hideTabs = visualModes[ReaderVisualElement.Tabs]?.hidden == true
    val hideNotes = visualModes[ReaderVisualElement.Notes]?.hidden == true
    val anyVisualHidden = hideDiagrams || hideSections || hideDuration || hideIntroSolo || hideTabs || hideNotes

    var diagramTwoRows by remember { mutableStateOf(visualPrefs.getBoolean("diagram_two_rows", false)) }
    var diagramSizeScale by remember { mutableFloatStateOf(visualPrefs.getFloat("diagram_size_scale", 1f).coerceIn(0.75f, 1.35f)) }
    var pinDiagramsOnScroll by remember { mutableStateOf(visualPrefs.getBoolean("diagram_pin_auto", false)) }
    var draggingDiagramSlider by remember { mutableStateOf(false) }

    fun updateDiagramTwoRows(value: Boolean) {
        diagramTwoRows = value
        visualPrefs.edit().putBoolean("diagram_two_rows", value).apply()
    }
    fun updateDiagramSizeScale(value: Float) {
        val clamped = value.coerceIn(0.75f, 1.35f)
        diagramSizeScale = clamped
        visualPrefs.edit().putFloat("diagram_size_scale", clamped).apply()
    }
    fun updatePinDiagrams(value: Boolean) {
        pinDiagramsOnScroll = value
        visualPrefs.edit().putBoolean("diagram_pin_auto", value).apply()
    }
    var zoomBadgeTrigger by remember { mutableIntStateOf(0) }
    var showZoomBadge by remember { mutableStateOf(false) }

    LaunchedEffect(zoomBadgeTrigger) {
        if (zoomBadgeTrigger > 0) {
            showZoomBadge = true
            delay(1100)
            showZoomBadge = false
        }
    }

    val effectiveSemitones = semitones - (readerCapo - song.capo)
    val transposedContent = remember(song.content, effectiveSemitones, song.key) {
        Chords.transpose(song.content, effectiveSemitones, song.key)
    }
    val simplifiedPreview = remember(transposedContent) { simplifyContent(transposedContent) }
    val isAlreadySimplified = remember(transposedContent, simplifiedPreview) {
        simplifiedPreview == transposedContent
    }
    val effectiveVersion = if (isAlreadySimplified) ReaderVersion.Simplificada else selectedVersion
    val versionedContent = remember(transposedContent, simplifiedPreview, effectiveVersion) {
        if (effectiveVersion == ReaderVersion.Simplificada) simplifiedPreview else transposedContent
    }
    val adaptedContent = remember(versionedContent, selectedInstrument) {
        adaptContentForInstrument(versionedContent, selectedInstrument)
    }
    val chords = remember(adaptedContent) { Chords.extractChords(adaptedContent) }
    val rawSections = remember(adaptedContent) { splitSections(adaptedContent) }
    val sections = remember(rawSections, hideIntroSolo, hideTabs) {
        rawSections.mapNotNull { sec ->
            if (hideIntroSolo && sec.label != null && INTRO_SOLO_SECTION.matches(sec.label.trim())) {
                return@mapNotNull null
            }
            val body = if (hideTabs) {
                sec.body.split('\n').filterNot { TAB_LINE_READER.matches(it) }.joinToString("\n").trim('\n')
            } else {
                sec.body
            }
            if (body.isBlank()) null else sec.copy(body = body)
        }
    }
    val lyricColor = MaterialTheme.colorScheme.onSurface
    val displayKey = remember(song.key, semitones) {
        song.key.ifBlank { "C" }.let { Chords.transposeKey(it, semitones) }
    }

    val collapseRangePx = with(LocalDensity.current) { 120.dp.toPx() }
    var headerProgress by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(scroll, collapseRangePx) {
        var prev = scroll.value
        snapshotFlow { scroll.value }.collect { current ->
            val delta = current - prev
            headerProgress = if (current <= 4) {
                1f
            } else {
                (headerProgress - delta / collapseRangePx).coerceIn(0f, 1f)
            }
            prev = current
        }
    }

    Scaffold { _ ->
        var pinchFontFloat by remember(fontSize) { mutableFloatStateOf(fontSize.coerceIn(12, 20).toFloat()) }
        val effectiveFontSize = pinchFontFloat.toInt().coerceIn(12, 20)
        val currentFontSize by androidx.compose.runtime.rememberUpdatedState(fontSize)
        val currentOnFontSize by androidx.compose.runtime.rememberUpdatedState(onFontSize)
        val bgColor = MaterialTheme.colorScheme.background
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    val zoom = event.calculateZoom()
                                    if (zoom != 1f) {
                                        val next = (pinchFontFloat * zoom).coerceIn(12f, 20f)
                                        if (next != pinchFontFloat) {
                                            pinchFontFloat = next
                                            zoomBadgeTrigger++
                                            val nextInt = next.toInt().coerceIn(12, 20)
                                            if (nextInt != currentFontSize) currentOnFontSize(nextInt)
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .verticalScroll(scroll)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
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
                        maxLines = 1,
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

            val extraMeta = listOfNotNull(
                if ((selectedInstrument == ReaderInstrument.Violao || selectedInstrument == ReaderInstrument.Guitarra) &&
                    song.tuning.isNotEmpty()
                ) tuningLabel(song.tuning) else null,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp),
            ) {
                Box {
                    Surface(
                        onClick = { versionMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.height(34.dp),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                if (effectiveVersion == ReaderVersion.Principal) AppIcons.Verified else AppIcons.Simplify,
                                contentDescription = null,
                                tint = if (effectiveVersion == ReaderVersion.Principal) READER_KEY_BLUE else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                effectiveVersion.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                AppIcons.ChevronDown,
                                contentDescription = "Alternar versão da cifra",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = versionMenuOpen,
                        onDismissRequest = { versionMenuOpen = false },
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        ReaderVersion.entries.forEach { ver ->
                            val isSelected = ver == effectiveVersion
                            val itemEnabled = !(isAlreadySimplified && ver == ReaderVersion.Simplificada) &&
                                !(isAlreadySimplified && ver == ReaderVersion.Principal)
                            val subText = if (isAlreadySimplified && ver == ReaderVersion.Simplificada) {
                                "Esta cifra já está simplificada"
                            } else {
                                ver.subtitle
                            }
                            DropdownMenuItem(
                                enabled = itemEnabled,
                                leadingIcon = {
                                    Icon(
                                        if (ver == ReaderVersion.Principal) AppIcons.Verified else AppIcons.Simplify,
                                        contentDescription = null,
                                        tint = when {
                                            !itemEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            ver == ReaderVersion.Principal -> READER_KEY_BLUE
                                            isSelected -> HIGHLIGHT_ORANGE
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                text = {
                                    Column {
                                        Text(
                                            ver.label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                !itemEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                isSelected -> HIGHLIGHT_ORANGE
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                        Text(
                                            subText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = if (itemEnabled) 1f else 0.45f,
                                            ),
                                        )
                                    }
                                },
                                onClick = {
                                    selectedVersion = ver
                                    versionMenuOpen = false
                                },
                            )
                        }
                    }
                }
                Box {
                    Surface(
                        onClick = { instrumentMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.height(34.dp),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                selectedInstrument.icon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                selectedInstrument.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                AppIcons.ChevronDown,
                                contentDescription = "Alternar instrumento",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = instrumentMenuOpen,
                        onDismissRequest = { instrumentMenuOpen = false },
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        ReaderInstrument.entries.forEach { inst ->
                            val isSelected = inst == selectedInstrument
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        inst.icon(),
                                        contentDescription = null,
                                        tint = if (isSelected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                text = {
                                    Column {
                                        Text(
                                            inst.label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            inst.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                onClick = {
                                    selectedInstrument = inst
                                    instrumentMenuOpen = false
                                },
                            )
                        }
                    }
                }
                Surface(
                    onClick = { saveSheetOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            AppIcons.NewPlaylist,
                            contentDescription = "Salvar em setlist ou seção",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (extraMeta.isNotEmpty()) {
                    Text(
                        "  •  " + extraMeta.joinToString("  •  "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AnimatedVisibility(
                visible = !hideDiagrams && selectedInstrument.hasDiagrams && chords.isNotEmpty(),
                enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { -it / 4 },
                exit = fadeOut(tween(180)),
            ) {
                ChordDiagramsStrip(
                    chords = chords,
                    instrument = selectedInstrument,
                    selectedVoicings = selectedVoicings,
                    twoRows = diagramTwoRows,
                    sizeScale = diagramSizeScale,
                    onChordClick = { chord ->
                        pendingVoicingChoice = null
                        inspectingChord = ChordInspectTarget(chord, null)
                    },
                )
            }
            if (hideDiagrams || !selectedInstrument.hasDiagrams || chords.isEmpty()) {
                Spacer(Modifier.height(12.dp))
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp, bottom = 22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tom: ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        displayKey,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = READER_KEY_BLUE,
                    )
                }
                if (readerCapo > 0 && selectedInstrument != ReaderInstrument.Teclado && selectedInstrument != ReaderInstrument.Baixo) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Capo: ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${readerCapo}ª casa",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = READER_KEY_BLUE,
                        )
                    }
                }
                if (!hideDuration && song.duration.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Duração: ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            song.duration,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = READER_KEY_BLUE,
                        )
                    }
                }
            }

            if (!hideNotes && song.notes.isNotBlank()) {
                Text(
                    song.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                sections.forEachIndexed { sectionIndex, section ->
                    Column(Modifier.fillMaxWidth()) {
                        if (!hideSections && section.label != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        section.label.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        color = READER_KEY_BLUE,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        SectionBodyText(
                            body = section.body,
                            sectionIndex = sectionIndex,
                            lyricColor = lyricColor,
                            fontSize = effectiveFontSize,
                            onChordClick = { clickedChord, occKey ->
                                pendingVoicingChoice = null
                                inspectingChord = ChordInspectTarget(clickedChord, occKey)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (next != null) {
                OutlinedButton(onClick = onNext, Modifier.fillMaxWidth().padding(top = 24.dp)) {
                    Text("Próxima: ${next.title}")
                }
            }
            Spacer(Modifier.height(104.dp))
        }

            // Degradê inferior suave atrás da dock para a letra sumir gradualmente
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to bgColor.copy(alpha = 0.85f),
                            1f to bgColor,
                        ),
                    )
                    .navigationBarsPadding()
                    .height(104.dp),
            )

            // Dock flutuante inferior (mesmo formato e tamanho da tela inicial) + pop-ups comerciais
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = activeDockPopup != null,
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut() + slideOutVertically { it / 3 },
                ) {
                    val popup = activeDockPopup ?: lastDockPopup
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            when (popup) {
                                ReaderDockPopup.Key -> {
                                    TextButton(onClick = { onTranspose((semitones - 1) % 12) }) {
                                        Text("−½", fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        displayKey,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HIGHLIGHT_ORANGE,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                    TextButton(onClick = { onTranspose((semitones + 1) % 12) }) {
                                        Text("+½", fontWeight = FontWeight.SemiBold)
                                    }
                                    if (semitones % 12 != 0) {
                                        IconButton(
                                            onClick = { onTranspose(0) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                AppIcons.Undo,
                                                contentDescription = "Restaurar tom",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                ReaderDockPopup.Capo -> {
                                    TextButton(
                                        onClick = { onCapo((readerCapo - 1).coerceAtLeast(0)) },
                                        enabled = readerCapo > 0,
                                    ) {
                                        Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    }
                                    Text(
                                        if (readerCapo == 0) "Sem capo" else "${readerCapo}ª casa",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (readerCapo > 0) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                    TextButton(
                                        onClick = { onCapo((readerCapo + 1).coerceAtMost(11)) },
                                        enabled = readerCapo < 11,
                                    ) {
                                        Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    }
                                    if (readerCapo != song.capo) {
                                        IconButton(
                                            onClick = { onCapo(song.capo.coerceIn(0, 11)) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                AppIcons.Undo,
                                                contentDescription = "Restaurar capo",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = { activeDockPopup = null },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    AppIcons.Close,
                                    contentDescription = "Fechar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    shadowElevation = 14.dp,
                ) {
                    Row(Modifier.padding(6.dp)) {
                        @Composable
                        fun DockItem(
                            label: String,
                            icon: androidx.compose.ui.graphics.vector.ImageVector,
                            active: Boolean,
                            onClick: () -> Unit,
                        ) {
                            val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable(onClick = onClick)
                                    .padding(vertical = 8.dp),
                                Arrangement.spacedBy(2.dp),
                                Alignment.CenterHorizontally,
                            ) {
                                Icon(icon, contentDescription = null, Modifier.size(24.dp), color)
                                Text(
                                    label,
                                    color = color,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }

                        DockItem(
                            label = "Voltar",
                            icon = AppIcons.DockBack,
                            active = false,
                            onClick = onBack,
                        )
                        DockItem(
                            label = "Tom",
                            icon = AppIcons.DockTone,
                            active = activeDockPopup == ReaderDockPopup.Key,
                            onClick = {
                                if (activeDockPopup == ReaderDockPopup.Key) {
                                    activeDockPopup = null
                                } else {
                                    lastDockPopup = ReaderDockPopup.Key
                                    activeDockPopup = ReaderDockPopup.Key
                                }
                            },
                        )
                        DockItem(
                            label = if (playing) "Pausar" else "Rolagem",
                            icon = if (playing) AppIcons.DockScrollPause else AppIcons.DockScroll,
                            active = playing,
                            onClick = { playing = !playing },
                        )
                        DockItem(
                            label = "Capo",
                            icon = AppIcons.DockCapo,
                            active = activeDockPopup == ReaderDockPopup.Capo,
                            onClick = {
                                if (activeDockPopup == ReaderDockPopup.Capo) {
                                    activeDockPopup = null
                                } else {
                                    lastDockPopup = ReaderDockPopup.Capo
                                    activeDockPopup = ReaderDockPopup.Capo
                                }
                            },
                        )
                        DockItem(
                            label = "Ajustes",
                            icon = AppIcons.DockOptions,
                            active = settingsSheetOpen,
                            onClick = {
                                activeDockPopup = null
                                settingsSheetOpen = true
                            },
                        )
                    }
                }
            }

            // Degradê superior suave para a letra ir sumindo sem passar por cima da seta
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = (1f - headerProgress).coerceIn(0f, 1f) }
                    .background(
                        Brush.verticalGradient(
                            0f to bgColor,
                            0.55f to bgColor.copy(alpha = 0.88f),
                            1f to Color.Transparent,
                        ),
                    )
                    .statusBarsPadding()
                    .height(64.dp),
            )

            // Cabeçalho flutuante (overlay) vinculado à rolagem: menu (3 riscos) + título + ações somem juntos
            if (headerProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = -size.height * (1f - headerProgress)
                            alpha = headerProgress
                        },
                ) {
                    TopAppBar(
                        title = { Text("Música", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        navigationIcon = {
                            IconButton(onClick = onOpenMenu) {
                                Icon(AppIcons.Menu, contentDescription = "Abrir menu")
                            }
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
                }
            }

            // Diagramas fixos no topo: durante ajuste do slider (quando rolado) ou rolagem automática com fixação ativa
            val scrolledPastDiagrams = scroll.value > with(LocalDensity.current) { 150.dp.roundToPx() }
            val showFloatingDiagrams = !hideDiagrams && chords.isNotEmpty() && (
                (draggingDiagramSlider && scrolledPastDiagrams) ||
                    (pinDiagramsOnScroll && playing && scrolledPastDiagrams)
            )
            AnimatedVisibility(
                visible = showFloatingDiagrams,
                enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = if (headerProgress > 0.5f) 56.dp else 0.dp),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Surface(
                        color = bgColor,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            ChordDiagramsStrip(
                                chords = chords,
                                instrument = selectedInstrument,
                                selectedVoicings = selectedVoicings,
                                twoRows = diagramTwoRows,
                                sizeScale = diagramSizeScale,
                                onChordClick = { chord ->
                                    pendingVoicingChoice = null
                                    inspectingChord = ChordInspectTarget(chord, null)
                                },
                            )
                        }
                    }
                    // Degradê suave abaixo dos diagramas fixos para o texto sumir gradualmente
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to bgColor,
                                    0.45f to bgColor.copy(alpha = 0.72f),
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                }
            }

            // Badge flutuante com o tamanho da fonte ao dar zoom (pinça ou A-/A+)
            AnimatedVisibility(
                visible = showZoomBadge,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 6.dp,
                ) {
                    Text(
                        "${effectiveFontSize}px",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HIGHLIGHT_ORANGE,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            // Pop-up centralizado estilo comercial sem bordas: < diagrama > + Ouvir + Salvar + [✓] Trocar todos (?)
            inspectingChord?.let { target ->
                val chord = target.chord
                val voicings = remember(chord, selectedInstrument) { lookupVoicings(chord, selectedInstrument, maxCount = 25) }
                val initialIdx = (target.occurrenceKey?.let { occurrenceVoicings[it] } ?: selectedVoicings[chord] ?: 0)
                    .coerceIn(0, (voicings.size - 1).coerceAtLeast(0))
                var browseIdx by remember(target, selectedInstrument) { mutableIntStateOf(initialIdx) }
                var applyToAll by remember(target) { mutableStateOf(target.occurrenceKey == null) }
                var showReplaceHelp by remember(target) { mutableStateOf(false) }
                val safeIdx = browseIdx.coerceIn(0, (voicings.size - 1).coerceAtLeast(0))
                val currentFrets = voicings.getOrNull(safeIdx)

                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { inspectingChord = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .widthIn(max = 356.dp)
                            .fillMaxWidth()
                            .clickable(enabled = false) {},
                    ) {
                        Box(Modifier.fillMaxWidth()) {
                            val hasSavedOverride = (target.occurrenceKey != null && occurrenceVoicings.containsKey(target.occurrenceKey)) ||
                                ((selectedVoicings[chord] ?: 0) != 0)
                            val hasVoicingChange = safeIdx != initialIdx ||
                                (target.occurrenceKey != null && applyToAll && (selectedVoicings[chord] ?: 0) != safeIdx)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (safeIdx > 0 || hasSavedOverride) {
                                    IconButton(
                                        onClick = {
                                            browseIdx = 0
                                            if (target.occurrenceKey != null) {
                                                occurrenceVoicings = occurrenceVoicings - target.occurrenceKey
                                            }
                                            if (applyToAll || target.occurrenceKey == null) {
                                                selectedVoicings = selectedVoicings - chord
                                            }
                                        },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            AppIcons.Undo,
                                            contentDescription = "Voltar à primeira forma",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { inspectingChord = null },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        AppIcons.Close,
                                        contentDescription = "Fechar",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }

                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        chord,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HIGHLIGHT_ORANGE,
                                    )
                                    if (voicings.size > 1) {
                                        Text(
                                            "${safeIdx + 1} de ${voicings.size}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        Text(
                                            selectedInstrument.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        onClick = { if (safeIdx > 0) browseIdx = safeIdx - 1 },
                                        enabled = safeIdx > 0,
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                            alpha = if (safeIdx > 0) 0.9f else 0.35f,
                                        ),
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                AppIcons.ChevronLeft,
                                                contentDescription = "Forma anterior",
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (safeIdx > 0) 1f else 0.3f),
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }

                                    Box(contentAlignment = Alignment.Center) {
                                        if (selectedInstrument == ReaderInstrument.Teclado) {
                                            PianoChordDiagram(chord)
                                        } else if (currentFrets != null) {
                                            FretboardDiagram(
                                                frets = currentFrets,
                                                chord = chord,
                                                instrument = selectedInstrument,
                                                dotHighlight = if (selectedInstrument == ReaderInstrument.Baixo) HIGHLIGHT_ORANGE else null,
                                                large = true,
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { if (safeIdx < voicings.lastIndex) browseIdx = safeIdx + 1 },
                                        enabled = safeIdx < voicings.lastIndex,
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                            alpha = if (safeIdx < voicings.lastIndex) 0.9f else 0.35f,
                                        ),
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                AppIcons.Chevron,
                                                contentDescription = "Próxima forma",
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (safeIdx < voicings.lastIndex) 1f else 0.3f),
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { playChordAudio(chord, selectedInstrument, currentFrets) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            AppIcons.Play,
                                            contentDescription = "Ouvir acorde",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            "Ouvir acorde",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Surface(
                                        onClick = {
                                            if (applyToAll || target.occurrenceKey == null) {
                                                selectedVoicings = selectedVoicings + (chord to safeIdx)
                                            } else {
                                                occurrenceVoicings = occurrenceVoicings + (target.occurrenceKey to safeIdx)
                                            }
                                            inspectingChord = null
                                        },
                                        enabled = hasVoicingChange,
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (hasVoicingChange) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.height(40.dp),
                                    ) {
                                        Box(
                                            Modifier.padding(horizontal = 22.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "Salvar",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (hasVoicingChange) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { applyToAll = !applyToAll }
                                            .padding(end = 2.dp),
                                    ) {
                                        Checkbox(
                                            checked = applyToAll,
                                            onCheckedChange = { applyToAll = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = HIGHLIGHT_ORANGE,
                                                checkmarkColor = Color.White,
                                            ),
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            "Trocar todos",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        IconButton(
                                            onClick = { showReplaceHelp = !showReplaceHelp },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                AppIcons.Help,
                                                contentDescription = "Como funciona",
                                                tint = if (showReplaceHelp) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = showReplaceHelp) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            "Marcado: troca a forma de todos os acordes $chord desta música. Desmarcado: altera somente o acorde selecionado.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (saveSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val initialPlIds = remember(playlists, song.id) { playlists.filter { song.id in it.songIds }.map { it.id }.toSet() }
        val initialTabIds = remember(customTabs, song.id) { customTabs.filter { song.id in it.songIds }.map { it.id }.toSet() }
        var pickedPlIds by remember(saveSheetOpen) { mutableStateOf(initialPlIds) }
        var pickedTabIds by remember(saveSheetOpen) { mutableStateOf(initialTabIds) }
        var showAllLists by remember(saveSheetOpen) { mutableStateOf(false) }

        val songStyle = song.style.trim().lowercase()
        val orderedPlaylists = remember(playlists, songStyle) {
            if (songStyle.isBlank()) {
                playlists
            } else {
                val matching = playlists.filter { pl ->
                    pl.name.lowercase().contains(songStyle) ||
                        songsOfPlaylist(pl).any { it.style.trim().equals(songStyle, ignoreCase = true) }
                }
                val others = playlists.filter { it !in matching }
                matching + others
            }
        }
        val visiblePlaylists = if (showAllLists) orderedPlaylists else orderedPlaylists.take(4)
        val hasMoreToShow = orderedPlaylists.size > 4 || customTabs.isNotEmpty()
        val hasChanges = pickedPlIds != initialPlIds || pickedTabIds != initialTabIds

        ModalBottomSheet(
            onDismissRequest = { saveSheetOpen = false },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        ) {
            BackHandler { saveSheetOpen = false }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Salvar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { saveSheetOpen = false }) {
                        Icon(AppIcons.Close, contentDescription = "Fechar")
                    }
                }

                // Novo setlist
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            saveSheetOpen = false
                            onCreatePlaylist()
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                AppIcons.Plus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        "Novo setlist",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                )

                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (visiblePlaylists.isEmpty() && !showAllLists) {
                        Text(
                            "Nenhum setlist criado ainda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        visiblePlaylists.forEach { pl ->
                            val plSongs = songsOfPlaylist(pl)
                            val artUrl = plSongs.firstNotNullOfOrNull {
                                it.coverUrl.ifBlank { it.artistImageUrl }.ifBlank { null }
                            }.orEmpty()
                            val selected = pl.id in pickedPlIds
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        pickedPlIds = if (selected) pickedPlIds - pl.id else pickedPlIds + pl.id
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = HIGHLIGHT_ORANGE.copy(alpha = 0.16f),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            AppIcons.Note,
                                            contentDescription = null,
                                            tint = HIGHLIGHT_ORANGE,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        if (artUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = artUrl,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop,
                                            )
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        pl.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        songCount(plSongs.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) Color(0xFF22C55E) else Color.Transparent,
                                    border = if (selected) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant),
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (selected) {
                                            Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(
                                                AppIcons.Plus,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showAllLists && customTabs.isNotEmpty()) {
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        Text(
                            "Seções",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        customTabs.forEach { tab ->
                            val selected = tab.id in pickedTabIds
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        pickedTabIds = if (selected) pickedTabIds - tab.id else pickedTabIds + tab.id
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = READER_KEY_BLUE.copy(alpha = 0.15f),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            AppIcons.NewPlaylist,
                                            contentDescription = null,
                                            tint = READER_KEY_BLUE,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tab.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        songCount(tab.songIds.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) Color(0xFF22C55E) else Color.Transparent,
                                    border = if (selected) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant),
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (selected) {
                                            Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(
                                                AppIcons.Plus,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hasMoreToShow) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { showAllLists = !showAllLists }) {
                                Text(
                                    if (showAllLists) "Ver menos" else "Ver todos",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        onClick = { saveSheetOpen = false },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "Cancelar",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            onSaveToLists(pickedPlIds, pickedTabIds)
                            saveSheetOpen = false
                        },
                        enabled = hasChanges,
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasChanges) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "Salvar",
                                fontWeight = FontWeight.Bold,
                                color = if (hasChanges) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (settingsSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var settingsPage by remember(settingsSheetOpen) { mutableStateOf("main") }
        val chromeAlpha by animateFloatAsState(
            targetValue = if (draggingDiagramSlider) 0f else 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "SettingsSheetChromeAlpha",
        )
        fun handleSheetBack() {
            if (draggingDiagramSlider) {
                draggingDiagramSlider = false
            } else if (settingsPage == "main") {
                settingsSheetOpen = false
            } else {
                settingsPage = "main"
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                draggingDiagramSlider = false
                settingsSheetOpen = false
            },
            sheetState = sheetState,
            dragHandle = null,
            scrimColor = BottomSheetDefaults.ScrimColor.copy(alpha = BottomSheetDefaults.ScrimColor.alpha * chromeAlpha),
            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = chromeAlpha),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        ) {
            BackHandler { handleSheetBack() }
            AnimatedContent(
                targetState = settingsPage,
                transitionSpec = {
                    val enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 3 } +
                        fadeIn(tween(220, easing = FastOutSlowInEasing))
                    val exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 } +
                        fadeOut(tween(150))
                    (enter togetherWith exit).using(
                        SizeTransform(clip = true) { _, _ -> tween(280, easing = FastOutSlowInEasing) }
                    )
                },
                label = "ReaderSettingsSheetPage",
            ) { page ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (page) {
                        "main" -> {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Ajustes",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { settingsSheetOpen = false }) {
                                    Icon(AppIcons.Close, contentDescription = "Fechar")
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { settingsPage = "visuals" }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    if (hideSections || hideDuration || hideIntroSolo || hideTabs || hideNotes) AppIcons.EyeOff else AppIcons.Eye,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Elementos visuais",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "Ocultar seções, duração, intro/solo, tablaturas e observações",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    AppIcons.Chevron,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { settingsPage = "diagrams" }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    AppIcons.Capo,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Diagramas",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        if (hideDiagrams) {
                                            "Ocultos · toque para exibir ou configurar"
                                        } else {
                                            val layoutTxt = if (diagramTwoRows) "2 linhas" else "1 linha"
                                            "$layoutTxt · ${(diagramSizeScale * 100).toInt()}%" +
                                                if (pinDiagramsOnScroll) " · Fixo na rolagem" else ""
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    AppIcons.Chevron,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        "visuals" -> {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { settingsPage = "main" },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(AppIcons.Back, contentDescription = "Voltar")
                                }
                                Spacer(Modifier.width(4.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Elementos visuais",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "Escolha o que exibir nesta ou em todas as cifras",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { settingsSheetOpen = false }) {
                                    Icon(AppIcons.Close, contentDescription = "Fechar")
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )
                            ReaderVisualElement.entries.filter { it != ReaderVisualElement.Diagrams }.forEach { elem ->
                                val mode = visualModes[elem] ?: VisualVisibilityMode.Visible
                                var menuOpen by remember(elem) { mutableStateOf(false) }
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Icon(
                                        elem.icon(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            elem.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = if (mode.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            elem.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box {
                                        Surface(
                                            onClick = { menuOpen = true },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.height(34.dp),
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Icon(
                                                    if (mode.hidden) AppIcons.EyeOff else AppIcons.Eye,
                                                    contentDescription = null,
                                                    tint = if (mode.hidden) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    mode.shortLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (mode.hidden) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Icon(
                                                    AppIcons.ChevronDown,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false },
                                        ) {
                                            VisualVisibilityMode.entries.forEach { opt ->
                                                val selected = opt == mode
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            if (opt.hidden) AppIcons.EyeOff else AppIcons.Eye,
                                                            contentDescription = null,
                                                            tint = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            opt.menuLabel,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    },
                                                    onClick = {
                                                        setVisualMode(elem, opt)
                                                        menuOpen = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        "diagrams" -> {
                            val diagMode = visualModes[ReaderVisualElement.Diagrams] ?: VisualVisibilityMode.Visible
                            var diagMenuOpen by remember { mutableStateOf(false) }
                            val controlsAlpha by animateFloatAsState(
                                targetValue = if (hideDiagrams) 0.42f else 1f,
                                animationSpec = tween(220),
                                label = "DiagControlsAlpha",
                            )
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { settingsPage = "main" },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(AppIcons.Back, contentDescription = "Voltar")
                                }
                                Spacer(Modifier.width(4.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Diagramas",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "Exibição, disposição, tamanho e fixação",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { settingsSheetOpen = false }) {
                                    Icon(AppIcons.Close, contentDescription = "Fechar")
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f * chromeAlpha),
                            )

                            // 1. Exibir diagramas (mesmo seletor Visível / Nesta / Todas)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    if (hideDiagrams) AppIcons.EyeOff else AppIcons.Eye,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Exibir diagramas",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "Mostrar no topo da cifra",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Box {
                                    Surface(
                                        onClick = { diagMenuOpen = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.height(34.dp),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                if (diagMode.hidden) AppIcons.EyeOff else AppIcons.Eye,
                                                contentDescription = null,
                                                tint = if (diagMode.hidden) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                diagMode.shortLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (diagMode.hidden) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Icon(
                                                AppIcons.ChevronDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = diagMenuOpen,
                                        onDismissRequest = { diagMenuOpen = false },
                                    ) {
                                        VisualVisibilityMode.entries.forEach { opt ->
                                            val selected = opt == diagMode
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        if (opt.hidden) AppIcons.EyeOff else AppIcons.Eye,
                                                        contentDescription = null,
                                                        tint = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        opt.menuLabel,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                },
                                                onClick = {
                                                    setVisualMode(ReaderVisualElement.Diagrams, opt)
                                                    diagMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Disposição: 1 linha ou 2 linhas
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha * controlsAlpha }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    AppIcons.GridView,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    "Disposição",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(false to "1 linha", true to "2 linhas").forEach { (two, label) ->
                                        val selected = diagramTwoRows == two
                                        Surface(
                                            onClick = { if (!hideDiagrams) updateDiagramTwoRows(two) },
                                            enabled = !hideDiagrams,
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.height(34.dp),
                                        ) {
                                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Tamanho com slider interativo fino e branco (oculta o resto do menu enquanto desliza)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (draggingDiagramSlider) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                                } else {
                                    Color.Transparent
                                },
                                shadowElevation = if (draggingDiagramSlider) 10.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = if (draggingDiagramSlider) 1f else controlsAlpha },
                            ) {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Tamanho dos diagramas",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "${(diagramSizeScale * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Slider(
                                        value = diagramSizeScale,
                                        onValueChange = { v ->
                                            if (!hideDiagrams) {
                                                draggingDiagramSlider = true
                                                updateDiagramSizeScale(v)
                                            }
                                        },
                                        onValueChangeFinished = {
                                            draggingDiagramSlider = false
                                        },
                                        enabled = !hideDiagrams,
                                        valueRange = 0.75f..1.35f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp),
                                        thumb = {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shadowElevation = 3.dp,
                                                modifier = Modifier.size(16.dp),
                                            ) {}
                                        },
                                        track = { sliderState ->
                                            val fraction = ((sliderState.value - sliderState.valueRange.start) /
                                                (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                                                .coerceIn(0f, 1f)
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
                                            ) {
                                                Box(
                                                    Modifier
                                                        .fillMaxWidth(fraction)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.onSurface),
                                                )
                                            }
                                        },
                                    )
                                }
                            }

                            // 4. Fixar no topo ao rolar automaticamente
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha * controlsAlpha }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    AppIcons.Play,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Fixar na rolagem automática",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "Mantém os diagramas visíveis no topo ao rolar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = pinDiagramsOnScroll,
                                    onCheckedChange = { if (!hideDiagrams) updatePinDiagrams(it) },
                                    enabled = !hideDiagrams,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = HIGHLIGHT_ORANGE,
                                    ),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}
