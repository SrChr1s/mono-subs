package com.monosubs.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.util.Money

/**
 * Cifras de ancho fijo: los montos de una columna quedan alineados y no "bailan" al cambiar.
 * En negrita el "1" tabular de Roboto se dibuja como una barra sin remate (se confunde con el cursor),
 * por eso solo se usa por debajo de [FontWeight.Bold].
 */
private const val TABULAR_NUMBERS = "tnum"

private fun TextStyle.tabular(weight: FontWeight?): TextStyle {
    val w = (weight ?: fontWeight ?: FontWeight.Normal).weight
    return if (w < FontWeight.Bold.weight) copy(fontFeatureSettings = TABULAR_NUMBERS) else this
}

/** Cada suscripción cobra en su propia moneda, así que el monto siempre lleva la suya. */
@Composable
fun MoneyText(
    cents: Long,
    currency: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    fontWeight: FontWeight? = null,
) {
    Text(
        Money.format(cents, currency),
        modifier = modifier,
        color = color,
        style = style.tabular(fontWeight),
        fontWeight = fontWeight,
    )
}

/** Monto protagonista: la parte entera grande y los centavos más chicos. */
@Composable
fun HeroMoney(cents: Long, currency: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val text = Money.format(cents, currency)
    val comma = text.lastIndexOf(',')
    val annotated: AnnotatedString = buildAnnotatedString {
        if (comma < 0) {
            append(text)
        } else {
            append(text.substring(0, comma))
            withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium)) { append(text.substring(comma)) }
        }
    }
    Text(
        annotated,
        modifier = modifier,
        color = color,
        maxLines = 1,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
    )
}

/** Barra horizontal rellena hasta [ratio] (0..1). */
@Composable
fun LinearBar(ratio: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val shape = RoundedCornerShape(height / 2)
    Box(modifier = modifier.fillMaxWidth().height(height).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        Box(Modifier.fillMaxWidth(ratio.coerceIn(0f, 1f)).height(height).clip(shape).background(color))
    }
}

@Composable
fun ListDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = modifier.padding(vertical = 8.dp))
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    mood: MonoMood = MonoMood.SLEEPING,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MonoMascot(mood, size = 140.dp)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction, modifier = Modifier.padding(top = 8.dp)) { Text(actionLabel) }
        }
    }
}

/**
 * Pantalla provisoria de una pestaña: título centrado y el mono con un mensaje.
 * Se reemplaza pestaña por pestaña a medida que se implementan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceholderScreen(title: String, message: String, mood: MonoMood) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { CenterAlignedTopAppBar(title = { Text(title) }) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MascotBubble(mood = mood, message = message)
        }
    }
}

/** Aviso destacado: cotización que falta o prueba por vencer. */
@Composable
fun NoticeCard(text: String, action: String?, onAction: () -> Unit, onClick: (() -> Unit)? = null) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = if (action != null) 4.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}
