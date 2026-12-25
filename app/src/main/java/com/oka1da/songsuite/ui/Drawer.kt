package com.oka1da.songsuite.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class DrawerAction(val label: String, val icon: ImageVector) {
    NewSong("Nova cifra", AppIcons.NewSong),
    NewPlaylist("Novo setlist", AppIcons.NewPlaylist),
    Import("Importar backup", AppIcons.Import),
    Export("Exportar backup", AppIcons.Export),
    Settings("Configurações", AppIcons.Settings),
    Share("Compartilhar app", AppIcons.Share),
    Rate("Avaliar o app", AppIcons.Star),
    Help("Ajuda", AppIcons.Help),
    Privacy("Privacidade", AppIcons.Shield),
    About("Sobre", AppIcons.Info),
}

@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
}

@Composable
fun AppDrawer(
    onAction: (DrawerAction) -> Unit,
    onClose: () -> Unit,
    accountName: String,
    accountEmail: String,
    onSignOut: () -> Unit,
    onAccount: () -> Unit,
    theme: String,
    onTheme: (String) -> Unit,
    drawerOpen: Boolean,
) {
    var page by remember { mutableStateOf("main") }
    var confirmSignOut by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(drawerOpen) { if (!drawerOpen) page = "main" }
    androidx.activity.compose.BackHandler(enabled = drawerOpen && page != "main") { page = "main" }
    if (confirmSignOut) AlertDialog(
        onDismissRequest = { confirmSignOut = false },
        title = { Text(if (accountEmail.isBlank()) "Entrar com Google?" else "Sair da conta?") },
        text = { Text(if (accountEmail.isBlank()) "Os dados locais ficam neste aparelho. Exporte um backup para levá-los à conta Google." else "Sua biblioteca continuará salva neste aparelho para esta conta.") },
        confirmButton = { TextButton(onClick = { confirmSignOut = false; onSignOut() }) { Text("Continuar") } },
        dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancelar") } },
    )
    ModalDrawerSheet(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (page == "main") "SongSuite" else when (page) {
                "add" -> "Adicionar ou importar"; "backup" -> "Backup e restauração"; else -> "Configurações"
            }, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (page == "main") IconButton(onClick = { onTheme(if (theme == "light") "dark" else "light") }) {
                Icon(AppIcons.Settings, "Alternar tema claro ou escuro")
            }
            IconButton(onClick = onClose) { Icon(AppIcons.Close, "Fechar menu") }
        }
        HorizontalDivider()
        androidx.compose.animation.AnimatedContent(targetState = page, modifier = Modifier.weight(1f),
            transitionSpec = {
                val forward = targetState != "main"
                (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(240)) { if (forward) it else -it / 3 } +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)))
                    .togetherWith(androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(240)) { if (forward) -it / 3 else it } +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)))
            }, label = "Submenus do menu lateral") { current ->
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
                if (current != "main") TextButton(onClick = { page = "main" }) {
                    Icon(AppIcons.Back, null, Modifier.size(18.dp)); Text("Voltar")
                }
                when (current) {
                    "main" -> {
                        DrawerRow("Conta Google", AppIcons.Info) { onClose(); onAccount() }
                        DrawerRow("Adicionar ou importar", AppIcons.Plus) { page = "add" }
                        DrawerRow("Backup e restauração", AppIcons.Import) { page = "backup" }
                        DrawerRow("Configurações", AppIcons.Settings) { onAction(DrawerAction.Settings) }
                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        DrawerRow("Compartilhar app", AppIcons.Share) { onAction(DrawerAction.Share) }
                        DrawerRow("Avaliar o app", AppIcons.Star) { onAction(DrawerAction.Rate) }
                        DrawerRow("Ajuda", AppIcons.Help) { onAction(DrawerAction.Help) }
                        DrawerRow("Privacidade", AppIcons.Shield) { onAction(DrawerAction.Privacy) }
                        DrawerRow("Sobre", AppIcons.Info) { onAction(DrawerAction.About) }
                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        Text(accountName.ifBlank { "Sua conta" }, style = MaterialTheme.typography.titleSmall)
                        if (accountEmail.isNotBlank()) Text(accountEmail, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { confirmSignOut = true }) { Text(if (accountEmail.isBlank()) "Entrar com Google" else "Sair da conta") }
                    }
                    "add" -> {
                        DrawerRow("Nova cifra", AppIcons.NewSong) { onAction(DrawerAction.NewSong) }
                        DrawerRow("Novo setlist", AppIcons.NewPlaylist) { onAction(DrawerAction.NewPlaylist) }
                        DrawerRow("Importar backup JSON", AppIcons.Import) { onAction(DrawerAction.Import) }
                    }
                    "backup" -> {
                        DrawerRow("Exportar backup JSON", AppIcons.Export) { onAction(DrawerAction.Export) }
                        DrawerRow("Importar backup JSON", AppIcons.Import) { onAction(DrawerAction.Import) }
                        DrawerRow("Gerenciar backup no Drive", AppIcons.Settings) { onClose(); onAccount() }
                    }
                }
            }
        }
        HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Desenvolvido por Jonas (oka1da)", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Versão ${appVersion()}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DrawerRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    NavigationDrawerItem(label = { Text(label) }, icon = { Icon(icon, null, Modifier.size(22.dp)) },
        badge = { Icon(AppIcons.Chevron, null, Modifier.size(18.dp)) }, selected = false,
        onClick = onClick, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
}

/** Texto das opções do menu que abrem um diálogo. */
@Composable
fun DrawerDialog(action: DrawerAction, onDismiss: () -> Unit) {
    if (action == DrawerAction.Privacy) {
        DataPrivacyDialog(onDismiss)
        return
    }
    val text = when (action) {
        DrawerAction.Settings -> "Abra as configurações pelo menu lateral."
        DrawerAction.Help ->
            "• Crie cifras e setlists pelo menu lateral ou pelos botões + da tela inicial.\n\n" +
                "• Toque na lupa para buscar músicas e setlists.\n\n" +
                "• Toque em ☆ numa cifra para favoritar.\n\n" +
                "• Para trazer o repertório do app antigo, use \"Exportar JSON\" nele e \"Importar backup\" aqui."
        else -> "SongSuite ${appVersion()}\nSuas cifras e setlists no celular.\n\nDesenvolvido por Jonas (oka1da)."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(action.label) },
        text = { Text(text, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

private fun storeId(context: Context) = context.packageName

private fun storeUrl(context: Context) = "https://play.google.com/store/apps/details?id=${storeId(context)}"

internal fun shareApp(context: Context) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, "Conheça o SongSuite: ${storeUrl(context)}")
    context.startActivity(Intent.createChooser(send, "Compartilhar app"))
}

internal fun rateApp(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${storeId(context)}")))
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(storeUrl(context))))
        } catch (_: ActivityNotFoundException) {
            // Aparelho sem loja nem navegador
        }
    }
}
