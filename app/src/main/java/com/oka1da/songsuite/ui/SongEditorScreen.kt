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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
    LaunchedEffect(onChordLine, clickedChord, editorFocused) {
        if (!onChordLine || !editorFocused) {
            chordBalloonOpen = false
            replacingChord = null
        }
        if (clickedChord == null) {
            replacingChord = null
            chordMode = false
        }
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
        val next = if (hasMoreAfter) {
            // Mantém espaços para não deslocar os próximos acordes da linha
            content.substring(0, span.start) + " ".repeat(span.token.length) + content.substring(span.end)
        } else {
            val trimStart = content.substring(lineStart, span.start).trimEnd().length + lineStart
            content.substring(0, trimStart) + content.substring(span.end)
        }
        applyContentChange(next, span.start.coerceAtMost(next.length))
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
            // Tela cheia clicável em qualquer área (inclusive até o fim da linha de acordes); bloco centralizado com margem lateral de 12.dp
            val currentContent by rememberUpdatedState(content)
            val currentLayout by rememberUpdatedState(textLayout)
            val currentFieldOffset by rememberUpdatedState(fieldOffsetInViewport)
            val edgeSlopPx = with(density) { 8.dp.toPx() }
            val touchSlopPx = with(density) { 12.dp.toPx() }
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                val minAreaHeight = (maxHeight - 28.dp).coerceAtLeast(240.dp)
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
                                        editorFocus.requestFocus()
                                        keyboard?.show()
                                        return@awaitEachGesture
                                    }
                                    val localX = (tap.x - currentFieldOffset.first).coerceAtLeast(0f)
                                    val localY = (tap.y - currentFieldOffset.second).coerceAtLeast(0f)
                                    val line = layout.getLineForVerticalPosition(localY)
                                    val pastEnd = localX > layout.getLineRight(line) + edgeSlopPx
                                    val outsideField = tap.x < currentFieldOffset.first ||
                                        tap.x > currentFieldOffset.first + layout.size.width ||
                                        tap.y > currentFieldOffset.second + layout.size.height
                                    val rawOffset = when {
                                        pastEnd -> layout.getLineEnd(line, visibleEnd = true)
                                        localX < layout.getLineLeft(line) -> layout.getLineStart(line)
                                        else -> layout.getOffsetForPosition(Offset(localX, localY))
                                    }.coerceIn(0, currentContent.length)
                                    val tappedChord = if (!pastEnd && !outsideField) {
                                        findChordAt(currentContent, rawOffset, allowEndEdge = false)
                                    } else null
                                    tappedPastLineEnd = pastEnd
                                    if (tappedChord != null) {
                                        chordMode = true
                                        editorFocused = true
                                        editorFocus.requestFocus()
                                        keyboard?.hide()
                                        fieldState = fieldState.copy(selection = TextRange(tappedChord.start))
                                    } else {
                                        chordMode = false
                                        editorFocus.requestFocus()
                                        keyboard?.show()
                                        if (pastEnd || outsideField) {
                                            val lineStart = layout.getLineStart(line).coerceIn(0, currentContent.length)
                                            val lineEnd = layout.getLineEnd(line, visibleEnd = true).coerceIn(lineStart, currentContent.length)
                                            val lineText = currentContent.substring(lineStart, lineEnd)
                                            if (pastEnd && Chords.isChordLine(lineText)) {
                                                val charWidth = if (lineEnd > lineStart) {
                                                    ((layout.getLineRight(line) - layout.getLineLeft(line)) / (lineEnd - lineStart))
                                                        .coerceAtLeast(with(density) { 6.dp.toPx() })
                                                } else {
                                                    with(density) { (editorFontSize * 0.6f).sp.toPx() }
                                                }
                                                val spacesNeeded = ((localX - layout.getLineRight(line)) / charWidth).toInt().coerceIn(1, 36)
                                                val next = currentContent.substring(0, lineEnd) + " ".repeat(spacesNeeded) + currentContent.substring(lineEnd)
                                                fieldState = TextFieldValue(next, TextRange(lineEnd + spacesNeeded))
                                            } else {
                                                fieldState = fieldState.copy(selection = TextRange(rawOffset))
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val hideCursor = chordMode || (editorFocused && (clickedChord != null || chordBalloonOpen || replacingChord != null))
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
                                readOnly = chordMode,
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
                                    .heightIn(min = minAreaHeight)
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
                if (editorFocused && onChordLine && cursorRect != null) {
                    val padPx = with(density) { 14.dp.toPx() }
                    val cursorScreenY = (fieldOffsetInViewport.second + padPx + cursorRect.top - vScroll.value).toInt()
                    val cursorScreenX = (fieldOffsetInViewport.first + with(density) { 12.dp.toPx() } + cursorRect.left).toInt()
                    val maxW = with(density) { maxWidth.roundToPx() }

                    if (chordBalloonOpen || replacingChord != null) {
                        var balloonHeight by remember { mutableIntStateOf(with(density) { 86.dp.roundToPx() }) }
                        val y = (cursorScreenY - balloonHeight - with(density) { 8.dp.roundToPx() }).coerceAtLeast(8)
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
                                            val target = replacingChord
                                            if (target != null) {
                                                replaceChordSpan(target, chord)
                                                replacingChord = null
                                            } else {
                                                insertAtCursor("$chord ")
                                                chordBalloonOpen = false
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
                            }
                        }
                    } else if (clickedChord != null) {
                        var barWidth by remember { mutableIntStateOf(with(density) { 232.dp.roundToPx() }) }
                        var barHeight by remember { mutableIntStateOf(with(density) { 46.dp.roundToPx() }) }
                        val x = (cursorScreenX - barWidth / 2)
                            .coerceIn(with(density) { 12.dp.roundToPx() }, (maxW - barWidth - 12).coerceAtLeast(12))
                        val y = (cursorScreenY - barHeight - with(density) { 8.dp.roundToPx() }).coerceAtLeast(8)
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
                    } else {
                        val btnSize = with(density) { 36.dp.roundToPx() }
                        val x = cursorScreenX.coerceIn(with(density) { 12.dp.roundToPx() }, (maxW - btnSize - 12).coerceAtLeast(12))
                        val y = (cursorScreenY - btnSize - with(density) { 6.dp.roundToPx() }).coerceAtLeast(8)
                        Surface(
                            onClick = { chordBalloonOpen = true },
                            shape = CircleShape,
                            color = HIGHLIGHT_ORANGE,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .offset { IntOffset(x, y) }
                                .size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(AppIcons.Plus, contentDescription = "Inserir acorde", tint = Color.White, modifier = Modifier.size(18.dp))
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
