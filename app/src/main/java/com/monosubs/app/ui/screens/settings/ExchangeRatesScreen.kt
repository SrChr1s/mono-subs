package com.monosubs.app.ui.screens.settings

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.domain.UsdRateTypes
import com.monosubs.app.ui.components.SectionTitle
import com.monosubs.app.util.RateFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExchangeRatesScreen(onBack: () -> Unit, viewModel: ExchangeRatesViewModel = hiltViewModel()) {
    val state by viewModel.ui.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.rates_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        val ui = state
        if (ui == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.rates_hint, ui.main), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (ui.showUsdType) {
                SectionTitle(stringResource(R.string.usd_rate_type))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UsdRateTypes.forEach { type ->
                        FilterChip(selected = ui.usdType == type, onClick = { viewModel.selectUsdType(type) }, label = { Text(usdTypeLabel(type)) })
                    }
                }
                if (ui.usdType == "tarjeta") {
                    Text(stringResource(R.string.usd_rate_card_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (ui.rows.isEmpty()) {
                Text(stringResource(R.string.rates_empty), style = MaterialTheme.typography.bodyMedium)
            }
            ui.rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.rate_label, row.currency), style = MaterialTheme.typography.titleMedium)
                    Text(
                        row.micros?.let { "${RateFormat.formatMicros(it)} ${ui.main}" } ?: stringResource(R.string.rate_missing),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (row.micros == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Text(
                if (ui.syncedAt == 0L) stringResource(R.string.rates_never_updated)
                else stringResource(
                    R.string.rates_updated,
                    DateUtils.getRelativeTimeSpanString(ui.syncedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (viewModel.failed) {
                Text(stringResource(R.string.rates_update_failed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(onClick = viewModel::refresh, enabled = !viewModel.refreshing, modifier = Modifier.fillMaxWidth()) {
                if (viewModel.refreshing) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.rates_refresh))
                }
            }
            Text(stringResource(R.string.rates_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun usdTypeLabel(type: String): String = stringResource(
    when (type) {
        "oficial" -> R.string.usd_type_oficial
        "mayorista" -> R.string.usd_type_mayorista
        "bolsa" -> R.string.usd_type_bolsa
        "contadoconliqui" -> R.string.usd_type_ccl
        "blue" -> R.string.usd_type_blue
        "cripto" -> R.string.usd_type_cripto
        else -> R.string.usd_type_tarjeta
    },
)
