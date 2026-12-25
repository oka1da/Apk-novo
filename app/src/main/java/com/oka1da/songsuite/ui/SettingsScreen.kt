package com.oka1da.songsuite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                        SettingsEntry("Tema", "Modo claro, escuro ou do aparelho") { section = "theme" }
                    }
                    "theme" -> {
                        Text("Aparência do aplicativo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        listOf("dark" to "Escuro", "light" to "Claro", "system" to "Sistema").forEach { (mode, title) ->
                            Card(onClick = { onSettings(library.settings.copy(theme = mode)) }, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(title, Modifier.weight(1f))
                                    RadioButton(selected = library.settings.theme == mode,
                                        onClick = { onSettings(library.settings.copy(theme = mode)) })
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

@Composable
private fun SettingsEntry(title: String, description: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        ListItem(headlineContent = { Text(title, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(description) }, trailingContent = { Icon(AppIcons.Chevron, null) })
    }
}
