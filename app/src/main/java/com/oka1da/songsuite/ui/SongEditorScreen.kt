package com.oka1da.songsuite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oka1da.songsuite.data.Chords
import com.oka1da.songsuite.data.Song
import com.oka1da.songsuite.data.SongDraft
import kotlinx.coroutines.launch

private val KEYS = listOf(
    "C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B",
    "Cm", "C#m", "Dm", "D#m", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "A#m", "Bbm", "Bm",
)

private val SECTION_PRESETS = listOf(
    "[Intro]",
    "[Primeira Parte]",
    "[Pré-Refrão]",
    "[Refrão]",
    "[Segunda Parte]",
    "[Ponte]",
    "[Solo]",
    "[Final]",
)

private val SECTION_LINE = Regex("""^\s*\[[^\]]+]\s*$""")
private val TOKEN_REGEX = Regex("""\S+""")
private val EDITOR_BLUE = Color(0xFF38BDF8)

private data class ChordSpan(val start: Int, val end: Int, val token: String)
private data class ChordSlot(val lineIndex: Int, val col: Int, val spanCols: Int)

private fun isChordAreaLine(line: String): Boolean =
    Chords.isChordLine(line) || (line.isNotEmpty() && line.all { it == ' ' })

private fun computeLineSlots(
    line: String,
    lineIndex: Int,
    maxCols: Int,
): List<ChordSlot> {
    val occupied = BooleanArray(maxCols)
    for (m in TOKEN_REGEX.findAll(line)) {
        if (Chords.isChord(m.value)) {
            for (c in m.range.first..m.range.last) {
                if (c in 0 until maxCols) occupied[c] = true
            }
        }
    }
    val slots = mutableListOf<ChordSlot>()
    var col = 0
    while (col < maxCols) {
        if (occupied[col]) {
            col++
            continue
        }
        val span = if (col + 1 < maxCols && !occupied[col + 1]) 2 else 1
        slots.add(ChordSlot(lineIndex, col, span))
        col += span
    }
    return slots
}

private fun lineRangeAt(content: String, lineIndex: Int): IntRange {
    var start = 0
    var current = 0
    while (current < lineIndex && start <= content.length) {
        val nextNl = content.indexOf('\n', start)
        if (nextNl < 0) {
            start = content.length
            break
        }
        start = nextNl + 1
        current++
    }
    val end = content.indexOf('\n', start).let { if (it < 0) content.length else it }
    return start..end
}

private fun findChordAt(content: String, cursor: Int, allowEndEdge: Boolean = true): ChordSpan? {
    if (content.isEmpty()) return null
    val safe = cursor.coerceIn(0, content.length)
    val lineStart = content.lastIndexOf('\n', (safe - 1).coerceAtLeast(0))
        .let { if (it < 0 || safe == 0) 0 else it + 1 }
    val lineEnd = content.indexOf('\n', safe).let { if (it < 0) content.length else it }
    val line = content.substring(lineStart, lineEnd)
    if (!Chords.isChordLine(line)) return null
    val rel = safe - lineStart
    for (m in TOKEN_REGEX.findAll(line)) {
        val maxRel = if (allowEndEdge) m.range.last + 1 else m.range.last
        if (rel in m.range.first..maxRel && Chords.isChord(m.value)) {
            return ChordSpan(lineStart + m.range.first, lineStart + m.range.last + 1, m.value)
        }
    }
    return null
}

private class ChordEditorTransformation(
    private val lyricColor: Color,
    private val focusedChord: TextRange?,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = buildAnnotatedString {
            val lines = text.text.split('\n')
            lines.forEachIndexed { index, line ->
                if (index > 0) append('\n')
                when {
                    SECTION_LINE.matches(line) -> {
                        withStyle(SpanStyle(color = EDITOR_BLUE, fontWeight = FontWeight.Bold)) { append(line) }
                    }
                    Chords.isChordLine(line) -> {
                        withStyle(SpanStyle(color = HIGHLIGHT_ORANGE, fontWeight = FontWeight.Bold)) { append(line) }
                    }
                    else -> {
                        withStyle(SpanStyle(color = lyricColor)) { append(line) }
                    }
                }
            }
            if (focusedChord != null) {
                val s = focusedChord.start.coerceIn(0, text.text.length)
                val e = focusedChord.end.coerceIn(s, text.text.length)
                if (e > s) {
                    addStyle(
                        SpanStyle(
                            background = HIGHLIGHT_ORANGE.copy(alpha = 0.25f),
                            color = HIGHLIGHT_ORANGE,
                            fontWeight = FontWeight.Bold,
                        ),
                        s,
                        e,
                    )
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SongEditorScreen(
    song: Song?,
    onClose: () -> Unit,
    onSave: (SongDraft) -> Unit,
    onDelete: () -> Unit,
) {
    val initial = remember(song) { song?.let(SongDraft::of) ?: SongDraft() }
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var artist by rememberSaveable { mutableStateOf(initial.artist) }
    var style by rememberSaveable { mutableStateOf(initial.style) }
    var key by rememberSaveable { mutableStateOf(initial.key) }
    var tuning by rememberSaveable { mutableStateOf(initial.tuning) }
    var bpm by rememberSaveable { mutableStateOf(initial.bpm) }
    var notes by rememberSaveable { mutableStateOf(initial.notes) }
    var duration by rememberSaveable { mutableStateOf(initial.duration) }
    var refUrl by rememberSaveable { mutableStateOf(initial.refUrl) }
    var fieldState by remember { mutableStateOf(TextFieldValue(initial.content)) }
    val content = fieldState.text
    val selectionStart = fieldState.selection.start
    val selectionEnd = fieldState.selection.end
    var editorFontSize by rememberSaveable { mutableIntStateOf(16) }
    var transposeOffset by rememberSaveable { mutableIntStateOf(0) }
    var previewMode by rememberSaveable { mutableStateOf(false) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var editorFocused by remember { mutableStateOf(false) }
    var chordMode by remember { mutableStateOf(false) }
    var selectedSlot by remember { mutableStateOf<ChordSlot?>(null) }
    var customChordPrompt by remember { mutableStateOf<ChordSlot?>(null) }
    var customChordText by remember { mutableStateOf("") }
    var tappedPastLineEnd by remember { mutableStateOf(false) }
    var lastTapLocalX by remember { mutableStateOf<Float?>(null) }
    var chordBalloonOpen by remember { mutableStateOf(false) }
    var replacingChord by remember { mutableStateOf<ChordSpan?>(null) }
    var simplifyingChord by remember { mutableStateOf<ChordSpan?>(null) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }
    val editorFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val bringIntoView = remember { BringIntoViewRequester() }
    val vScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var fieldOffsetInViewport by remember { mutableStateOf(0f to 0f) }
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)

    val draft = SongDraft(title, artist, style, key, tuning, bpm, notes, duration, refUrl, content)
    val close = { if (draft == initial) onClose() else confirmDiscard = true }
    BackHandler {
        when {
            previewMode -> previewMode = false
            showDetails -> showDetails = false
            else -> close()
        }
    }

    fun applyContentChange(next: String, cursor: Int? = null, recordUndo: Boolean = true) {
        if (next == content) {
            if (cursor != null) {
                val safe = cursor.coerceIn(0, next.length)
                fieldState = fieldState.copy(selection = TextRange(safe))
            }
            return
        }
        if (recordUndo) {
            undoStack.add(content)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        val targetCursor = (cursor ?: selectionStart).coerceIn(0, next.length)
        fieldState = TextFieldValue(next, TextRange(targetCursor))
    }

    fun insertAtCursor(snippet: String) {
        val start = selectionStart.coerceIn(0, content.length)
        val end = selectionEnd.coerceIn(start, content.length)
        val next = content.substring(0, start) + snippet + content.substring(end)
        applyContentChange(next, start + snippet.length)
    }

    fun transpose(semitones: Int) {
        if (semitones == 0) return
        applyContentChange(Chords.transpose(content, semitones, key))
        key = Chords.transposeKey(key, semitones)
        transposeOffset += semitones
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.add(content)
        val pos = prev.length.coerceAtMost(selectionStart)
        fieldState = TextFieldValue(prev, TextRange(pos))
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.add(content)
        val pos = next.length.coerceAtMost(selectionStart)
        fieldState = TextFieldValue(next, TextRange(pos))
    }

    LaunchedEffect(selectionEnd, imeBottom, textLayout) {
        val layout = textLayout ?: return@LaunchedEffect
        val safePos = selectionEnd.coerceIn(0, content.length)
        val rect = layout.getCursorRect(safePos)
        val topMarginPx = with(density) { 72.dp.toPx() }
        val bottomMarginPx = with(density) { 96.dp.toPx() }
        bringIntoView.bringIntoView(
            Rect(
                left = rect.left,
                top = (rect.top - topMarginPx).coerceAtLeast(0f),
                right = rect.right + with(density) { 24.dp.toPx() },
                bottom = rect.bottom + bottomMarginPx,
            ),
        )
    }

    val usedChords = remember(content, key) {
        val fromSong = Chords.extractChords(content, limit = 14)
        if (fromSong.isNotEmpty()) fromSong else listOf(key, "C", "D", "Em", "F", "G", "Am").distinct()
    }
    val lineAtCursor = remember(content, selectionStart) {
        val safe = selectionStart.coerceIn(0, content.length)
        val start = content.lastIndexOf('\n', (safe - 1).coerceAtLeast(0))
            .let { if (it < 0 || safe == 0) 0 else it + 1 }
        val end = content.indexOf('\n', safe).let { if (it < 0) content.length else it }
        content.substring(start, end)
    }
    val onChordLine = Chords.isChordLine(lineAtCursor)
    val clickedChord = remember(content, selectionStart, onChordLine, tappedPastLineEnd) {
        if (onChordLine) findChordAt(content, selectionStart, allowEndEdge = !tappedPastLineEnd) else null
    }
    LaunchedEffect(onChordLine, clickedChord, editorFocused, selectedSlot) {
        if ((!onChordLine && selectedSlot == null) || !editorFocused) {
            chordBalloonOpen = false
            replacingChord = null
            selectedSlot = null
        }
        if (clickedChord == null && selectedSlot == null) {
            replacingChord = null
            chordMode = false
        }
    }

    fun insertChordAtSlot(slot: ChordSlot, chord: String) {
        val range = lineRangeAt(content, slot.lineIndex)
        val lineStart = range.first
        val lineEnd = range.last
        val lineText = content.substring(lineStart, lineEnd)
        val nextLine = if (slot.col >= lineText.length) {
            lineText + " ".repeat(slot.col - lineText.length) + chord
        } else {
            val after = lineText.substring(slot.col)
            val leadingSpaces = after.takeWhile { it == ' ' }.length
            val replaceLen = chord.length.coerceAtMost(leadingSpaces)
            val suffix = if (replaceLen < chord.length && after.isNotEmpty() && after[replaceLen] != ' ') {
                " " + after.substring(replaceLen)
            } else {
                after.substring(replaceLen)
            }
            lineText.substring(0, slot.col) + chord + suffix
        }
        val next = content.substring(0, lineStart) + nextLine + content.substring(lineEnd)
        applyContentChange(next, lineStart + slot.col + chord.length)
        selectedSlot = null
        chordBalloonOpen = false
        chordMode = false
    }

    fun moveChordSpan(span: ChordSpan, delta: Int) {
        val lineStart = content.lastIndexOf('\n', (span.start - 1).coerceAtLeast(0))
            .let { if (it < 0 || span.start == 0) 0 else it + 1 }
        val lineEnd = content.indexOf('\n', span.end).let { if (it < 0) content.length else it }
        if (delta < 0) {
            if (span.start <= lineStart || content[span.start - 1] != ' ') return
            val next = buildString {
                append(content, 0, span.start - 1)
                append(span.token)
                if (span.end < lineEnd) append(' ')
                append(content, span.end, content.length)
            }
            applyContentChange(next, span.start - 1)
        } else {
            val hasTrailingSpace = span.end < lineEnd && content[span.end] == ' '
            val next = buildString {
                append(content, 0, span.start)
                append(' ')
                append(span.token)
                val afterStart = if (hasTrailingSpace) span.end + 1 else span.end
                append(content, afterStart, content.length)
            }
            applyContentChange(next, span.start + 1)
        }
    }

    fun replaceChordSpan(span: ChordSpan, newChord: String) {
        val next = content.substring(0, span.start) + newChord + content.substring(span.end)
        applyContentChange(next, span.start + newChord.length)
    }

    fun deleteChordSpan(span: ChordSpan) {
        val lineStart = content.lastIndexOf('\n', (span.start - 1).coerceAtLeast(0))
            .let { if (it < 0 || span.start == 0) 0 else it + 1 }
        val lineEnd = content.indexOf('\n', span.end).let { if (it < 0) content.length else it }
        val hasMoreAfter = span.end < lineEnd && content.substring(span.end, lineEnd).isNotBlank()
        val hasBefore = content.substring(lineStart, span.start).isNotBlank()
        val next = when {
            hasMoreAfter -> {
                // Mantém espaços para não deslocar os próximos acordes e virar campo clicável
                content.substring(0, span.start) + " ".repeat(span.token.length) + content.substring(span.end)
            }
            hasBefore -> {
                val trimStart = content.substring(lineStart, span.start).trimEnd().length + lineStart
                content.substring(0, trimStart) + content.substring(span.end)
            }
            else -> {
                // Último acorde da linha vira espaço para manter a linha de campos visível e clicável
                content.substring(0, lineStart) + " " + content.substring(lineEnd)
            }
        }
        chordMode = false
        applyContentChange(next, lineStart.coerceAtMost(next.length))
    }
    val lyricColor = MaterialTheme.colorScheme.onSurface
    val focusedChordRange = if (editorFocused && clickedChord != null) {
        TextRange(clickedChord.start, clickedChord.end)
    } else null
    val visualTransformation = remember(lyricColor, focusedChordRange) {
        ChordEditorTransformation(lyricColor, focusedChordRange)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = close) { Icon(AppIcons.Back, contentDescription = "Voltar") }
                },
                title = {
                    Column {
                        Text(
                            title.ifBlank { if (song == null) "Nova cifra" else "Editar cifra" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = listOfNotNull(
                            artist.ifBlank { null },
                            "Tom: $key",
                        ).joinToString(" · ")
                        Text(
                            sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDetails = true }) {
                        Icon(
                            AppIcons.Edit,
                            contentDescription = "Dados da música",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = { previewMode = !previewMode }) {
                        Icon(
                            AppIcons.Eye,
                            contentDescription = if (previewMode) "Voltar ao editor" else "Visualizar cifra",
                            tint = if (previewMode) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    TextButton(
                        onClick = { onSave(draft) },
                        enabled = title.isNotBlank() && artist.isNotBlank(),
                    ) {
                        Text("Salvar", fontWeight = FontWeight.Bold)
                    }
                },
            )
        },
        bottomBar = {
            if (!previewMode) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = ::undo, enabled = undoStack.isNotEmpty()) {
                            Icon(AppIcons.Undo, contentDescription = "Desfazer", modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = ::redo, enabled = redoStack.isNotEmpty()) {
                            Icon(AppIcons.Redo, contentDescription = "Refazer", modifier = Modifier.size(19.dp))
                        }
                        TextButton(onClick = { transpose(-1) }) { Text("−½") }
                        Text(
                            key,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HIGHLIGHT_ORANGE,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        TextButton(onClick = { transpose(1) }) { Text("+½") }
                        if (transposeOffset % 12 != 0) {
                            TextButton(onClick = { transpose(-transposeOffset) }) { Text("Restaurar") }
                        }
                        TextButton(onClick = { editorFontSize = (editorFontSize - 1).coerceAtLeast(11) }) { Text("A−") }
                        TextButton(onClick = { editorFontSize = (editorFontSize + 1).coerceAtMost(24) }) { Text("A+") }
                    }
                }
            }
        },
    ) { padding ->
        if (previewMode) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    buildAnnotatedString {
                        content.split('\n').forEachIndexed { idx, line ->
                            if (idx > 0) append('\n')
                            when {
                                SECTION_LINE.matches(line) -> withStyle(SpanStyle(color = EDITOR_BLUE, fontWeight = FontWeight.Bold)) { append(line) }
                                Chords.isChordLine(line) -> withStyle(SpanStyle(color = HIGHLIGHT_ORANGE, fontWeight = FontWeight.Bold)) { append(line) }
                                else -> withStyle(SpanStyle(color = lyricColor)) { append(line) }
                            }
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = editorFontSize.sp,
                    lineHeight = (editorFontSize * 1.5f).sp,
                )
            }
        } else {
            // Tela cheia clicável: acordes e campos de acorde interceptam o toque sem abrir teclado/cursor; letras editam normalmente
            val currentContent by rememberUpdatedState(content)
            val currentLayout by rememberUpdatedState(textLayout)
            val currentFieldOffset by rememberUpdatedState(fieldOffsetInViewport)
            val slotBaseColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
            val slotSelectedFill = HIGHLIGHT_ORANGE.copy(alpha = 0.26f)
            val slotSelectedStroke = HIGHLIGHT_ORANGE.copy(alpha = 0.9f)
            val edgeSlopPx = with(density) { 8.dp.toPx() }
            val touchSlopPx = with(density) { 12.dp.toPx() }
            val fallbackCharWidthPx = with(density) { (editorFontSize * 0.6f).sp.toPx().coerceAtLeast(6f) }
            fun measureCharWidth(layout: TextLayoutResult): Float {
                for (i in 0 until layout.lineCount) {
                    val s = layout.getLineStart(i)
                    val e = layout.getLineEnd(i, visibleEnd = true)
                    if (e - s >= 1) {
                        val w = kotlin.math.abs(layout.getHorizontalPosition(s + 1, true) - layout.getHorizontalPosition(s, true))
                        if (w > 2f) return w
                    }
                }
                return fallbackCharWidthPx
            }
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                val minAreaHeight = (maxHeight - 28.dp).coerceAtLeast(240.dp)
                val minFieldWidth = (maxWidth - 24.dp).coerceAtMost(340.dp)
                val maxEditorWidthPx = with(density) { (maxWidth - 24.dp).toPx().coerceAtLeast(1f) }
                val currentCharWidthPx by rememberUpdatedState(textLayout?.let(::measureCharWidth) ?: fallbackCharWidthPx)
                val currentMaxCols by rememberUpdatedState((maxEditorWidthPx / currentCharWidthPx).toInt().coerceAtLeast(24))
                Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(vScroll)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = minAreaHeight)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    val up = waitForUpOrCancellation(pass = PointerEventPass.Initial) ?: return@awaitEachGesture
                                    val moved = kotlin.math.hypot(
                                        (up.position.x - down.position.x).toDouble(),
                                        (up.position.y - down.position.y).toDouble(),
                                    )
                                    if (moved > touchSlopPx) return@awaitEachGesture
                                    val tap = up.position
                                    val layout = currentLayout ?: run {
                                        chordMode = false
                                        selectedSlot = null
                                        editorFocus.requestFocus()
                                        keyboard?.show()
                                        return@awaitEachGesture
                                    }
                                    val localX = tap.x - currentFieldOffset.first
                                    val localY = tap.y - currentFieldOffset.second
                                    val insideVertical = localY >= 0f && localY <= layout.size.height.toFloat()
                                    val visualLine = layout.getLineForVerticalPosition(localY.coerceAtLeast(0f))
                                    val visualLineStart = layout.getLineStart(visualLine).coerceIn(0, currentContent.length)
                                    val logicalLineIdx = currentContent.take(visualLineStart).count { it == '\n' }
                                    val logicalRange = lineRangeAt(currentContent, logicalLineIdx)
                                    val logicalLineText = currentContent.substring(logicalRange.first, logicalRange.last)

                                    if (insideVertical && isChordAreaLine(logicalLineText)) {
                                        val col = ((localX - layout.getLineLeft(visualLine)) / currentCharWidthPx)
                                            .toInt()
                                            .coerceAtLeast(0)
                                        val tappedChord = TOKEN_REGEX.findAll(logicalLineText)
                                            .firstOrNull { Chords.isChord(it.value) && col in it.range }
                                            ?.let {
                                                ChordSpan(
                                                    logicalRange.first + it.range.first,
                                                    logicalRange.first + it.range.last + 1,
                                                    it.value,
                                                )
                                            }
                                        if (tappedChord != null) {
                                            up.consume()
                                            selectedSlot = null
                                            chordBalloonOpen = false
                                            replacingChord = null
                                            chordMode = true
                                            editorFocused = true
                                            editorFocus.requestFocus()
                                            keyboard?.hide()
                                            fieldState = fieldState.copy(selection = TextRange(tappedChord.start))
                                            return@awaitEachGesture
                                        }
                                        val linesList = currentContent.split('\n')
                                        val nextLen = linesList.getOrNull(logicalLineIdx + 1)
                                            ?.takeIf { !isChordAreaLine(it) && !SECTION_LINE.matches(it) }
                                            ?.length ?: 0
                                        val targetCols = maxOf(logicalLineText.length, nextLen, 24).coerceAtMost(currentMaxCols)
                                        val slots = computeLineSlots(logicalLineText, logicalLineIdx, targetCols)
                                        val tappedSlot = slots.firstOrNull { col in it.col until (it.col + it.spanCols) }
                                            ?: slots.lastOrNull()
                                        if (tappedSlot != null) {
                                            up.consume()
                                            chordMode = true
                                            editorFocused = true
                                            editorFocus.requestFocus()
                                            keyboard?.hide()
                                            selectedSlot = tappedSlot
                                            chordBalloonOpen = true
                                            replacingChord = null
                                            fieldState = fieldState.copy(selection = TextRange(logicalRange.first))
                                            return@awaitEachGesture
                                        }
                                    }

                                    // Toque em letra/seção: edição de texto normal
                                    chordMode = false
                                    selectedSlot = null
                                    chordBalloonOpen = false
                                    replacingChord = null
                                    val clampedX = localX.coerceAtLeast(0f)
                                    val clampedY = localY.coerceAtLeast(0f)
                                    val pastEnd = clampedX > layout.getLineRight(visualLine) + edgeSlopPx
                                    val outsideField = tap.x < currentFieldOffset.first ||
                                        tap.x > currentFieldOffset.first + layout.size.width ||
                                        tap.y > currentFieldOffset.second + layout.size.height
                                    if (pastEnd || outsideField) {
                                        val rawOffset = when {
                                            pastEnd -> layout.getLineEnd(visualLine, visibleEnd = true)
                                            clampedX < layout.getLineLeft(visualLine) -> layout.getLineStart(visualLine)
                                            else -> layout.getOffsetForPosition(Offset(clampedX, clampedY))
                                        }.coerceIn(0, currentContent.length)
                                        editorFocus.requestFocus()
                                        keyboard?.show()
                                        fieldState = fieldState.copy(selection = TextRange(rawOffset))
                                    }
                                }
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val hideCursor = chordMode || selectedSlot != null || (editorFocused && (clickedChord != null || chordBalloonOpen || replacingChord != null))
                        val selectionColors = remember(hideCursor) {
                            if (hideCursor) {
                                TextSelectionColors(handleColor = Color.Transparent, backgroundColor = Color.Transparent)
                            } else {
                                TextSelectionColors(
                                    handleColor = HIGHLIGHT_ORANGE,
                                    backgroundColor = HIGHLIGHT_ORANGE.copy(alpha = 0.25f),
                                )
                            }
                        }
                        CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
                            BasicTextField(
                                value = fieldState,
                                readOnly = chordMode || selectedSlot != null,
                                onValueChange = { updated ->
                                    val prevText = fieldState.text
                                    if (updated.text != prevText) {
                                        tappedPastLineEnd = false
                                        lastTapLocalX = null
                                        undoStack.add(prevText)
                                        if (undoStack.size > 40) undoStack.removeAt(0)
                                        redoStack.clear()
                                    } else if (updated.selection != fieldState.selection) {
                                        val layout = currentLayout
                                        val tapX = lastTapLocalX
                                        if (layout != null && tapX != null) {
                                            val line = layout.getLineForOffset(updated.selection.start.coerceIn(0, updated.text.length))
                                            tappedPastLineEnd = tapX > layout.getLineRight(line) + edgeSlopPx
                                        } else {
                                            tappedPastLineEnd = false
                                        }
                                    }
                                    fieldState = updated
                                },
                                onTextLayout = { textLayout = it },
                                modifier = Modifier
                                    .widthIn(min = minFieldWidth)
                                    .heightIn(min = minAreaHeight)
                                    .drawBehind {
                                        val layout = textLayout ?: return@drawBehind
                                        val charW = measureCharWidth(layout)
                                        val maxCols = (maxEditorWidthPx / charW).toInt().coerceAtLeast(24)
                                        val linesList = content.split('\n')
                                        val gapPx = 1.5.dp.toPx()
                                        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                        val strokeWidth = 1.2.dp.toPx()
                                        var offset = 0
                                        linesList.forEachIndexed { idx, lineText ->
                                            if (isChordAreaLine(lineText) && offset <= content.length) {
                                                val vLine = layout.getLineForOffset(offset.coerceIn(0, content.length))
                                                val top = layout.getLineTop(vLine)
                                                val bottom = layout.getLineBottom(vLine)
                                                val lineLeft = layout.getLineLeft(vLine)
                                                val nextLen = linesList.getOrNull(idx + 1)
                                                    ?.takeIf { !isChordAreaLine(it) && !SECTION_LINE.matches(it) }
                                                    ?.length ?: 0
                                                val targetCols = maxOf(lineText.length, nextLen, 24).coerceAtMost(maxCols)
                                                val slots = computeLineSlots(lineText, idx, targetCols)
                                                val slotTop = top + (bottom - top) * 0.14f
                                                val slotHeight = (bottom - top) * 0.72f
                                                for (slot in slots) {
                                                    val left = lineLeft + slot.col * charW + gapPx
                                                    val right = lineLeft + (slot.col + slot.spanCols) * charW - gapPx
                                                    val w = right - left
                                                    if (w > 2f) {
                                                        val isSelected = selectedSlot == slot
                                                        drawRoundRect(
                                                            color = if (isSelected) slotSelectedFill else slotBaseColor,
                                                            topLeft = Offset(left, slotTop),
                                                            size = Size(w, slotHeight),
                                                            cornerRadius = corner,
                                                        )
                                                        if (isSelected) {
                                                            drawRoundRect(
                                                                color = slotSelectedStroke,
                                                                topLeft = Offset(left, slotTop),
                                                                size = Size(w, slotHeight),
                                                                cornerRadius = corner,
                                                                style = Stroke(width = strokeWidth),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            offset += lineText.length + 1
                                        }
                                    }
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInParent()
                                        fieldOffsetInViewport = pos.x to pos.y
                                    }
                                    .onFocusChanged { editorFocused = it.isFocused }
                                    .focusRequester(editorFocus)
                                    .bringIntoViewRequester(bringIntoView),
                                textStyle = TextStyle(
                                    color = lyricColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = editorFontSize.sp,
                                    lineHeight = (editorFontSize * 1.5f).sp,
                                ),
                                visualTransformation = visualTransformation,
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                cursorBrush = SolidColor(if (hideCursor) Color.Transparent else HIGHLIGHT_ORANGE),
                                decorationBox = { field ->
                                    if (content.isEmpty()) {
                                        Text(
                                            "Cole ou digite a cifra aqui...\nUse [Refrão], [Intro] para separar seções.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = editorFontSize.sp,
                                            lineHeight = (editorFontSize * 1.5f).sp,
                                        )
                                    }
                                    field()
                                },
                            )
                        }
                    }
                }

                val cursorRect = textLayout?.getCursorRect(selectionStart.coerceIn(0, content.length))
                val activeSlot = selectedSlot
                val slotAnchorY = activeSlot?.let { slot ->
                    textLayout?.let { layout ->
                        val off = lineRangeAt(content, slot.lineIndex).first.coerceIn(0, content.length)
                        val vLine = layout.getLineForOffset(off)
                        val padPx = with(density) { 14.dp.toPx() }
                        (fieldOffsetInViewport.second + padPx + layout.getLineTop(vLine) - vScroll.value).toInt()
                    }
                }
                if (editorFocused && ((activeSlot != null && slotAnchorY != null) || (onChordLine && cursorRect != null))) {
                    val padPx = with(density) { 14.dp.toPx() }
                    val anchorScreenY = slotAnchorY
                        ?: (fieldOffsetInViewport.second + padPx + (cursorRect?.top ?: 0f) - vScroll.value).toInt()
                    val anchorScreenX = (fieldOffsetInViewport.first + with(density) { 12.dp.toPx() } + (cursorRect?.left ?: 0f)).toInt()
                    val maxW = with(density) { maxWidth.roundToPx() }

                    if (chordBalloonOpen || replacingChord != null || activeSlot != null) {
                        var balloonHeight by remember { mutableIntStateOf(with(density) { 86.dp.roundToPx() }) }
                        val y = (anchorScreenY - balloonHeight - with(density) { 8.dp.roundToPx() }).coerceAtLeast(8)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .offset { IntOffset(0, y) }
                                .onGloballyPositioned { balloonHeight = it.size.height },
                        ) {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                maxLines = 2,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                usedChords.forEach { chord ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clip(CircleShape).clickable {
                                            val targetReplace = replacingChord
                                            val targetSlot = activeSlot
                                            when {
                                                targetReplace != null -> {
                                                    replaceChordSpan(targetReplace, chord)
                                                    replacingChord = null
                                                    chordMode = false
                                                }
                                                targetSlot != null -> insertChordAtSlot(targetSlot, chord)
                                                else -> {
                                                    insertAtCursor("$chord ")
                                                    chordBalloonOpen = false
                                                }
                                            }
                                        },
                                    ) {
                                        Text(
                                            chord,
                                            color = HIGHLIGHT_ORANGE,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                if (activeSlot != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.clip(CircleShape).clickable {
                                            customChordText = ""
                                            customChordPrompt = activeSlot
                                        },
                                    ) {
                                        Text(
                                            "+ Outro",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else if (clickedChord != null) {
                        var barWidth by remember { mutableIntStateOf(with(density) { 232.dp.roundToPx() }) }
                        var barHeight by remember { mutableIntStateOf(with(density) { 46.dp.roundToPx() }) }
                        val x = (anchorScreenX - barWidth / 2)
                            .coerceIn(with(density) { 12.dp.roundToPx() }, (maxW - barWidth - 12).coerceAtLeast(12))
                        val y = (anchorScreenY - barHeight - with(density) { 8.dp.roundToPx() }).coerceAtLeast(8)
                        val simplified = Chords.simplify(clickedChord.token)
                        val canSimplify = simplified != clickedChord.token
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .offset { IntOffset(x, y) }
                                .onGloballyPositioned {
                                    barWidth = it.size.width
                                    barHeight = it.size.height
                                },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { moveChordSpan(clickedChord, -1) }, modifier = Modifier.size(40.dp)) {
                                    Icon(AppIcons.ChevronLeft, contentDescription = "Mover para a esquerda", modifier = Modifier.size(22.dp))
                                }
                                IconButton(onClick = { moveChordSpan(clickedChord, 1) }, modifier = Modifier.size(40.dp)) {
                                    Icon(AppIcons.Chevron, contentDescription = "Mover para a direita", modifier = Modifier.size(22.dp))
                                }
                                if (undoStack.isNotEmpty()) {
                                    IconButton(onClick = ::undo, modifier = Modifier.size(40.dp)) {
                                        Icon(AppIcons.Undo, contentDescription = "Restaurar", modifier = Modifier.size(22.dp))
                                    }
                                }
                                IconButton(onClick = { replacingChord = clickedChord }, modifier = Modifier.size(40.dp)) {
                                    Icon(AppIcons.Swap, contentDescription = "Substituir acorde", modifier = Modifier.size(22.dp))
                                }
                                if (canSimplify) {
                                    IconButton(onClick = { simplifyingChord = clickedChord }, modifier = Modifier.size(40.dp)) {
                                        Icon(AppIcons.Simplify, contentDescription = "Simplificar acorde", modifier = Modifier.size(22.dp))
                                    }
                                }
                                IconButton(onClick = { deleteChordSpan(clickedChord) }, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        AppIcons.Trash,
                                        contentDescription = "Excluir acorde",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDetails) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDetails = false },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        ) {
            BackHandler { showDetails = false }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Dados da música",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showDetails = false }) {
                        Icon(AppIcons.Close, contentDescription = "Fechar")
                    }
                }
                Field("Música *", title, KeyboardCapitalization.Sentences) { title = it }
                Field("Artista *", artist, KeyboardCapitalization.Words) { artist = it }
                Field("Estilo", style, KeyboardCapitalization.Words) { style = it }
                Picker("Tom", key, KEYS, { it }) { key = it }
                Picker("Afinação", tuning, TUNING_IDS, ::tuningLabel) { tuning = it }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        Field("BPM", bpm, type = KeyboardType.Number) { bpm = it.filter(Char::isDigit).take(3) }
                    }
                    Box(Modifier.weight(1f)) {
                        Field("Duração (ex.: 3:45)", duration) { duration = it.take(8) }
                    }
                }
                Field("Nota rápida", notes, KeyboardCapitalization.Sentences) { notes = it.take(140) }
                Field("Link de referência", refUrl, type = KeyboardType.Uri) { refUrl = it }
                if (song != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            showDetails = false
                            confirmDelete = true
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("Excluir cifra", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    customChordPrompt?.let { slot ->
        AlertDialog(
            onDismissRequest = { customChordPrompt = null },
            title = { Text("Inserir acorde") },
            text = {
                OutlinedTextField(
                    value = customChordText,
                    onValueChange = { customChordText = it.replace("\n", "").take(16) },
                    label = { Text("Acorde (ex.: F#m7, B5(9))") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = customChordText.trim()
                        customChordPrompt = null
                        if (clean.isNotEmpty()) insertChordAtSlot(slot, clean)
                    },
                    enabled = customChordText.isNotBlank(),
                ) { Text("Inserir") }
            },
            dismissButton = {
                TextButton(onClick = { customChordPrompt = null }) { Text("Cancelar") }
            },
        )
    }

    simplifyingChord?.let { span ->
        val simple = Chords.simplify(span.token)
        AlertDialog(
            onDismissRequest = { simplifyingChord = null },
            title = { Text("Simplificar ${span.token} → $simple") },
            text = { Text("Deseja simplificar apenas este acorde ou todas as ocorrências dele na cifra?") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        simplifyingChord = null
                        replaceChordSpan(span, simple)
                    }) { Text("Apenas este") }
                    TextButton(onClick = {
                        simplifyingChord = null
                        applyContentChange(Chords.simplifyAll(content, span.token))
                    }) { Text("Todos da cifra") }
                }
            },
            dismissButton = { TextButton(onClick = { simplifyingChord = null }) { Text("Cancelar") } },
        )
    }

    if (confirmDiscard) {
        ConfirmDialog("Descartar alterações?", "O que você digitou não será salvo.", "Descartar", onClose) {
            confirmDiscard = false
        }
    }
    if (confirmDelete) {
        ConfirmDialog("Excluir cifra", "Deseja realmente excluir esta cifra?", "Excluir", onDelete) {
            confirmDelete = false
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    cap: KeyboardCapitalization = KeyboardCapitalization.None,
    type: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = cap, keyboardType = type),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun <T> Picker(label: String, value: T, options: List<T>, labelOf: (T) -> String, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = labelOf(value),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { TextButton(onClick = { open = true }) { Text("Alterar") } },
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(labelOf(option)) }, onClick = {
                    onSelect(option)
                    open = false
                })
            }
        }
    }
}
