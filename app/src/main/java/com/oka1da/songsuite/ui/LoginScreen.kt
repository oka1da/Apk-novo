package com.oka1da.songsuite.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
private fun GoogleLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val stroke = size.minDimension * 0.19f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(Color(0xFFEA4335), -145f, 100f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawArc(Color(0xFF34A853), 45f, 100f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawArc(Color(0xFF4285F4), -10f, 55f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt,
        )
    }
}

@Composable
fun LoginScreen(busy: Boolean, configured: Boolean, error: String?, onGoogleSignIn: () -> Unit, onLater: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp)) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Icon(AppIcons.Note, "SongSuite", Modifier.padding(26.dp).size(48.dp), tint = HIGHLIGHT_ORANGE)
                }
                Spacer(Modifier.height(18.dp))
                Text("SongSuite", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Suas cifras e setlists", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Button(onClick = onGoogleSignIn, enabled = !busy && configured,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF202124))) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF202124))
                    else GoogleLogoMark()
                    Spacer(Modifier.width(12.dp))
                    Text(if (busy) "Conectando…" else "Continuar com Google", fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onLater, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Fazer login depois") }
                if (!configured) Text("O acesso com Google está indisponível nesta versão. Você pode continuar sem conta.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun TermsScreen(onAccept: () -> Unit, onBack: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Termos de uso", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("SongSuite organiza cifras, letras e setlists. Você é responsável pelo conteúdo que cadastra, importa, copia, compartilha ou apresenta com o aplicativo.")
                Text("Use apenas material de sua autoria, em domínio público ou para o qual tenha permissão ou licença. O aplicativo não concede direitos sobre obras de terceiros. Respeite os direitos autorais e as regras aplicáveis ao seu uso.")
                Text("Ao entrar com Google, usamos identificador, nome, e-mail e foto para manter sua sessão. Sua senha não é recebida pelo app. Cifras e preferências ficam neste aparelho, separadas por conta. O backup no Drive é opcional e requer autorização própria.")
                Text("Sem login, seus dados ficam apenas neste aparelho. Exporte um backup antes de limpar dados ou desinstalar. A busca por voz pode usar o serviço de reconhecimento do aparelho.")
            }
            Button(onClick = onAccept, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Li e aceito os termos de uso") }
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
        }
    }
}

@Composable
fun AccessScreen(onContinue: () -> Unit, onRequestMic: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp), verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(AppIcons.Mic, null, Modifier.size(44.dp))
            Spacer(Modifier.height(20.dp))
            Text("Acessos do aplicativo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Text("Microfone: usado quando você inicia uma busca por voz. Você pode autorizar agora ou depois.")
            Spacer(Modifier.height(12.dp))
            Text("Arquivos: o Android abre o seletor nativo ao importar ou exportar. O app acessa somente o arquivo escolhido.")
            Spacer(Modifier.height(12.dp))
            Text("Área de transferência: o Android não oferece permissão geral. Colar conteúdo é uma ação sua dentro do app.")
            Spacer(Modifier.height(28.dp))
            Button(onClick = onRequestMic, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Permitir microfone e continuar") }
            TextButton(onClick = onContinue) { Text("Continuar sem microfone") }
        }
    }
}

@Composable
internal fun DataPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacidade e dados") },
        text = { Text("Cifras e preferências ficam no aparelho, separadas por conta. Sem login, os dados são locais. Com Google, o app recebe identificador, nome, e-mail e foto; a senha fica com o Google. O backup no Drive é opcional e precisa de autorização separada. Exporte um backup antes de limpar os dados ou desinstalar o aplicativo.") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Entendi") } },
    )
}
