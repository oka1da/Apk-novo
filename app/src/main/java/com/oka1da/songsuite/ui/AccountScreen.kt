package com.oka1da.songsuite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.oka1da.songsuite.backup.BackupStatus
import com.oka1da.songsuite.data.Library
import java.text.DateFormat
import java.util.Date

@Composable
internal fun AccountAvatar(name: String, photo: String?, modifier: Modifier = Modifier) {
    Surface(modifier.size(36.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase().ifBlank { "G" }, fontWeight = FontWeight.Bold)
            if (!photo.isNullOrBlank()) AsyncImage(photo, null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountScreen(
    name: String, email: String, photo: String?, library: Library, backup: BackupStatus,
    authorizing: Boolean, onAuthorize: () -> Unit, onPause: () -> Unit,
    onBackup: () -> Unit, onRestore: () -> Unit, onReplace: () -> Unit,
    onSignOut: () -> Unit, onBack: () -> Unit, guest: Boolean = false,
) {
    var confirmation by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onBack)
    val busy = backup.phase in listOf("uploading", "restoring") || authorizing
    val subtitle = when {
        !backup.enabled -> "Desativado"
        busy -> if (backup.phase == "restoring") "Sincronizando do Drive…" else "Sincronizando…"
        backup.phase == "permission" -> "Autorização necessária"
        backup.phase == "error" -> "Falha na última tentativa"
        backup.lastSuccess > 0 -> "Sincronizado • " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(backup.lastSuccess))
        else -> "Sincronização automática ativa"
    }
    Scaffold(topBar = { TopAppBar(title = { Text("Sua conta") }, navigationIcon = {
        IconButton(onClick = onBack) { Icon(AppIcons.Back, "Voltar") }
    }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AccountAvatar(name, photo, Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Text(name.ifBlank { "Sua conta Google" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (guest) "Uso local, sem conta Google" else "Conectado com Google", style = MaterialTheme.typography.labelMedium)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Seu repertório", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(library.songs.size to "cifras", library.playlists.size to "setlists").forEach { (count, label) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.alignByBaseline())
                                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
                            }
                        }
                    }
                }
            }
            if (!guest) Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Backup no Google Drive", style = MaterialTheme.typography.titleMedium)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = backup.enabled, enabled = !authorizing,
                            onCheckedChange = { if (it) onAuthorize() else onPause() })
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    backup.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (backup.phase == "permission" || backup.phase == "error") {
                        TextButton(onClick = onAuthorize, enabled = !busy) { Text("Autorizar novamente") }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Surface(
                onClick = { confirmation = "signout" },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        if (guest) "Entrar com Google" else "Sair da conta",
                        fontWeight = FontWeight.SemiBold,
                        color = if (guest) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
    confirmation?.let { action ->
        AlertDialog(onDismissRequest = { confirmation = null },
            title = { Text(when (action) { "restore" -> "Restaurar backup?"; "replace" -> "Substituir backup no Drive?"; else -> "Sair da conta?" }) },
            text = { Text(when (action) {
                "restore" -> "As cifras, setlists e configurações deste aparelho serão substituídas pelo último backup desta conta. Exporte um backup local antes se quiser preservar os dados atuais."
                "replace" -> "O backup existente no Drive será substituído pelos dados e configurações deste aparelho."
                else -> "Sua biblioteca continuará neste aparelho. Envios pendentes serão retomados quando você entrar novamente nesta conta."
            }) },
            confirmButton = { TextButton(onClick = { confirmation = null; when (action) { "restore" -> onRestore(); "replace" -> onReplace(); else -> onSignOut() } }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Cancelar") } })
    }
}
