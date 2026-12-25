package com.oka1da.songsuite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(busy: Boolean, configured: Boolean, error: String?, onGoogleSignIn: () -> Unit) {
    var privacy by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxSize().align(Alignment.Center)
                    .verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Spacer(Modifier.height(24.dp))
                Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF202D28)) {
                    Icon(AppIcons.Note, null, Modifier.padding(24.dp).size(48.dp), tint = Color(0xFF9BE7BF))
                }
                Text("SONGSUITE", style = MaterialTheme.typography.labelLarge, color = Color(0xFF9BE7BF))
                Text("Seu repertório.\nSeu próximo palco.", style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("Entre na sua conta para organizar cifras, preparar setlists e ter sua música sempre à mão.",
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center)
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bem-vindo ao SongSuite", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("Use sua conta Google para entrar com segurança, sem criar outra senha.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !busy && configured,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F1F1F)),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF1F1F1F))
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(if (busy) "Entrando…" else "Continuar com o Google", fontWeight = FontWeight.Medium)
                        }
                        if (!configured) {
                            Text("Não foi possível carregar a configuração de acesso desta versão. Atualize o aplicativo ou contate o suporte.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        if (error != null) {
                            Text(error, color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(AppIcons.Shield, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Sua senha fica com o Google", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { privacy = true }) { Text("Como seus dados são usados") }
            }
        }
    }
    if (privacy) DataPrivacyDialog { privacy = false }
}

@Composable
internal fun DataPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sua conta e seus dados") },
        text = { Text("O Google e o Firebase Authentication são usados para confirmar sua identidade e manter sua sessão. " +
            "O aplicativo recebe o identificador da conta, nome, e-mail e foto de perfil disponibilizados pelo Google. Sua senha não é compartilhada com o app.\n\n" +
            "Cifras e setlists são salvos neste aparelho, separados por conta. O backup no Google Drive pode ser ativado separadamente na tela da conta. Depois de autorizado, ele inclui a biblioteca e as preferências; o login sozinho não autoriza acesso ao Drive. " +
            "Exporte um backup antes de desinstalar ou limpar os dados. Sair da conta não apaga sua biblioteca local.\n\n" +
            "A busca por voz usa o reconhecimento de fala do aparelho, sujeito à política do fornecedor.", Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Entendi") } },
    )
}
