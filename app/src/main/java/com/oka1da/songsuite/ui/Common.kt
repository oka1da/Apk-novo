package com.oka1da.songsuite.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.Normalizer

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

internal val ACCENT_MARKS = Regex("\\p{Mn}+")
internal val HIGHLIGHT_ORANGE = Color(0xFFE08A45)

internal fun normalizeSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(ACCENT_MARKS, "").lowercase()

internal fun matchesQuery(term: String, vararg fields: String): Boolean {
    if (term.isEmpty()) return true
    return fields.any { raw ->
        val normalized = normalizeSearch(raw)
        if (term.length == 1) normalized.startsWith(term) else term in normalized
    }
}

internal fun highlightQueryText(
    text: String,
    query: String,
    color: Color = HIGHLIGHT_ORANGE,
): AnnotatedString {
    val term = normalizeSearch(query.trim())
    if (term.isEmpty() || text.isEmpty()) return AnnotatedString(text)

    val normalizedChars = StringBuilder()
    val originalIndices = ArrayList<Int>(text.length)
    for (i in text.indices) {
        val stripped = Normalizer.normalize(text[i].toString(), Normalizer.Form.NFD)
            .replace(ACCENT_MARKS, "")
            .lowercase()
        for (c in stripped) {
            normalizedChars.append(c)
            originalIndices.add(i)
        }
    }
    val norm = normalizedChars.toString()
    if (term.length == 1 && !norm.startsWith(term)) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        val span = SpanStyle(color = color, fontWeight = FontWeight.Normal)
        if (term.length == 1) {
            val endOrig = originalIndices[term.length - 1] + 1
            addStyle(span, 0, endOrig)
        } else {
            var pos = 0
            while (pos <= norm.length - term.length) {
                val found = norm.indexOf(term, pos)
                if (found < 0) break
                val startOrig = originalIndices[found]
                val endOrig = originalIndices[found + term.length - 1] + 1
                addStyle(span, startOrig, endOrig)
                pos = found + term.length
            }
        }
    }
}

@Composable
internal fun CompactRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    highlightQuery: String = "",
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                highlightQueryText(title, highlightQuery),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    highlightQueryText(subtitle, highlightQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

internal fun Modifier.fadingEdges(top: Dp = 18.dp, bottom: Dp = 24.dp): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val topPx = top.toPx()
            if (topPx > 0f && size.height > topPx) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black),
                        startY = 0f,
                        endY = topPx,
                    ),
                    size = Size(size.width, topPx),
                    blendMode = BlendMode.DstIn,
                )
            }
            val bottomPx = bottom.toPx()
            if (bottomPx > 0f && size.height > bottomPx) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black, Color.Transparent),
                        startY = size.height - bottomPx,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, size.height - bottomPx),
                    size = Size(size.width, bottomPx),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

@Composable
internal fun CleanTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotBlank()) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(capitalization = capitalization, keyboardType = keyboardType),
                cursorBrush = SolidColor(HIGHLIGHT_ORANGE),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                decorationBox = { inner ->
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                    inner()
                },
            )
        }
    }
}
