package com.monosubs.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.monosubs.app.domain.MonoMood

/**
 * El mono en una pose. Es decorativo: el sentido lo da el texto que lo acompaña.
 * [bounce] da un saltito al aparecer y cuando cambia la pose; [continuous] lo hace rebotar sin parar
 * (solo para la bienvenida: una animación infinita redibuja la pantalla todo el tiempo).
 */
@Composable
fun MonoMascot(
    mood: MonoMood,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    bounce: Boolean = true,
    continuous: Boolean = false,
) {
    val hop = remember { Animatable(0f) }
    LaunchedEffect(mood, bounce, continuous) {
        if (bounce && !continuous) {
            hop.animateTo(-8f, tween(160, easing = FastOutSlowInEasing))
            hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    val loop = if (continuous) {
        rememberInfiniteTransition(label = "mono-bounce").animateFloat(
            initialValue = 0f, targetValue = -6f,
            animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "mono-dy",
        )
    } else null
    Image(
        painter = painterResource(mood.drawable),
        contentDescription = null,
        modifier = modifier
            .size(size)
            // Se lee dentro de graphicsLayer: el movimiento solo invalida el dibujo, no recompone.
            .graphicsLayer { translationY = (loop?.value ?: hop.value) * density }
            .clearAndSetSemantics { },
    )
}

/** Mono con globo de diálogo a la derecha. */
@Composable
fun MascotBubble(
    mood: MonoMood,
    message: String,
    modifier: Modifier = Modifier,
    mascotSize: Dp = 96.dp,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MonoMascot(mood, size = mascotSize)
        Surface(
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        ) {
            Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        }
    }
}
