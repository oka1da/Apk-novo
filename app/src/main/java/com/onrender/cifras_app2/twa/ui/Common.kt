package com.onrender.cifras_app2.twa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val TUNINGS = listOf(
    "" to "Padrão (E A D G B E)",
    "guitar_eb" to "½ tom abaixo (Eb Ab Db Gb Bb Eb)",
    "guitar_d" to "1 tom abaixo (D G C F A D)",
    "guitar_drop_d" to "Drop D (D A D G B E)",
    "guitar_dadgad" to "DADGAD (D A D G A D)",
    "ukulele_std" to "Ukulele (G C E A)",
    "bass_std" to "Baixo 4 cordas (E A D G)",
)

internal val TUNING_IDS = TUNINGS.map { it.first }

internal fun tuningLabel(id: String) = TUNINGS.firstOrNull { it.first == id }?.second ?: TUNINGS[0].second

@Composable
internal fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
internal fun SaveBar(saveLabel: String, enabled: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = onCancel) { Text("Cancelar") }
        Button(onClick = onSave, Modifier.weight(1f), enabled = enabled) { Text(saveLabel) }
    }
}
