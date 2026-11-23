package com.monosubs.app.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.monosubs.app.domain.percentages
import com.monosubs.app.ui.components.Bar
import com.monosubs.app.ui.components.EmptyState
import com.monosubs.app.ui.components.HeroMoney
import com.monosubs.app.ui.components.IconAvatar
import com.monosubs.app.ui.components.LinearBar
import com.monosubs.app.ui.components.MoneyText
import com.monosubs.app.ui.components.NoticeCard
import com.monosubs.app.ui.components.SectionTitle
import com.monosubs.app.ui.components.SpendingBarChart
import com.monosubs.app.ui.components.categoryIcon
import com.monosubs.app.util.Money
import com.monosubs.app.util.label
import com.monosubs.app.util.shortLabel

private val NO_CATEGORY_COLOR = Color(0xFF90A4AE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(onOpenRates: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.stats_title)) }) },
    ) { padding ->
        val ui = state ?: return@Scaffold
        if (!ui.hasData) {
            EmptyState(
                title = stringResource(R.string.stats_empty_title),
                message = stringResource(R.string.stats_empty_message),
                modifier = Modifier.padding(padding),
                mood = MonoMood.THINKING,
            )
            return@Scaffold
        }
        val stats = ui.stats
        val bars = remember(stats) {
            stats.months.map { Bar(it.month.label(), it.month.shortLabel(), it.cents, isFuture = it.isFuture) }
        }
        val categoryShares = remember(stats) { percentages(stats.paidByCategory.map { it.cents }) }

        LazyColumn(Modifier.padding(padding)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.stats_paid_title, PAST_MONTHS + 1),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HeroMoney(stats.paidCents, ui.mainCurrency)
                }
            }
            if (stats.missingCurrencies.isNotEmpty()) {
                item {
                    NoticeCard(
                        text = stringResource(R.string.missing_rate_stats, stats.missingCurrencies.joinToString(", ")),
                        action = stringResource(R.string.load_rate),
                        onAction = onOpenRates,
                    )
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SectionTitle(stringResource(R.string.stats_by_month), Modifier.padding(top = 8.dp))
                    SpendingBarChart(bars, MaterialTheme.colorScheme.primary, ui.mainCurrency)
                    Text(
                        stringResource(R.string.stats_by_month_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            if (stats.paidByCategory.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.stats_by_category), Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                items(stats.paidByCategory.size, key = { "cat-${stats.paidByCategory[it].categoryId}" }) { i ->
                    val row = stats.paidByCategory[i]
                    val category = row.categoryId?.let(ui.categories::get)
                    val color = category?.let { Color(it.colorArgb) } ?: NO_CATEGORY_COLOR
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconAvatar(categoryIcon(category?.iconKey), color, size = 32.dp)
                            Text(category?.name ?: stringResource(R.string.no_category), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${categoryShares[i]} %", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(row.cents, ui.mainCurrency, fontWeight = FontWeight.SemiBold)
                        }
                        LinearBar(categoryShares[i] / 100f, color)
                    }
                }
            }
            ui.savings?.let { savings ->
                item {
                    SectionTitle(stringResource(R.string.stats_savings_title), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    Text(
                        pluralStringResource(
                            R.plurals.stats_savings_message, savings.count,
                            savings.count, Money.format(savings.monthlyCents, ui.mainCurrency), Money.format(savings.yearlyCents, ui.mainCurrency),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
