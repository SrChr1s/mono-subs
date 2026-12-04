package com.monosubs.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.monosubs.app.R
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.Rates
import com.monosubs.app.domain.convert
import com.monosubs.app.util.Money

/** Cotizaciones vigentes para toda la UI; null mientras cargan. */
val LocalRates = compositionLocalOf<Rates?> { null }

/** «≈ $ 39.700,00»: el monto de otra moneda pasado a la principal; null si ya está en la principal o falta cotización. */
@Composable
fun equivalentLabel(cents: Long, currency: String): String? {
    val rates = LocalRates.current ?: return null
    if (currency == rates.main) return null
    val converted = rates.convert(Amount(cents, currency)) ?: return null
    return stringResource(R.string.equivalent_to, Money.format(converted, rates.main))
}

/** El equivalente en la moneda principal en chico, para poner debajo de un monto en otra moneda. */
@Composable
fun EquivalentText(
    cents: Long,
    currency: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val label = equivalentLabel(cents, currency) ?: return
    Text(label, modifier = modifier, style = style, color = color)
}
