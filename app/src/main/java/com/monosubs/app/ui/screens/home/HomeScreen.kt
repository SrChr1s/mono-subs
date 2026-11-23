package com.monosubs.app.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.ui.components.EmptyState
import com.monosubs.app.ui.components.HeroMoney
import com.monosubs.app.ui.components.IconAvatar
import com.monosubs.app.ui.components.LinearBar
import com.monosubs.app.ui.components.ListDivider
import com.monosubs.app.ui.components.MoneyText
import com.monosubs.app.ui.components.SectionTitle
import com.monosubs.app.ui.components.categoryIcon
import com.monosubs.app.util.Money
import com.monosubs.app.util.relativeLabel
import com.monosubs.app.util.shortDate
import java.time.LocalDate

private val NO_CATEGORY_COLOR = Color(0xFF90A4AE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSubscription: (Long) -> Unit,
    onAddSubscription: () -> Unit,
    onOpenRates: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.home_title)) }) },
    ) { padding ->
        val ui = state ?: return@Scaffold
        if (ui.activeCount == 0) {
            EmptyState(
                title = stringResource(R.string.home_empty_title),
                message = stringResource(R.string.home_empty_message),
                modifier = Modifier.padding(padding),
                mood = MonoMood.WAVE,
                actionLabel = stringResource(R.string.add_subscription),
                onAction = onAddSubscription,
            )
            return@Scaffold
        }
        val today = LocalDate.now()
        LazyColumn(Modifier.padding(padding)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.home_monthly), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HeroMoney(ui.monthlyCents, ui.mainCurrency)
                    Text(
                        stringResource(R.string.home_yearly, Money.format(ui.yearlyCents, ui.mainCurrency)) + " · " +
                            pluralStringResource(R.plurals.active_count, ui.activeCount, ui.activeCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (ui.missingCurrencies.isNotEmpty()) {
                item {
                    Notice(
                        text = stringResource(R.string.missing_rate_message, ui.missingCurrencies.joinToString(", ")),
                        action = stringResource(R.string.load_rate),
                        onAction = onOpenRates,
                    )
                }
            }
            items(ui.trials, key = { "trial-${it.sub.id}" }) { trial ->
                Notice(
                    text = stringResource(R.string.trial_ending, trial.sub.name, trial.endsOn.relativeLabel(today).lowercase()),
                    action = null,
                    onAction = {},
                    onClick = { onOpenSubscription(trial.sub.id) },
                )
            }
            if (ui.categories.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.by_category), Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                items(ui.categories, key = { "cat-${it.category?.id}" }) { row -> CategoryLine(row, ui.mainCurrency) }
            }
            item { SectionTitle(stringResource(R.string.upcoming_30), Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            if (ui.upcoming.isEmpty()) {
                item {
                    Text(stringResource(R.string.no_upcoming), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
            }
            ui.upcoming.forEach { group ->
                item(key = "day-${group.date}") {
                    Text(
                        "${group.date.relativeLabel(today).replaceFirstChar { it.titlecase() }} · ${group.date.shortDate(today)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                }
                items(group.charges, key = { "up-${group.date}-${it.sub.id}" }) { charge ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenSubscription(charge.sub.id) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconAvatar(categoryIcon(charge.category?.iconKey), Color(charge.category?.colorArgb ?: 0xFF90A4AE), size = 36.dp)
                        Text(charge.sub.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        MoneyText(charge.sub.amountCents, charge.sub.currency, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CategoryLine(row: CategoryRow, currency: String) {
    val color = row.category?.let { Color(it.colorArgb) } ?: NO_CATEGORY_COLOR
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconAvatar(categoryIcon(row.category?.iconKey), color, size = 32.dp)
            Text(row.category?.name ?: stringResource(R.string.no_category), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${row.percent} %", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MoneyText(row.monthlyCents, currency, fontWeight = FontWeight.SemiBold)
        }
        LinearBar(row.percent / 100f, color)
    }
}

/** Aviso destacado: cotización que falta o prueba por vencer. */
@Composable
private fun Notice(text: String, action: String?, onAction: () -> Unit, onClick: (() -> Unit)? = null) {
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
