package com.onrender.cifras_app2.twa.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private const val RECENTS_KEY = "recent_searches"
private const val RECENTS_MAX = 8

/** Campo em pílula com o botão redondo ao lado: microfone quando vazio, X para limpar. */
@Composable
internal fun PillSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onSearch: () -> Unit = {},
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(onQueryChange)
        }
    }
    val colors = MaterialTheme.colorScheme

    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focus.clearFocus()
                onSearch()
            }),
            decorationBox = { field ->
                Box(
                    Modifier.height(40.dp).background(colors.surfaceVariant, CircleShape).padding(horizontal = 14.dp),
                    Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text("Pesquisar", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    }
                    field()
                }
            },
        )
        IconButton(
            onClick = {
                if (query.isEmpty()) {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                    try {
                        voice.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Busca por voz indisponível neste aparelho.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    onQueryChange("")
                }
            },
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceVariant),
        ) {
            Icon(
                if (query.isEmpty()) AppIcons.Mic else AppIcons.Close,
                contentDescription = if (query.isEmpty()) "Buscar por voz" else "Limpar pesquisa",
                Modifier.size(22.dp),
            )
        }
    }
}

/** Termos recentes da busca principal, do mais novo para o mais antigo. */
internal class RecentSearches(context: Context) {
    private val prefs = context.getSharedPreferences("search", Context.MODE_PRIVATE)

    var terms by mutableStateOf(prefs.getString(RECENTS_KEY, "").orEmpty().split('\n').filter { it.isNotBlank() })
        private set

    fun add(term: String) {
        val clean = term.replace('\n', ' ').trim()
        if (clean.isEmpty()) return
        save((listOf(clean) + terms.filterNot { searchable(it) == searchable(clean) }).take(RECENTS_MAX))
    }

    fun remove(term: String) = save(terms - term)

    fun clear() = save(emptyList())

    private fun save(list: List<String>) {
        terms = list
        prefs.edit().putString(RECENTS_KEY, list.joinToString("\n")).apply()
    }
}

@Composable
internal fun RecentHeader(onClear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "RECENTES",
            Modifier.weight(1f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
        TextButton(onClick = onClear) { Text("Limpar") }
    }
}

@Composable
internal fun RecentRow(term: String, onPick: () -> Unit, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onPick).padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(AppIcons.Clock, contentDescription = null, Modifier.size(18.dp), muted)
        Text(term, Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(onClick = onRemove) {
            Icon(AppIcons.Close, contentDescription = "Remover $term", Modifier.size(16.dp), muted)
        }
    }
}
