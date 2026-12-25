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
import com.oka1da.songsuite.data.UserSettings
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
    onSettings: (UserSettings) -> Unit, onReorderCustom: (Int, Int) -> Unit,
    onSignOut: () -> Unit, onBack: () -> Unit, guest: Boolean = false,
) {
    var confirmation by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onBack)
    val busy = backup.phase in listOf("uploading", "restoring") || authorizing
    val phase = when {
        !backup.enabled -> "Backup desativado"
        backup.phase == "ready" && backup.uploadedRevision < library.revision -> "Alterações aguardando backup"
        else -> when (backup.phase) {
            "ready" -> "Tudo salvo no Google Drive"
            "uploading" -> "Enviando backup…"
            "restoring" -> "Restaurando backup…"
            "permission" -> "Acesso ao Drive necessário"
            "conflict" -> "Backup existente precisa de atenção"
            "error" -> "Não foi possível concluir o backup"
            else -> "Aguardando conexão / envio"
        }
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
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Seu repertório", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(library.songs.size to "cifras", library.playlists.size to "setlists", library.customTabs.size to "pílulas").forEach { (count, label) ->
                            Column(Modifier.weight(1f)) {
                                Text(count.toString(), style = MaterialTheme.typography.headlineSmall)
                                Text(label, style = MaterialTheme.typography.bodySmall)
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
                            Text(if (backup.enabled) "Backup automático ativo" else "Backup automático inativo", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = backup.enabled, enabled = !authorizing,
                            onCheckedChange = { if (it) onAuthorize() else onPause() })
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(phase, fontWeight = FontWeight.SemiBold)
                    Text("Último backup: " + if (backup.lastSuccess > 0) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date(backup.lastSuccess)) else "ainda não realizado")
                    if (backup.lastSuccess > 0) Text("No último backup: ${backup.songs} cifras • ${backup.setlists} setlists • ${backup.bytes / 1024} KB",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Salva cifras, setlists, favoritas, fila, pílulas e preferências após cada alteração. Sem internet, o envio fica na fila.", style = MaterialTheme.typography.bodySmall)
                    if (backup.remoteTime > 0) Text("Backup encontrado no Drive: " +
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date(backup.remoteTime)) +
                        " • ${backup.remoteSongs} cifras • ${backup.remoteSetlists} setlists", style = MaterialTheme.typography.bodySmall)
                    backup.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (backup.phase == "permission" || backup.phase == "error") {
                        TextButton(onClick = onAuthorize, enabled = !busy) { Text("Autorizar novamente") }
                    }
                    if (backup.enabled) {
                        OutlinedButton(onClick = onBackup, enabled = !busy && backup.phase != "conflict", modifier = Modifier.fillMaxWidth()) { Text("Fazer backup agora") }
                        OutlinedButton(onClick = { confirmation = "restore" }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Restaurar do Drive") }
                        if (backup.phase == "conflict") TextButton(onClick = { confirmation = "replace" }) { Text("Substituir backup do Drive por este aparelho") }
                    }
                    Text("Pausar não apaga o backup. A restauração substitui os dados locais e as preferências deste aparelho.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Preferências", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Tema", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("dark" to "Escuro", "light" to "Claro", "system" to "Sistema").forEach { (value, label) ->
                    FilterChip(selected = library.settings.theme == value, onClick = { onSettings(library.settings.copy(theme = value)) }, label = { Text(label) })
                }
            }
            Text("Ordem das pílulas", style = MaterialTheme.typography.titleMedium)
            library.settings.normalized().pillOrder.forEachIndexed { index, label ->
                OrderRow(label, index, library.settings.pillOrder.size) { target ->
                    val order = library.settings.pillOrder.toMutableList().apply { add(target, removeAt(index)) }
                    onSettings(library.settings.copy(pillOrder = order))
                }
            }
            if (library.customTabs.isNotEmpty()) Text("Pílulas personalizadas", style = MaterialTheme.typography.titleMedium)
            library.customTabs.forEachIndexed { index, tab -> OrderRow(tab.name, index, library.customTabs.size) { onReorderCustom(index, it) } }
            HorizontalDivider()
            OutlinedButton(onClick = { confirmation = "signout" }, modifier = Modifier.fillMaxWidth()) { Text(if (guest) "Entrar com Google" else "Sair da conta") }
            Text(if (guest) "Os dados locais não são enviados ao Drive. Exporte um backup antes de trocar de conta; você pode importá-lo depois." else "O backup é vinculado a esta conta Google. Não substitui a sincronização entre aparelhos; backups existentes são preservados até você decidir restaurar ou substituir.", style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun OrderRow(label: String, index: Int, count: Int, move: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        TextButton(onClick = { move(index - 1) }, enabled = index > 0) { Text("↑") }
        TextButton(onClick = { move(index + 1) }, enabled = index < count - 1) { Text("↓") }
    }
}
