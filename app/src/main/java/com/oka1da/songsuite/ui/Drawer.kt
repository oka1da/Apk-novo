package com.oka1da.songsuite.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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

private val SECTIONS = listOf(
    "Repertório" to listOf(DrawerAction.NewSong, DrawerAction.NewPlaylist, DrawerAction.Import, DrawerAction.Export),
    "Aplicativo" to listOf(DrawerAction.Settings, DrawerAction.Share, DrawerAction.Rate),
    "Suporte" to listOf(DrawerAction.Help, DrawerAction.Privacy, DrawerAction.About),
)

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
) {
    var confirmSignOut by remember { mutableStateOf(false) }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text(if (accountEmail.isBlank()) "Entrar com Google?" else "Sair da conta?") },
            text = { Text(if (accountEmail.isBlank()) "Sua biblioteca local continuará neste aparelho. Para levá-la à conta Google, exporte um backup e importe-o depois de entrar." else "Sua biblioteca continuará salva neste aparelho, disponível quando você entrar novamente com esta conta. O status e os envios pendentes podem ser consultados em Configurações.") },
            confirmButton = { TextButton(onClick = { confirmSignOut = false; onSignOut() }) { Text("Sair") } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancelar") } },
        )
    }
    ModalDrawerSheet {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("SongSuite", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) { Icon(AppIcons.Close, contentDescription = "Fechar menu") }
            }
            Column(Modifier.padding(horizontal = 28.dp, vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
                Text(accountName.ifBlank { "Sua conta" }, style = MaterialTheme.typography.titleMedium)
                if (accountEmail.isNotBlank()) Text(accountEmail, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { confirmSignOut = true }) { Text(if (accountEmail.isBlank()) "Entrar com Google" else "Sair da conta") }
            }
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            SECTIONS.forEach { (title, actions) ->
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Text(title, Modifier.padding(horizontal = 28.dp, vertical = 8.dp), muted, style = MaterialTheme.typography.labelLarge)
                actions.forEach { action ->
                    NavigationDrawerItem(
                        label = { Text(action.label) },
                        icon = { Icon(action.icon, contentDescription = null, Modifier.size(22.dp)) },
                        badge = { Icon(AppIcons.Chevron, contentDescription = null, Modifier.size(18.dp), muted) },
                        selected = false,
                        onClick = { onAction(action) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            Column(Modifier.padding(horizontal = 28.dp, vertical = 8.dp), Arrangement.spacedBy(2.dp)) {
                Text("Desenvolvido por Jonas (oka1da)", color = muted, style = MaterialTheme.typography.bodySmall)
                Text("Versão ${appVersion()}", color = muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Texto das opções do menu que abrem um diálogo. */
@Composable
fun DrawerDialog(action: DrawerAction, onDismiss: () -> Unit) {
    if (action == DrawerAction.Privacy) {
        DataPrivacyDialog(onDismiss)
        return
    }
    val text = when (action) {
        DrawerAction.Settings -> "Em breve."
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
