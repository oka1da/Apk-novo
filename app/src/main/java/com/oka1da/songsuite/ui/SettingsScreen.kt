package com.oka1da.songsuite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oka1da.songsuite.data.Library
import com.oka1da.songsuite.data.UserSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppSettingsScreen(
    library: Library,
    onSettings: (UserSettings) -> Unit,
    onCustomTabs: (Int, Int) -> Unit,
    onBack: () -> Unit,
) {
    var section by remember { mutableStateOf("main") }
    fun back() { if (section == "main") onBack() else section = "main" }
    BackHandler { back() }
    Scaffold(topBar = { TopAppBar(
        title = { Text(when (section) { "home" -> "Tela inicial"; "theme" -> "Tema"; else -> "Configurações" }) },
        navigationIcon = { IconButton(onClick = ::back) { Icon(AppIcons.Back, "Voltar") } },
    ) }) { padding ->
        AnimatedContent(targetState = section, modifier = Modifier.fillMaxSize().padding(padding),
            transitionSpec = {
                val enteringDetail = targetState != "main"
                (slideInHorizontally(tween(240)) { if (enteringDetail) it else -it / 3 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(240)) { if (enteringDetail) -it / 3 else it } + fadeOut(tween(140)))
            }, label = "Navegação das configurações") { page ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (page) {
                    "main" -> {
                        Text("Personalize o SongSuite", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        SettingsEntry("Tela inicial", "Pílulas e organização") { section = "home" }
                        SettingsEntry("Tema", "Grafite, escuro, claro ou sistema") { section = "theme" }
                    }
                    "theme" -> {
                        Text("Aparência do aplicativo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        val options = listOf(
                            ThemeOption("graphite", "Grafite", "Alto contraste", Color(0xFF121212), Color(0xFF1B1B1D), Color(0xFF222225), Color(0xFF2C2C30), Color(0xFFF5F5F5)),
                            ThemeOption("dark", "Escuro", "Preto profundo", Color(0xFF080809), Color(0xFF1B1B1F), Color(0xFF1B1B1F), Color(0xFF2B2B30), Color.White),
                            ThemeOption("light", "Claro", "Visual diurno", Color(0xFFE8E8ED), Color.White, Color(0xFFF3F3F6), Color(0xFFD4D4DC), Color(0xFF111111)),
                            ThemeOption("system", "Sistema", "Segue o aparelho", Color(0xFF141414), Color(0xFF1E1E1E), Color(0xFF262626), Color(0xFF343438), Color.White, splitLight = true),
                        )
                        options.chunked(2).forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                row.forEach { opt ->
                                    ThemePreviewCard(
                                        option = opt,
                                        selected = library.settings.theme == opt.mode,
                                        onClick = { onSettings(library.settings.copy(theme = opt.mode)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    "home" -> {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Últimas tocadas", style = MaterialTheme.typography.titleMedium)
                                Text("Mostrar na tela inicial", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = library.settings.showRecent,
                                onCheckedChange = { onSettings(library.settings.copy(showRecent = it)) })
                        }
                        if (library.settings.showRecent) {
                            Text("Quantidade de cifras recentes")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 4, 6).forEach { count ->
                                    FilterChip(selected = library.settings.recentDefaultCount == count,
                                        onClick = { onSettings(library.settings.copy(recentDefaultCount = count)) },
                                        label = { Text(count.toString()) })
                                }
                            }
                        }
                        HorizontalDivider()
                        Text("Ordem das pílulas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Início fica no dock. Todas e Setlists continuam no começo da barra.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val order = library.settings.normalized().pillOrder
                        val movable = order.filter { it != "Todas" && it != "Setlists" }
                        listOf("Todas", "Setlists").forEach { label -> ListItem(headlineContent = { Text(label) }) }
                        movable.forEachIndexed { index, label ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(label, Modifier.weight(1f))
                                TextButton(onClick = {
                                    val next = movable.toMutableList().apply { add(index - 1, removeAt(index)) }
                                    onSettings(library.settings.copy(pillOrder = listOf("Todas", "Setlists") + next))
                                }, enabled = index > 0) { Text("↑") }
                                TextButton(onClick = {
                                    val next = movable.toMutableList().apply { add(index + 1, removeAt(index)) }
                                    onSettings(library.settings.copy(pillOrder = listOf("Todas", "Setlists") + next))
                                }, enabled = index < movable.lastIndex) { Text("↓") }
                            }
                        }
                        if (library.customTabs.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Pílulas personalizadas", style = MaterialTheme.typography.titleMedium)
                            library.customTabs.forEachIndexed { index, tab ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tab.name, Modifier.weight(1f))
                                    TextButton(onClick = { onCustomTabs(index, index - 1) }, enabled = index > 0) { Text("↑") }
                                    TextButton(onClick = { onCustomTabs(index, index + 1) }, enabled = index < library.customTabs.lastIndex) { Text("↓") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ThemeOption(
    val mode: String,
    val title: String,
    val subtitle: String,
    val bg: Color,
    val card: Color,
    val dock: Color,
    val border: Color,
    val text: Color,
    val splitLight: Boolean = false,
)

@Composable
private fun ThemePreviewCard(
    option: ThemeOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 0.8.dp,
            color = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = option.bg,
                border = BorderStroke(0.6.dp, option.border),
                modifier = Modifier.fillMaxWidth().height(92.dp),
            ) {
                Box(Modifier.fillMaxSize()) {
                    if (option.splitLight) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.5f)
                                .align(Alignment.CenterEnd)
                                .background(Color(0xFFE8E8ED)),
                        )
                    }
                    Column(
                        Modifier.fillMaxSize().padding(7.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(13.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(option.card),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(2) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(17.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(option.card)
                                        .padding(horizontal = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(9.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(HIGHLIGHT_ORANGE.copy(alpha = 0.85f)),
                                    )
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(option.text.copy(alpha = 0.65f)),
                                    )
                                    Box(
                                        Modifier
                                            .size(width = 10.dp, height = 4.dp)
                                            .clip(CircleShape)
                                            .background(HIGHLIGHT_ORANGE),
                                    )
                                }
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth(0.82f)
                                .height(13.dp)
                                .align(Alignment.CenterHorizontally)
                                .clip(CircleShape)
                                .background(option.dock),
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        option.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) HIGHLIGHT_ORANGE else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        option.subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = HIGHLIGHT_ORANGE,
                        modifier = Modifier.size(20.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsEntry(title: String, description: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        ListItem(headlineContent = { Text(title, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(description) }, trailingContent = { Icon(AppIcons.Chevron, null) })
    }
}
