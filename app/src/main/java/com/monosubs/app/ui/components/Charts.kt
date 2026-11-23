package com.monosubs.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.monosubs.app.R
import com.monosubs.app.util.Money

/** Una barra del gráfico. [isFuture] = proyección (se dibuja atenuada); [isSelected] = resaltada al inicio. */
data class Bar(val title: String, val label: String, val cents: Long, val isFuture: Boolean = false, val isSelected: Boolean = false)

/**
 * Barras de gasto por mes. Tocar una barra muestra su valor; sin selección se muestra la mayor.
 * La línea punteada es el promedio de las barras que ya pasaron; las futuras son proyección y van atenuadas.
 */
@Composable
fun SpendingBarChart(
    bars: List<Bar>,
    color: Color,
    currency: String,
    modifier: Modifier = Modifier,
) {
    var tapped by remember(bars.size) { mutableStateOf<Int?>(null) }
    // Derivados de las barras: se calculan una vez por juego de barras, no en cada recomposición.
    val max = remember(bars) { bars.maxOfOrNull { it.cents }?.coerceAtLeast(1) ?: 1 }
    val average = remember(bars) {
        val past = bars.filter { !it.isFuture }
        if (past.size >= 2) past.sumOf { it.cents } / past.size else 0L
    }
    val selectedIndex = remember(bars) { bars.indexOfFirst { it.isSelected }.takeIf { it >= 0 } }
    val biggest = remember(bars) { bars.maxByOrNull { it.cents }?.takeIf { it.cents > 0 } }
    val highlighted = tapped ?: selectedIndex
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val background = MaterialTheme.colorScheme.background
    val measurer = rememberTextMeasurer()
    val avgStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    val avgText = stringResource(R.string.chart_average)
    val avgLabel = remember(avgText, avgStyle) { measurer.measure(avgText, avgStyle) }
    val maxPrefix = stringResource(R.string.chart_max)

    Column(modifier) {
        // Una línea fija de detalle (no cambia de alto al tocar): valor de la barra tocada o, si no, la mayor.
        val shown = tapped?.let { bars.getOrNull(it) } ?: biggest
        Text(
            text = shown?.let { (if (tapped != null) "" else "$maxPrefix · ") + "${it.title} · ${Money.format(it.cents, currency)}" } ?: " ",
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            maxLines = 1,
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .pointerInput(bars.size) {
                    detectTapGestures { offset ->
                        val slot = size.width / bars.size.coerceAtLeast(1)
                        val index = (offset.x / slot).toInt().coerceIn(0, (bars.size - 1).coerceAtLeast(0))
                        tapped = if (tapped == index) null else index
                    }
                },
        ) {
            val slot = size.width / bars.size.coerceAtLeast(1)
            val barW = (slot * 0.62f).coerceAtMost(20.dp.toPx())
            val radius = CornerRadius(barW / 3)
            val usable = size.height - 6.dp.toPx()
            drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)

            bars.forEachIndexed { i, b ->
                val x = slot * i + (slot - barW) / 2
                if (b.cents <= 0) {
                    // Marca tenue para que el eje no se vea vacío: más clara aún si es un período que no llegó.
                    val stub = 3.dp.toPx()
                    drawRoundRect(
                        gridColor.copy(alpha = if (b.isFuture) 0.5f else 1f),
                        Offset(x, size.height - stub), Size(barW, stub), CornerRadius(stub / 2),
                    )
                    return@forEachIndexed
                }
                val h = (usable * b.cents / max).coerceAtLeast(4.dp.toPx())
                val alpha = (if (highlighted != null && highlighted != i) 0.35f else 1f) * (if (b.isFuture) 0.45f else 1f)
                drawRoundRect(color.copy(alpha = alpha), Offset(x, size.height - h), Size(barW, h), radius)
            }

            if (average > 0) {
                val y = size.height - usable * average / max
                drawLine(
                    labelColor.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y),
                    strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )
                val label = avgLabel
                val top = (y - label.size.height - 2f).coerceAtLeast(0f)
                // Con fondo propio para que no se confunda con una barra que pase por detrás.
                drawRect(background, Offset(0f, top), Size(label.size.width + 8f, label.size.height.toFloat()))
                drawText(label, topLeft = Offset(4f, top))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            bars.forEach {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    // Sin límite de ancho: con 30 barras cada hueco es angosto y la etiqueta puede desbordarlo.
                    Text(
                        it.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(unbounded = true),
                    )
                }
            }
        }
    }
}
