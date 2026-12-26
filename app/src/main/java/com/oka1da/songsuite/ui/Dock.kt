package com.oka1da.songsuite.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val STROKE = 1.8f

internal fun icon(build: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply(build)
        .build()

internal fun ImageVector.Builder.line(data: String, width: Float = STROKE) {
    addPath(
        pathData = addPathNodes(data),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
}

// EvenOdd transforma os contornos internos em recortes
internal fun ImageVector.Builder.shape(data: String) {
    addPath(pathData = addPathNodes(data), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd)
}

private const val HOUSE = "M12 3L20.5 10.5H18.5V19.5a1 1 0 0 1-1 1H14V14H10V20.5H6.5a1 1 0 0 1-1-1V10.5H3.5Z"
private const val MIC = "M9 6a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0Z"
private const val MIC_STAND = "M6 11v1a6 6 0 0 0 12 0v-1M12 18v3M9 21h6"
private const val METRONOME = "M9 4h6l5 16H4L9 4Z"

/** Itens do dock, com o ícone de contorno e o preenchido (selecionado). */
enum class DockTab(val label: String, val outline: ImageVector, val filled: ImageVector) {
    Home(
        "Início",
        icon {
            line("M3.5 10.5L12 3l8.5 7.5")
            line("M5.5 9.5v10a1 1 0 0 0 1 1h11a1 1 0 0 0 1-1v-10")
            line("M10 20.5V14h4v6.5")
        },
        icon {
            shape(HOUSE)
            line(HOUSE)
        },
    ),
    Queue(
        "Fila rápida",
        icon {
            line("M4 6h16M4 11h10M4 16h7")
            line("M17 13v8M13 17h8")
        },
        icon {
            line("M4 6h16M4 11h10M4 16h5", 2.6f)
            shape(
                "M17 11.5a5.5 5.5 0 1 0 0 11a5.5 5.5 0 1 0 0-11Z" +
                    "M16.1 14h1.8v2.1H20v1.8h-2.1V20h-1.8v-2.1H14v-1.8h2.1Z",
            )
        },
    ),
    Tuner(
        "Afinador",
        icon {
            line(MIC)
            line(MIC_STAND)
        },
        icon {
            shape(MIC)
            line(MIC)
            line(MIC_STAND, 2.2f)
        },
    ),
    Metronome(
        "Metrônomo",
        icon {
            line(METRONOME)
            line("M7 17h10M12 14l5-9M15.5 5.5L18 7")
        },
        icon {
            // Corpo cheio, com a haste e a base recortadas
            shape("${METRONOME}M7 16h10v1.8H7ZM11.1 13.5L14.4 7.6L16 8.5L12.7 14.4Z")
            line(METRONOME)
            line("M15.4 7.6L17 4.8M15.5 5.5L18 7")
        },
    ),
}

@Composable
fun FloatingDock(selected: DockTab, onSelect: (DockTab) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp).widthIn(max = 480.dp).fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        shadowElevation = 14.dp,
    ) {
        Row(Modifier.padding(6.dp).selectableGroup()) {
            DockTab.entries.forEach { tab ->
                val active = tab == selected
                val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .selectable(selected = active, role = Role.Tab) { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    Arrangement.spacedBy(2.dp),
                    Alignment.CenterHorizontally,
                ) {
                    Icon(if (active) tab.filled else tab.outline, contentDescription = null, Modifier.size(24.dp), color)
                    Text(
                        tab.label,
                        color = color,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun ComingSoonScreen(tab: DockTab) {
    Surface(Modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(tab.filled, contentDescription = null, Modifier.size(56.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            Text(tab.label, Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Disponível em uma próxima atualização",
                Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
