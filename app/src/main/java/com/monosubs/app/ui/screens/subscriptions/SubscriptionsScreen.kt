package com.monosubs.app.ui.screens.subscriptions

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.ui.components.EmptyState
import com.monosubs.app.ui.components.EquivalentText
import com.monosubs.app.ui.components.IconAvatar
import com.monosubs.app.ui.components.ListDivider
import com.monosubs.app.ui.components.MoneyText
import com.monosubs.app.ui.components.categoryIcon
import com.monosubs.app.ui.components.cycleLabel
import com.monosubs.app.util.relativeLabel
import com.monosubs.app.util.shortDate
import com.monosubs.app.util.toLocalDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    viewModel: SubscriptionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(SubStatus.ACTIVE) }
    val listState = rememberLazyListState()
    // El botón muestra el texto arriba de todo y solo el ícono cuando se baja por la lista.
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.subscriptions_title)) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                expanded = fabExpanded,
                icon = { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_subscription)) },
                text = { Text(stringResource(R.string.add_short)) },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab.ordinal, containerColor = Color.Transparent) {
                SubStatus.entries.forEach { status ->
                    Tab(
                        selected = status == tab,
                        onClick = { tab = status },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = {
                            Text(
                                stringResource(
                                    when (status) {
                                        SubStatus.ACTIVE -> R.string.tab_active
                                        SubStatus.PAUSED -> R.string.tab_paused
                                        SubStatus.CANCELLED -> R.string.tab_cancelled
                                    },
                                ),
                            )
                        },
                    )
                }
            }
            val ui = state ?: return@Column
            val items = ui.byStatus[tab].orEmpty()
            if (items.isEmpty()) {
                val (title, message, mood) = when (tab) {
                    SubStatus.ACTIVE -> Triple(R.string.subscriptions_empty_title, R.string.subscriptions_empty_message, MonoMood.SLEEPING)
                    SubStatus.PAUSED -> Triple(R.string.paused_empty_title, R.string.paused_empty_message, MonoMood.SITTING)
                    SubStatus.CANCELLED -> Triple(R.string.cancelled_empty_title, R.string.cancelled_empty_message, MonoMood.SAVING)
                }
                EmptyState(stringResource(title), stringResource(message), mood = mood)
            } else {
                LazyColumn(state = listState) {
                    items(items, key = { it.sub.id }) { item ->
                        SubscriptionRow(item, onClick = { onOpen(item.sub.id) })
                        ListDivider()
                    }
                    // Aire al final para que el botón flotante no tape el último ítem.
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionRow(item: SubItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sub = item.sub
    val today = LocalDate.now()
    val statusText = when (sub.status) {
        SubStatus.ACTIVE -> {
            val trialEnd = sub.trialEndDate?.let(LocalDate::ofEpochDay)?.takeIf { it >= today }
            when {
                trialEnd != null -> stringResource(R.string.trial_until, trialEnd.relativeLabel(today).lowercase())
                item.next != null -> stringResource(R.string.charges_next, item.next.relativeLabel(today).lowercase())
                else -> null
            }
        }
        SubStatus.PAUSED -> stringResource(R.string.paused_since, sub.statusChangedAt.toLocalDate().shortDate(today))
        SubStatus.CANCELLED -> stringResource(R.string.cancelled_on, sub.statusChangedAt.toLocalDate().shortDate(today))
    }
    val subtitle = listOfNotNull(item.category?.name, statusText).joinToString(" · ")

    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconAvatar(categoryIcon(item.category?.iconKey), Color(item.category?.colorArgb ?: 0xFF90A4AE), size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(sub.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(item.amountCents, sub.currency, fontWeight = FontWeight.SemiBold)
            EquivalentText(item.amountCents, sub.currency)
            Text(listOfNotNull(cycleLabel(sub.cycle), stringResource(R.string.with_taxes_short).takeIf { item.taxed }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
