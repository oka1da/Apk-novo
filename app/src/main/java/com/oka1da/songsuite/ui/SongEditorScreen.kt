package com.oka1da.songsuite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oka1da.songsuite.data.Chords
import com.oka1da.songsuite.data.Song
import com.oka1da.songsuite.data.SongDraft
import kotlinx.coroutines.delay

private val KEYS = listOf(
    "C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B",
    "Cm", "C#m", "Dm", "D#m", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "A#m", "Bbm", "Bm",
)

private val SECTION_LINE = Regex("""^\s*\[[^\]]+]\s*$""")
private val TOKEN_REGEX = Regex("""\S+""")
private val EDITOR_BLUE = Color(0xFF38BDF8)
private const val LINE_SENTINEL = "\u200B"

private data class ChordSelection(
    val lineIndex: Int,
    val colStart: Int,
    val colEnd: Int,
    val token: String,
)

private data class ChordTarget(
    val lineIndex: Int,
    val col: Int,
    val tapX: Float,
)

private enum class FooterPopup { Key, Capo }

private fun isChordAreaLine(line: String): Boolean =
    Chords.isChordLine(line) || (line.isNotEmpty() && line.all { it == ' ' })

private fun isChordAreaAt(lines: List<String>, index: Int): Boolean {
    val line = lines.getOrNull(index) ?: return false
    if (isChordAreaLine(line)) return true
    if (line.isBlank()) {
        val next = lines.getOrNull(index + 1) ?: return false
        if (next.isNotBlank() && !SECTION_LINE.matches(next) && !Chords.isChordLine(next)) {
            return true
        }
    }
    return false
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
    var content by rememberSaveable {
        mutableStateOf(
            initial.content
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace('\u00a0', ' ')
                .replace("\t", "  "),
        )
    }

    var editorFontSizeFloat by rememberSaveable { mutableFloatStateOf(16f) }
    val editorFontSize = editorFontSizeFloat.toInt().coerceIn(12, 20)
    var zoomBadgeTrigger by remember { mutableIntStateOf(0) }
    var showZoomBadge by remember { mutableStateOf(false) }
    var transposeOffset by rememberSaveable { mutableIntStateOf(0) }
    var capo by rememberSaveable { mutableIntStateOf(0) }
    var activeFooterPopup by remember { mutableStateOf<FooterPopup?>(null) }
    var previewMode by rememberSaveable { mutableStateOf(false) }
    var showDetails by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(zoomBadgeTrigger) {
        if (zoomBadgeTrigger > 0) {
            showZoomBadge = true
            delay(1100)
            showZoomBadge = false
        }
    }

    var selectedChord by remember { mutableStateOf<ChordSelection?>(null) }
    var selectedBarAnchorX by remember { mutableStateOf<Int?>(null) }
    var chordTarget by remember { mutableStateOf<ChordTarget?>(null) }
    var chordBalloonOpen by remember { mutableStateOf(false) }
    var replacingChord by remember { mutableStateOf<ChordSelection?>(null) }
    var simplifyingChord by remember { mutableStateOf<ChordSelection?>(null) }
    var customChordPromptTarget by remember { mutableStateOf<ChordTarget?>(null) }
    var customChordPromptReplace by remember { mutableStateOf<ChordSelection?>(null) }
    var customChordText by remember { mutableStateOf("") }

    var focusedTextLineIndex by remember { mutableStateOf<Int?>(null) }
    var pendingFocus by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }
    val lineTops = remember { mutableStateMapOf<Int, Float>() }
    val lineHeights = remember { mutableStateMapOf<Int, Float>() }
    val lineLayouts = remember { mutableStateMapOf<Int, TextLayoutResult>() }

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val vScroll = rememberScrollState()
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val textMeasurer = rememberTextMeasurer()

    val lines = remember(content) { content.split('\n') }

    fun dismissChordOverlays() {
        selectedChord = null
        selectedBarAnchorX = null
        chordTarget = null
        chordBalloonOpen = false
        replacingChord = null
    }

    val draft = SongDraft(title, artist, style, key, tuning, bpm, notes, duration, refUrl, content)
    val hasChanges = draft != initial
    val close = { if (!hasChanges) onClose() else confirmDiscard = true }
    BackHandler {
        when {
            previewMode -> previewMode = false
            showDetails -> showDetails = false
            activeFooterPopup != null -> activeFooterPopup = null
            chordBalloonOpen || replacingChord != null -> {
                chordBalloonOpen = false
                replacingChord = null
            }
            selectedChord != null || chordTarget != null -> dismissChordOverlays()
            else -> close()
        }
    }

    fun applyContentChange(next: String, recordUndo: Boolean = true) {
        if (next == content) return
        if (recordUndo) {
            undoStack.add(content)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        content = next
    }

    fun updateLine(lineIndex: Int, newLine: String, recordUndo: Boolean = true) {
        val mutable = lines.toMutableList()
        if (lineIndex !in mutable.indices) return
        mutable[lineIndex] = newLine
        applyContentChange(mutable.joinToString("\n"), recordUndo)
    }

    fun transpose(semitones: Int) {
        if (semitones == 0) return
        dismissChordOverlays()
        applyContentChange(Chords.transpose(content, semitones, key))
        key = Chords.transposeKey(key, semitones)
        transposeOffset += semitones
    }

    fun setCapo(targetCapo: Int) {
        val clamped = targetCapo.coerceIn(0, 11)
        val delta = clamped - capo
        if (delta == 0) return
        dismissChordOverlays()
        applyContentChange(Chords.transpose(content, -delta, key))
        capo = clamped
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.add(content)
        content = prev
        // Se um acorde estava selecionado, tenta revalidar na mesma linha
        val sel = selectedChord
        if (sel != null) {
            val prevLines = prev.split('\n')
            val line = prevLines.getOrNull(sel.lineIndex)
            val refreshed = line?.let { l ->
                TOKEN_REGEX.findAll(l).firstOrNull { it.value == sel.token }?.let { m ->
                    ChordSelection(sel.lineIndex, m.range.first, m.range.last + 1, m.value)
                }
            }
            selectedChord = refreshed
        }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.add(content)
        content = next
        dismissChordOverlays()
    }

    val usedChords = remember(content, key) {
        val fromSong = Chords.extractChords(content, limit = 14)
        if (fromSong.isNotEmpty()) fromSong else listOf(key, "C", "D", "Em", "F", "G", "Am").distinct()
    }

    fun insertChordAtTarget(target: ChordTarget, chord: String) {
        val lineText = lines.getOrNull(target.lineIndex) ?: return
        val trimmed = lineText.trimEnd(' ')
        val col = target.col.coerceAtLeast(0)
        val nextLine = if (col >= trimmed.length) {
            val pad = (col - trimmed.length).let { diff ->
                if (diff == 0 && trimmed.isNotEmpty()) 1 else diff
            }
            trimmed + " ".repeat(pad) + chord
        } else {
            val prefix = trimmed.substring(0, col)
            val needsLeadingSpace = prefix.isNotEmpty() && prefix.last() != ' '
            val insertToken = if (needsLeadingSpace) " $chord" else chord
            val after = trimmed.substring(col)
            val leadingSpaces = after.takeWhile { it == ' ' }.length
            val replaceLen = insertToken.length.coerceAtMost(leadingSpaces)
            val remainder = after.substring(replaceLen)
            val suffix = if (remainder.isNotEmpty() && remainder.first() != ' ') " $remainder" else remainder
            prefix + insertToken + suffix
        }
        updateLine(target.lineIndex, nextLine)
        dismissChordOverlays()
    }

    fun moveChordSelection(sel: ChordSelection, delta: Int, maxCols: Int) {
        val line = lines.getOrNull(sel.lineIndex) ?: return
        if (sel.colStart < 0 || sel.colEnd > line.length) return
        if (delta < 0) {
            if (sel.colStart <= 0 || line[sel.colStart - 1] != ' ') return
            val nextLine = buildString {
                append(line, 0, sel.colStart - 1)
                append(sel.token)
                if (sel.colEnd < line.length) append(' ')
                append(line, sel.colEnd, line.length)
            }
            updateLine(sel.lineIndex, nextLine)
            selectedChord = sel.copy(colStart = sel.colStart - 1, colEnd = sel.colEnd - 1)
        } else {
            if (sel.colEnd >= maxCols) return
            val hasTrailingSpace = sel.colEnd < line.length && line[sel.colEnd] == ' '
            val nextLine = buildString {
                append(line, 0, sel.colStart)
                append(' ')
                append(sel.token)
                val afterStart = if (hasTrailingSpace) sel.colEnd + 1 else sel.colEnd
                append(line, afterStart, line.length)
            }
            updateLine(sel.lineIndex, nextLine)
            selectedChord = sel.copy(colStart = sel.colStart + 1, colEnd = sel.colEnd + 1)
        }
    }

    fun replaceChordSelection(sel: ChordSelection, newChord: String) {
        val line = lines.getOrNull(sel.lineIndex) ?: return
        if (sel.colStart < 0 || sel.colEnd > line.length) return
        val after = line.substring(sel.colEnd)
        val diff = newChord.length - sel.token.length
        val adjustedAfter = when {
            diff < 0 && after.isNotBlank() -> " ".repeat(-diff) + after
            diff > 0 -> {
                val removableSpaces = after.takeWhile { it == ' ' }.length
                val remove = diff.coerceAtMost((removableSpaces - 1).coerceAtLeast(0))
                after.substring(remove)
            }
            else -> after
        }
        val nextLine = line.substring(0, sel.colStart) + newChord + adjustedAfter
        updateLine(sel.lineIndex, nextLine)
        replacingChord = null
        selectedChord = null
    }

    fun deleteChordSelection(sel: ChordSelection) {
        val line = lines.getOrNull(sel.lineIndex) ?: return
        if (sel.colStart < 0 || sel.colEnd > line.length) return
        val hasMoreAfter = sel.colEnd < line.length && line.substring(sel.colEnd).isNotBlank()
        val hasBefore = line.substring(0, sel.colStart).isNotBlank()
        val nextLine = when {
            hasMoreAfter -> line.substring(0, sel.colStart) + " ".repeat(sel.token.length) + line.substring(sel.colEnd)
            hasBefore -> line.substring(0, sel.colStart).trimEnd()
            else -> " "
        }
        updateLine(sel.lineIndex, nextLine)
        selectedChord = null
    }

    val lyricColor = MaterialTheme.colorScheme.onSurface
    val editorTextStyle = remember(editorFontSize, lyricColor) {
        TextStyle(
            color = lyricColor,
            fontFamily = FontFamily.Monospace,
            fontSize = editorFontSize.sp,
            lineHeight = (editorFontSize * 1.5f).sp,
            letterSpacing = 0.sp,
        )
    }
    val lineHeightDp = with(density) { (editorFontSize * 1.5f).sp.toDp() }
    val spaceWidthPx = remember(editorTextStyle, density) {
        val style = editorTextStyle.copy(fontWeight = FontWeight.Bold)
        val w2 = textMeasurer.measure(text = "MM", style = style).size.width
        val w12 = textMeasurer.measure(text = "M          M", style = style).size.width
        ((w12 - w2) / 10f).coerceAtLeast(with(density) { 4.dp.toPx() })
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
                    IconButton(onClick = {
                        dismissChordOverlays()
                        focusManager.clearFocus(force = true)
                        keyboard?.hide()
                        previewMode = !previewMode
                    }) {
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
                        Text(
                            "Salvar",
                            fontWeight = FontWeight.Bold,
                            color = if (hasChanges && title.isNotBlank() && artist.isNotBlank()) {
                                HIGHLIGHT_ORANGE
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!previewMode) {
                Column(Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = activeFooterPopup != null,
                        enter = fadeIn() + slideInVertically { it / 3 },
                        exit = fadeOut() + slideOutVertically { it / 3 },
                    ) {
                        val popup = activeFooterPopup
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                shadowElevation = 8.dp,
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (popup == FooterPopup.Key) {
                                        TextButton(onClick = { transpose(-1) }) {
                                            Text("−½", fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            key,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = HIGHLIGHT_ORANGE,
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        )
                                        TextButton(onClick = { transpose(1) }) {
                                            Text("+½", fontWeight = FontWeight.SemiBold)
                                        }
                                        if (transposeOffset % 12 != 0) {
                                            TextButton(onClick = { transpose(-transposeOffset) }) {
                                                Text("Restaurar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    } else if (popup == FooterPopup.Capo) {
                                        TextButton(
                                            onClick = { setCapo(capo - 1) },
                                            enabled = capo > 0,
                                        ) {
                                            Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }
                                        Text(
                                            if (capo == 0) "Sem capo" else "${capo}ª casa",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (capo > 0) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        )
                                        TextButton(
                                            onClick = { setCapo(capo + 1) },
                                            enabled = capo < 11,
                                        ) {
                                            Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }
                                        if (capo > 0) {
                                            TextButton(onClick = { setCapo(0) }) {
                                                Text("Restaurar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { activeFooterPopup = null },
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
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = ::undo, enabled = undoStack.isNotEmpty()) {
                                Icon(AppIcons.Undo, contentDescription = "Desfazer", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = ::redo, enabled = redoStack.isNotEmpty()) {
                                Icon(AppIcons.Redo, contentDescription = "Refazer", modifier = Modifier.size(20.dp))
                            }
                            val keyActive = activeFooterPopup == FooterPopup.Key || transposeOffset % 12 != 0
                            Surface(
                                onClick = {
                                    activeFooterPopup = if (activeFooterPopup == FooterPopup.Key) null else FooterPopup.Key
                                },
                                shape = CircleShape,
                                color = if (keyActive) {
                                    HIGHLIGHT_ORANGE.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Tom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        key,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = HIGHLIGHT_ORANGE,
                                    )
                                }
                            }
                            val capoActive = activeFooterPopup == FooterPopup.Capo || capo > 0
                            Surface(
                                onClick = {
                                    activeFooterPopup = if (activeFooterPopup == FooterPopup.Capo) null else FooterPopup.Capo
                                },
                                shape = CircleShape,
                                color = if (capoActive) {
                                    HIGHLIGHT_ORANGE.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Capo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (capo > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (capo > 0) {
                                        Text(
                                            "${capo}ª",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = HIGHLIGHT_ORANGE,
                                        )
                                    }
                                }
                            }
                        }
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
                    .pinchZoom { zoom ->
                        val next = (editorFontSizeFloat * zoom).coerceIn(12f, 20f)
                        if (next != editorFontSizeFloat) {
                            editorFontSizeFloat = next
                            zoomBadgeTrigger++
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    buildAnnotatedString {
                        lines.forEachIndexed { idx, line ->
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
                AnimatedVisibility(
                    visible = showZoomBadge,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 6.dp,
                    ) {
                        Text(
                            "${editorFontSize}px",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = HIGHLIGHT_ORANGE,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        } else {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .pinchZoom { zoom ->
                        val next = (editorFontSizeFloat * zoom).coerceIn(12f, 20f)
                        if (next != editorFontSizeFloat) {
                            editorFontSizeFloat = next
                            zoomBadgeTrigger++
                        }
                    },
            ) {
                val hPadDp = 16.dp
                val vPadDp = 14.dp
                val hPadPx = with(density) { hPadDp.toPx() }
                val vPadPx = with(density) { vPadDp.toPx() }
                val minAreaHeight = (maxHeight - vPadDp * 2).coerceAtLeast(240.dp)
                val usableWidthPx = with(density) { (maxWidth - hPadDp * 2).toPx().coerceAtLeast(1f) }
                val maxCols = (usableWidthPx / spaceWidthPx).toInt().coerceAtLeast(48)
                val maxW = with(density) { maxWidth.roundToPx() }
                val maxH = with(density) { maxHeight.roundToPx() }

                Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(vScroll)
                        .padding(horizontal = hPadDp, vertical = vPadDp),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = minAreaHeight),
                    ) {
                        lines.forEachIndexed { index, lineText ->
                            val isChordRow = isChordAreaAt(lines, index) && focusedTextLineIndex != index
                            if (isChordRow) {
                                ChordAreaRow(
                                    lineIndex = index,
                                    lineText = lineText,
                                    selectedChord = selectedChord?.takeIf { it.lineIndex == index },
                                    activeTarget = chordTarget?.takeIf { it.lineIndex == index },
                                    textStyle = editorTextStyle,
                                    lineHeightDp = lineHeightDp,
                                    spaceWidthPx = spaceWidthPx,
                                    maxCols = maxCols,
                                    onPositioned = { topY, heightPx ->
                                        lineTops[index] = topY
                                        lineHeights[index] = heightPx
                                    },
                                    onTextLayout = { layout -> lineLayouts[index] = layout },
                                    onTapChord = { chord ->
                                        focusManager.clearFocus(force = true)
                                        keyboard?.hide()
                                        focusedTextLineIndex = null
                                        selectedChord = chord
                                        val layout = lineLayouts[index]
                                        val layoutLen = layout?.layoutInput?.text?.length ?: 0
                                        val centerPx = if (layout != null && chord.colStart in 0 until layoutLen) {
                                            val left = layout.getBoundingBox(chord.colStart).left
                                            val right = layout.getBoundingBox((chord.colEnd - 1).coerceIn(chord.colStart, layoutLen - 1)).right
                                            (left + right) / 2f
                                        } else {
                                            ((chord.colStart + chord.colEnd) / 2f) * spaceWidthPx
                                        }
                                        selectedBarAnchorX = (hPadPx + centerPx).toInt()
                                        chordTarget = null
                                        chordBalloonOpen = false
                                        replacingChord = null
                                    },
                                    onTapEmpty = { col, tapX ->
                                        focusManager.clearFocus(force = true)
                                        keyboard?.hide()
                                        focusedTextLineIndex = null
                                        selectedChord = null
                                        chordTarget = ChordTarget(index, col, tapX)
                                        chordBalloonOpen = false
                                        replacingChord = null
                                    },
                                )
                            } else {
                                TextAreaRow(
                                    lineIndex = index,
                                    lineText = lineText,
                                    isOnlyEmptyLine = lines.size == 1 && lineText.isEmpty(),
                                    textStyle = editorTextStyle,
                                    lyricColor = lyricColor,
                                    lineHeightDp = lineHeightDp,
                                    imeBottom = imeBottom,
                                    pendingFocusCol = pendingFocus?.takeIf { it.first == index }?.second,
                                    onPendingFocusConsumed = { pendingFocus = null },
                                    onPositioned = { topY, heightPx ->
                                        lineTops[index] = topY
                                        lineHeights[index] = heightPx
                                    },
                                    onFocusChanged = { focused ->
                                        if (focused) {
                                            focusedTextLineIndex = index
                                            dismissChordOverlays()
                                        } else if (focusedTextLineIndex == index) {
                                            focusedTextLineIndex = null
                                        }
                                    },
                                    onTextChange = { updated ->
                                        if ('\n' in updated) {
                                            val parts = updated.split('\n')
                                            val mutable = lines.toMutableList()
                                            mutable.removeAt(index)
                                            mutable.addAll(index, parts)
                                            applyContentChange(mutable.joinToString("\n"))
                                            pendingFocus = (index + parts.lastIndex) to parts.last().length
                                        } else {
                                            updateLine(index, updated)
                                        }
                                    },
                                    onBackspaceAtStart = {
                                        if (index > 0) {
                                            val mutable = lines.toMutableList()
                                            val prevLine = mutable[index - 1]
                                            if (lineText.isEmpty()) {
                                                mutable.removeAt(index)
                                                applyContentChange(mutable.joinToString("\n"))
                                                if (!isChordAreaLine(prevLine)) {
                                                    pendingFocus = (index - 1) to prevLine.length
                                                } else {
                                                    focusManager.clearFocus(force = true)
                                                    keyboard?.hide()
                                                }
                                            } else if (!isChordAreaLine(prevLine)) {
                                                val joinCol = prevLine.length
                                                mutable[index - 1] = prevLine + lineText
                                                mutable.removeAt(index)
                                                applyContentChange(mutable.joinToString("\n"))
                                                pendingFocus = (index - 1) to joinCol
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .pointerInput(lines.size) {
                                    detectTapGestures {
                                        dismissChordOverlays()
                                        val lastIdx = lines.lastIndex
                                        if (lastIdx >= 0 && !isChordAreaLine(lines[lastIdx])) {
                                            pendingFocus = lastIdx to lines[lastIdx].length
                                        } else {
                                            focusManager.clearFocus(force = true)
                                            keyboard?.hide()
                                        }
                                    }
                                },
                        )
                    }
                }

                // Overlays flutuantes da área de acordes (posicionados abaixo do acorde / área clicada)
                val activeSel = selectedChord
                val activeTarget = chordTarget
                val activeLineIdx = replacingChord?.lineIndex ?: activeSel?.lineIndex ?: activeTarget?.lineIndex
                val rowTop = activeLineIdx?.let { lineTops[it] }

                if (activeLineIdx != null && rowTop != null) {
                    val rowHeight = lineHeights[activeLineIdx] ?: with(density) { lineHeightDp.toPx() }
                    val anchorTopY = (vPadPx + rowTop - vScroll.value).toInt()
                    val anchorBottomY = (vPadPx + rowTop + rowHeight - vScroll.value).toInt()
                    val gapPx = with(density) { 6.dp.roundToPx() }
                    val layoutForLine = lineLayouts[activeLineIdx]
                    val lineLen = lines.getOrNull(activeLineIdx)?.length ?: 0

                    fun chordCenterPx(colStart: Int, colEnd: Int): Float {
                        val layoutLen = layoutForLine?.layoutInput?.text?.length ?: 0
                        if (layoutForLine != null && colStart in 0 until layoutLen) {
                            val left = layoutForLine.getBoundingBox(colStart).left
                            val right = layoutForLine.getBoundingBox((colEnd - 1).coerceIn(colStart, layoutLen - 1)).right
                            return (left + right) / 2f
                        }
                        return ((colStart + colEnd) / 2f) * spaceWidthPx
                    }

                    fun targetCenterPx(target: ChordTarget): Float {
                        val boxW = with(density) { 20.dp.toPx() }
                        val padH = with(density) { 3.dp.toPx() }
                        val x = (target.tapX - padH).coerceIn(0f, (usableWidthPx - boxW).coerceAtLeast(0f))
                        return x + boxW / 2f
                    }

                    val nextLineText = lines.getOrNull(activeLineIdx + 1)
                    val hasLyricBelow = nextLineText != null && nextLineText.isNotBlank() && !isChordAreaLine(nextLineText)
                    val lyricBelowOffset = if (hasLyricBelow) {
                        (lineHeights[activeLineIdx + 1] ?: with(density) { lineHeightDp.toPx() }).toInt()
                    } else 0

                    fun placeBelowOrAbove(overlayHeight: Int): Int {
                        val belowY = anchorBottomY + lyricBelowOffset + gapPx
                        return if (belowY + overlayHeight <= maxH - 8) {
                            belowY.coerceAtLeast(8)
                        } else {
                            (anchorTopY - overlayHeight - gapPx).coerceAtLeast(8)
                        }
                    }

                    val anchorScreenX = when {
                        replacingChord != null -> selectedBarAnchorX ?: (hPadPx + chordCenterPx(replacingChord!!.colStart, replacingChord!!.colEnd)).toInt()
                        activeSel != null -> selectedBarAnchorX ?: (hPadPx + chordCenterPx(activeSel.colStart, activeSel.colEnd)).toInt()
                        activeTarget != null -> (hPadPx + targetCenterPx(activeTarget)).toInt()
                        else -> hPadPx.toInt()
                    }

                    if (chordBalloonOpen || replacingChord != null) {
                        var balloonHeight by remember { mutableIntStateOf(with(density) { 104.dp.roundToPx() }) }
                        val y = placeBelowOrAbove(balloonHeight)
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
                            Column(Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 10.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        if (replacingChord != null) "Substituir acorde" else "Inserir acorde",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { dismissChordOverlays() },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            AppIcons.Close,
                                            contentDescription = "Fechar",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.padding(end = 6.dp),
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
                                                when {
                                                    targetReplace != null -> replaceChordSelection(targetReplace, chord)
                                                    activeTarget != null -> insertChordAtTarget(activeTarget, chord)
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
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.clip(CircleShape).clickable {
                                            customChordText = ""
                                            if (replacingChord != null) {
                                                customChordPromptReplace = replacingChord
                                                customChordPromptTarget = null
                                            } else if (activeTarget != null) {
                                                customChordPromptTarget = activeTarget
                                                customChordPromptReplace = null
                                            }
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
                    } else if (activeSel != null) {
                        var barWidth by remember { mutableIntStateOf(with(density) { 268.dp.roundToPx() }) }
                        var barHeight by remember { mutableIntStateOf(with(density) { 46.dp.roundToPx() }) }
                        val x = (anchorScreenX - barWidth / 2)
                            .coerceIn(with(density) { 12.dp.roundToPx() }, (maxW - barWidth - 12).coerceAtLeast(12))
                        val y = placeBelowOrAbove(barHeight)
                        val simplified = Chords.simplify(activeSel.token)
                        val canSimplify = simplified != activeSel.token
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
                                IconButton(
                                    onClick = { moveChordSelection(activeSel, -1, maxCols) },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(AppIcons.ChevronLeft, contentDescription = "Mover para a esquerda", modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = { moveChordSelection(activeSel, 1, maxCols) },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(AppIcons.Chevron, contentDescription = "Mover para a direita", modifier = Modifier.size(22.dp))
                                }
                                if (undoStack.isNotEmpty()) {
                                    IconButton(onClick = ::undo, modifier = Modifier.size(40.dp)) {
                                        Icon(AppIcons.Undo, contentDescription = "Restaurar", modifier = Modifier.size(22.dp))
                                    }
                                }
                                IconButton(onClick = { replacingChord = activeSel }, modifier = Modifier.size(40.dp)) {
                                    Icon(AppIcons.Swap, contentDescription = "Substituir acorde", modifier = Modifier.size(22.dp))
                                }
                                if (canSimplify) {
                                    IconButton(onClick = { simplifyingChord = activeSel }, modifier = Modifier.size(40.dp)) {
                                        Icon(AppIcons.Simplify, contentDescription = "Simplificar acorde", modifier = Modifier.size(22.dp))
                                    }
                                }
                                IconButton(onClick = { deleteChordSelection(activeSel) }, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        AppIcons.Trash,
                                        contentDescription = "Excluir acorde",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                IconButton(onClick = { dismissChordOverlays() }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        AppIcons.Close,
                                        contentDescription = "Fechar",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    } else if (activeTarget != null) {
                        val pillSizePx = with(density) { 32.dp.roundToPx() }
                        val closeGap = with(density) { 4.dp.roundToPx() }
                        val edgePad = with(density) { 4.dp.roundToPx() }
                        val x = (anchorScreenX - pillSizePx / 2)
                            .coerceIn(edgePad, (maxW - pillSizePx - edgePad).coerceAtLeast(edgePad))
                        val y = if (anchorTopY - pillSizePx - closeGap >= 8) {
                            anchorTopY - pillSizePx - closeGap
                        } else {
                            (anchorBottomY + closeGap).coerceAtMost((maxH - pillSizePx - 8).coerceAtLeast(8))
                        }
                        val currentActiveTarget by rememberUpdatedState(activeTarget)
                        val currentLines by rememberUpdatedState(lines)
                        val currentSpaceW by rememberUpdatedState(spaceWidthPx)
                        val currentMaxC by rememberUpdatedState(maxCols)
                        val currentUsableW by rememberUpdatedState(usableWidthPx)
                        Surface(
                            onClick = { chordBalloonOpen = true },
                            shape = RoundedCornerShape(10.dp),
                            color = HIGHLIGHT_ORANGE,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .offset { IntOffset(x, y) }
                                .size(32.dp)
                                .pointerInput(activeTarget.lineIndex) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val cur = currentActiveTarget
                                        val nextTapX = (cur.tapX + dragAmount).coerceIn(0f, currentUsableW)
                                        val text = currentLines.getOrNull(cur.lineIndex).orEmpty()
                                        val trimmed = text.trimEnd(' ')
                                        val layout = lineLayouts[cur.lineIndex]
                                        val layoutLen = layout?.layoutInput?.text?.length ?: 0
                                        val nextCol = when {
                                            trimmed.isEmpty() -> (nextTapX / currentSpaceW).toInt()
                                            layout != null && trimmed.length <= layoutLen -> {
                                                val lastRight = layout.getBoundingBox(trimmed.length - 1).right
                                                if (nextTapX <= lastRight) {
                                                    layout.getOffsetForPosition(Offset(nextTapX.coerceAtLeast(0f), 0f)).coerceIn(0, trimmed.length)
                                                } else {
                                                    trimmed.length + ((nextTapX - lastRight) / currentSpaceW).toInt().coerceAtLeast(1)
                                                }
                                            }
                                            else -> (nextTapX / currentSpaceW).toInt()
                                        }.coerceIn(0, currentMaxC)
                                        val snappedX = when {
                                            trimmed.isEmpty() -> nextCol * currentSpaceW
                                            layout != null && trimmed.length <= layoutLen -> {
                                                if (nextCol < trimmed.length) {
                                                    layout.getBoundingBox(nextCol).left
                                                } else {
                                                    val lastRight = layout.getBoundingBox(trimmed.length - 1).right
                                                    lastRight + (nextCol - trimmed.length) * currentSpaceW
                                                }
                                            }
                                            else -> nextCol * currentSpaceW
                                        }
                                        chordTarget = cur.copy(col = nextCol, tapX = snappedX)
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    AppIcons.Plus,
                                    contentDescription = "Inserir acorde",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showZoomBadge,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 6.dp,
                    ) {
                        Text(
                            "${editorFontSize}px",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = HIGHLIGHT_ORANGE,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }

    if (showDetails) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetBg = MaterialTheme.colorScheme.surfaceContainer
        ModalBottomSheet(
            onDismissRequest = { showDetails = false },
            sheetState = sheetState,
            dragHandle = null,
            containerColor = sheetBg,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            contentWindowInsets = { WindowInsets(0) },
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        ) {
            BackHandler { showDetails = false }
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Field("Música *", title, KeyboardCapitalization.Sentences, placeholder = "Nome da música") { title = it }
                        Field("Artista *", artist, KeyboardCapitalization.Words, placeholder = "Nome do artista") { artist = it }
                        Field("Estilo", style, KeyboardCapitalization.Words, placeholder = "Ex.: Rock, Sertanejo, MPB") { style = it }
                        ChipPicker("Tom", key, KEYS, { it }) { key = it }
                        ChipPicker("Afinação", tuning, TUNING_IDS, ::tuningLabel) { tuning = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.weight(1f)) {
                                Field("BPM", bpm, type = KeyboardType.Number, placeholder = "120") { bpm = it.filter(Char::isDigit).take(3) }
                            }
                            Box(Modifier.weight(1f)) {
                                Field("Duração", duration, placeholder = "3:45") { duration = it.take(8) }
                            }
                        }
                        Field("Nota rápida", notes, KeyboardCapitalization.Sentences, placeholder = "Anotação curta sobre a música") { notes = it.take(140) }
                        Field("Link de referência", refUrl, type = KeyboardType.Uri, placeholder = "https://...") { refUrl = it }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showDetails = false },
                            enabled = title.isNotBlank() && artist.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HIGHLIGHT_ORANGE,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("Salvar dados", fontWeight = FontWeight.Bold)
                        }
                        if (song != null) {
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
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(sheetBg, sheetBg.copy(alpha = 0f)),
                                ),
                            ),
                    )
                }
            }
        }
    }

    if (customChordPromptTarget != null || customChordPromptReplace != null) {
        val isReplace = customChordPromptReplace != null
        AlertDialog(
            onDismissRequest = {
                customChordPromptTarget = null
                customChordPromptReplace = null
            },
            title = { Text(if (isReplace) "Substituir acorde" else "Inserir acorde") },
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
                        val t = customChordPromptTarget
                        val r = customChordPromptReplace
                        customChordPromptTarget = null
                        customChordPromptReplace = null
                        if (clean.isNotEmpty()) {
                            when {
                                r != null -> replaceChordSelection(r, clean)
                                t != null -> insertChordAtTarget(t, clean)
                            }
                        }
                    },
                    enabled = customChordText.isNotBlank(),
                ) { Text(if (isReplace) "Substituir" else "Inserir") }
            },
            dismissButton = {
                TextButton(onClick = {
                    customChordPromptTarget = null
                    customChordPromptReplace = null
                }) { Text("Cancelar") }
            },
        )
    }

    simplifyingChord?.let { sel ->
        val simple = Chords.simplify(sel.token)
        AlertDialog(
            onDismissRequest = { simplifyingChord = null },
            title = { Text("Simplificar ${sel.token} → $simple") },
            text = { Text("Deseja simplificar apenas este acorde ou todas as ocorrências dele na cifra?") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        simplifyingChord = null
                        replaceChordSelection(sel, simple)
                    }) { Text("Apenas este") }
                    TextButton(onClick = {
                        simplifyingChord = null
                        selectedChord = null
                        applyContentChange(Chords.simplifyAll(content, sel.token))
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

/**
 * Área 1 — Linha de acordes:
 * Ocupa toda a largura horizontal, clicável do início ao fim.
 * Nunca abre o teclado nem exibe cursor; acende o acorde clicado ou abre o ponto de inserção.
 */
@Composable
private fun ChordAreaRow(
    lineIndex: Int,
    lineText: String,
    selectedChord: ChordSelection?,
    activeTarget: ChordTarget?,
    textStyle: TextStyle,
    lineHeightDp: Dp,
    spaceWidthPx: Float,
    maxCols: Int,
    onPositioned: (Float, Float) -> Unit,
    onTextLayout: (TextLayoutResult) -> Unit,
    onTapChord: (ChordSelection) -> Unit,
    onTapEmpty: (Int, Float) -> Unit,
) {
    val currentLineText by rememberUpdatedState(lineText)
    val currentSpaceWidth by rememberUpdatedState(spaceWidthPx)
    val currentMaxCols by rememberUpdatedState(maxCols)
    val currentOnTapChord by rememberUpdatedState(onTapChord)
    val currentOnTapEmpty by rememberUpdatedState(onTapEmpty)
    var localLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val currentLayout by rememberUpdatedState(localLayout)
    val hitMarginPx = with(LocalDensity.current) { 10.dp.toPx() }

    val annotated = remember(lineText) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = HIGHLIGHT_ORANGE, fontWeight = FontWeight.Bold)) {
                append(lineText)
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = lineHeightDp)
            .onGloballyPositioned { coords ->
                onPositioned(coords.positionInParent().y, coords.size.height.toFloat())
            }
            .drawBehind {
                if (selectedChord != null) {
                    val s = selectedChord.colStart.coerceIn(0, lineText.length)
                    val e = selectedChord.colEnd.coerceIn(s, lineText.length)
                    if (e > s) {
                        val layout = localLayout
                        val layoutLen = layout?.layoutInput?.text?.length ?: 0
                        val rawLeft = if (layout != null && s < layoutLen) {
                            layout.getBoundingBox(s).left
                        } else {
                            s * spaceWidthPx
                        }
                        val rawRight = if (layout != null && (e - 1) < layoutLen) {
                            layout.getBoundingBox(e - 1).right
                        } else {
                            e * spaceWidthPx
                        }
                        val padH = 5.dp.toPx()
                        val padV = 1.dp.toPx()
                        val left = (rawLeft - padH).coerceAtLeast(0f)
                        val right = (rawRight + padH).coerceAtMost(size.width)
                        val rectSize = Size((right - left).coerceAtLeast(16.dp.toPx()), (size.height - padV * 2).coerceAtLeast(4f))
                        val rectTopLeft = Offset(left, padV)
                        val radius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        drawRoundRect(
                            color = HIGHLIGHT_ORANGE.copy(alpha = 0.18f),
                            topLeft = rectTopLeft,
                            size = rectSize,
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            color = HIGHLIGHT_ORANGE.copy(alpha = 0.72f),
                            topLeft = rectTopLeft,
                            size = rectSize,
                            cornerRadius = radius,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                if (activeTarget != null) {
                    val boxW = 20.dp.toPx()
                    val padH = 3.dp.toPx()
                    val clampedX = (activeTarget.tapX - padH).coerceIn(0f, (size.width - boxW).coerceAtLeast(0f))
                    val padV = 1.dp.toPx()
                    val rectTopLeft = Offset(clampedX, padV)
                    val rectSize = Size(boxW, (size.height - padV * 2).coerceAtLeast(4f))
                    val radius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    drawRoundRect(
                        color = HIGHLIGHT_ORANGE.copy(alpha = 0.18f),
                        topLeft = rectTopLeft,
                        size = rectSize,
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = HIGHLIGHT_ORANGE.copy(alpha = 0.72f),
                        topLeft = rectTopLeft,
                        size = rectSize,
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .pointerInput(lineIndex) {
                detectTapGestures { offset ->
                    val text = currentLineText
                    val layout = currentLayout
                    val sw = currentSpaceWidth
                    val layoutLen = layout?.layoutInput?.text?.length ?: 0
                    val tapped = TOKEN_REGEX.findAll(text)
                        .filter { Chords.isChord(it.value) }
                        .map { m ->
                            val leftPx = if (layout != null && m.range.first < layoutLen) {
                                layout.getBoundingBox(m.range.first).left
                            } else {
                                m.range.first * sw
                            }
                            val rightPx = if (layout != null && m.range.last < layoutLen) {
                                layout.getBoundingBox(m.range.last).right
                            } else {
                                (m.range.last + 1) * sw
                            }
                            Triple(m, leftPx, rightPx)
                        }
                        .filter { (_, leftPx, rightPx) ->
                            offset.x in (leftPx - hitMarginPx)..(rightPx + hitMarginPx)
                        }
                        .minByOrNull { (_, leftPx, rightPx) ->
                            kotlin.math.abs(offset.x - (leftPx + rightPx) / 2f)
                        }
                        ?.first
                        ?.let { m ->
                            ChordSelection(
                                lineIndex = lineIndex,
                                colStart = m.range.first,
                                colEnd = m.range.last + 1,
                                token = m.value,
                            )
                        }
                    if (tapped != null) {
                        currentOnTapChord(tapped)
                    } else {
                        val trimmed = text.trimEnd(' ')
                        val col = when {
                            trimmed.isEmpty() -> (offset.x / sw).toInt()
                            layout != null && trimmed.length <= layoutLen -> {
                                val lastRight = layout.getBoundingBox(trimmed.length - 1).right
                                if (offset.x <= lastRight) {
                                    layout.getOffsetForPosition(Offset(offset.x.coerceAtLeast(0f), 0f)).coerceIn(0, trimmed.length)
                                } else {
                                    trimmed.length + ((offset.x - lastRight) / sw).toInt().coerceAtLeast(1)
                                }
                            }
                            else -> (offset.x / sw).toInt()
                        }.coerceIn(0, currentMaxCols)
                        val snappedX = when {
                            trimmed.isEmpty() -> col * sw
                            layout != null && trimmed.length <= layoutLen -> {
                                if (col < trimmed.length) {
                                    layout.getBoundingBox(col).left
                                } else {
                                    val lastRight = layout.getBoundingBox(trimmed.length - 1).right
                                    lastRight + (col - trimmed.length) * sw
                                }
                            }
                            else -> col * sw
                        }
                        currentOnTapEmpty(col, snappedX)
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = annotated,
            style = textStyle,
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            onTextLayout = { result ->
                localLayout = result
                onTextLayout(result)
            },
        )
    }
}

/**
 * Área 2 — Linha de texto (letra ou seção):
 * Ocupa toda a largura horizontal, clicável do início ao fim.
 * Abre o cursor e o teclado normalmente para escrita e edição linha a linha.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TextAreaRow(
    lineIndex: Int,
    lineText: String,
    isOnlyEmptyLine: Boolean,
    textStyle: TextStyle,
    lyricColor: Color,
    lineHeightDp: Dp,
    imeBottom: Int,
    pendingFocusCol: Int?,
    onPendingFocusConsumed: () -> Unit,
    onPositioned: (Float, Float) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onTextChange: (String) -> Unit,
    onBackspaceAtStart: () -> Unit,
) {
    val useSentinel = lineIndex > 0
    val prefix = if (useSentinel) LINE_SENTINEL else ""
    val requester = remember { FocusRequester() }
    val bringIntoView = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    var localTfv by remember(lineIndex, useSentinel) {
        val full = prefix + lineText
        mutableStateOf(TextFieldValue(full, TextRange(full.length)))
    }

    // Mantém sincronizado quando o texto muda externamente (undo/redo/transposição)
    val strippedLocal = if (useSentinel) localTfv.text.removePrefix(LINE_SENTINEL) else localTfv.text
    if (strippedLocal != lineText) {
        val full = prefix + lineText
        val clampedCursor = localTfv.selection.end.coerceIn(prefix.length, full.length)
        localTfv = TextFieldValue(full, TextRange(clampedCursor))
    }

    LaunchedEffect(pendingFocusCol) {
        if (pendingFocusCol != null) {
            val full = prefix + lineText
            val pos = (prefix.length + pendingFocusCol).coerceIn(prefix.length, full.length)
            localTfv = TextFieldValue(full, TextRange(pos))
            requester.requestFocus()
            keyboard?.show()
            onPendingFocusConsumed()
        }
    }

    LaunchedEffect(isFocused, imeBottom) {
        if (isFocused) {
            val topMargin = with(density) { 72.dp.toPx() }
            val bottomMargin = with(density) { 96.dp.toPx() }
            val rowHeight = with(density) { lineHeightDp.toPx() }
            bringIntoView.bringIntoView(
                Rect(
                    left = 0f,
                    top = -topMargin,
                    right = 1f,
                    bottom = rowHeight + bottomMargin,
                ),
            )
        }
    }

    val isSection = SECTION_LINE.matches(lineText)
    val rowStyle = remember(textStyle, isSection, lyricColor) {
        textStyle.copy(
            color = if (isSection) EDITOR_BLUE else lyricColor,
            fontWeight = if (isSection) FontWeight.Bold else FontWeight.Normal,
        )
    }

    Box(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = lineHeightDp)
            .onGloballyPositioned { coords -> onPositioned(coords.positionInParent().y, coords.size.height.toFloat()) }
            .bringIntoViewRequester(bringIntoView),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = localTfv,
            onValueChange = { updated ->
                if (useSentinel && !updated.text.startsWith(LINE_SENTINEL)) {
                    // Backspace pressionado no início da linha
                    val cleaned = updated.text.replace(LINE_SENTINEL, "")
                    if (cleaned == lineText) {
                        onBackspaceAtStart()
                        return@BasicTextField
                    }
                    // Se o usuário selecionou tudo e substituiu/colou texto
                    localTfv = TextFieldValue(LINE_SENTINEL + cleaned, TextRange(LINE_SENTINEL.length + updated.selection.end.coerceAtMost(cleaned.length)))
                    onTextChange(cleaned)
                    return@BasicTextField
                }

                val safeSel = if (useSentinel && updated.selection.collapsed && updated.selection.start == 0) {
                    TextRange(1)
                } else {
                    updated.selection
                }
                val clean = if (useSentinel) updated.text.removePrefix(LINE_SENTINEL).replace(LINE_SENTINEL, "") else updated.text.replace(LINE_SENTINEL, "")
                val normalizedText = prefix + clean
                localTfv = updated.copy(
                    text = normalizedText,
                    selection = TextRange(
                        safeSel.start.coerceIn(prefix.length, normalizedText.length),
                        safeSel.end.coerceIn(prefix.length, normalizedText.length),
                    ),
                )
                if (clean != lineText) {
                    onTextChange(clean)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(requester)
                .onFocusChanged { state ->
                    isFocused = state.isFocused
                    onFocusChanged(state.isFocused)
                },
            textStyle = rowStyle,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            cursorBrush = SolidColor(HIGHLIGHT_ORANGE),
            decorationBox = { innerField ->
                if (isOnlyEmptyLine) {
                    Text(
                        "Cole ou digite a cifra aqui...\nUse [Refrão], [Intro] para separar seções.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = textStyle.fontSize,
                        lineHeight = textStyle.lineHeight,
                    )
                }
                innerField()
            },
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    cap: KeyboardCapitalization = KeyboardCapitalization.None,
    type: KeyboardType = KeyboardType.Text,
    placeholder: String = "",
    onChange: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(capitalization = cap, keyboardType = type),
                cursorBrush = SolidColor(HIGHLIGHT_ORANGE),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                decorationBox = { inner ->
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                    inner()
                },
            )
        }
    }
}

@Composable
private fun <T> ChipPicker(
    label: String,
    value: T,
    options: List<T>,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val selected = option == value
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        labelOf(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

private fun Modifier.pinchZoom(onZoom: (Float) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } >= 2) {
                val zoom = event.calculateZoom()
                if (zoom != 1f) {
                    onZoom(zoom)
                    event.changes.forEach { it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
