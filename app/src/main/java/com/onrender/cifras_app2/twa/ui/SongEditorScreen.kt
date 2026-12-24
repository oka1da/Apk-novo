package com.onrender.cifras_app2.twa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onrender.cifras_app2.twa.data.Chords
import com.onrender.cifras_app2.twa.data.Song
import com.onrender.cifras_app2.twa.data.SongDraft

private val KEYS = listOf(
    "C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B",
    "Cm", "C#m", "Dm", "D#m", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "A#m", "Bbm", "Bm",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorScreen(
    song: Song?,
    onClose: () -> Unit,
    onSave: (SongDraft, done: () -> Unit) -> Unit,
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
    var content by rememberSaveable { mutableStateOf(initial.content) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val draft = SongDraft(title, artist, style, key, tuning, bpm, notes, duration, refUrl, content)
    val close = { if (draft == initial) onClose() else confirmDiscard = true }
    BackHandler(onBack = close)

    fun transpose(semitones: Int) {
        content = Chords.transpose(content, semitones, key)
        key = Chords.transposeKey(key, semitones)
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (song == null) "Nova cifra" else "Editar cifra") },
                navigationIcon = { TextButton(onClick = close) { Text("Voltar") } },
                actions = {
                    if (song != null) TextButton(onClick = { confirmDelete = true }) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                },
            )
        },
        bottomBar = {
            SaveBar("Salvar cifra", title.isNotBlank() && artist.isNotBlank(), close) { onSave(draft) {} }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(8.dp),
        ) {
            Field("Música *", title, KeyboardCapitalization.Sentences) { title = it }
            Field("Artista *", artist, KeyboardCapitalization.Words) { artist = it }
            Field("Estilo / Pasta", style, KeyboardCapitalization.Words) { style = it }
            Picker("Tom", key, KEYS, { it }) { key = it }
            Picker("Afinação", tuning, TUNING_IDS, ::tuningLabel) { tuning = it }
            Field("BPM (30 a 240)", bpm, type = KeyboardType.Number) { bpm = it.filter(Char::isDigit).take(3) }
            Field("Nota rápida", notes, KeyboardCapitalization.Sentences) { notes = it.take(140) }
            Field("Duração (ex.: 3:45)", duration) { duration = it.take(8) }
            Field("Link de referência", refUrl, type = KeyboardType.Uri) { refUrl = it }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transpor", Modifier.weight(1f))
                OutlinedButton(onClick = { transpose(-1) }) { Text("−½") }
                OutlinedButton(onClick = { transpose(1) }) { Text("+½") }
            }

            // Sem quebra de linha, para os acordes continuarem sobre as sílabas certas
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier.widthIn(min = 320.dp).heightIn(min = 240.dp),
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                    ),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { field ->
                        if (content.isEmpty()) {
                            Text("Cole ou digite a cifra aqui...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        field()
                    },
                )
            }
        }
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
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    type: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = capitalization, keyboardType = type),
    )
}

@Composable
private fun Picker(label: String, value: String, options: List<String>, text: (String) -> String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) { Text("$label: ${text(value)}  ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text(option)) },
                    onClick = {
                        onPick(option)
                        open = false
                    },
                )
            }
        }
    }
}
