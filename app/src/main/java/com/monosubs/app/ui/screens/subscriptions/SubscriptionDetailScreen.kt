package com.monosubs.app.ui.screens.subscriptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.ui.components.DatePickerDialogFor
import com.monosubs.app.ui.components.EquivalentText
import com.monosubs.app.ui.components.IconAvatar
import com.monosubs.app.ui.components.ListDivider
import com.monosubs.app.ui.components.MoneyText
import com.monosubs.app.ui.components.SectionTitle
import com.monosubs.app.ui.components.categoryIcon
import com.monosubs.app.ui.components.cycleLabel
import com.monosubs.app.ui.components.equivalentLabel
import com.monosubs.app.ui.components.statusLabel
import com.monosubs.app.util.Money
import com.monosubs.app.util.relativeLabel
import com.monosubs.app.util.shortDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: SubscriptionDetailViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var resumeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.finished) { if (viewModel.finished) onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ui?.sub?.name.orEmpty(), maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                },
                actions = {
                    IconButton(onClick = { onEdit(viewModel.id) }) { Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit)) }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options)) }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete)) },
                                onClick = { menuOpen = false; confirmDelete = true },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            ui?.sub?.status?.let { status ->
                ActionBar(status, onPause = viewModel::pause, onCancel = viewModel::cancel, onResume = { resumeDialog = true })
            }
        },
    ) { padding ->
        val detail = ui
        if (detail == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val sub = detail.sub
        val today = LocalDate.now()
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    IconAvatar(categoryIcon(detail.category?.iconKey), Color(detail.category?.colorArgb ?: 0xFF90A4AE), size = 56.dp)
                    Column {
                        MoneyText(detail.taxed.total, sub.currency, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        EquivalentText(detail.taxed.total, sub.currency, style = MaterialTheme.typography.bodyMedium)
                        Text(cycleLabel(sub.cycle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (detail.taxed.tax > 0) {
                            Text(
                                stringResource(R.string.price_plus_taxes, Money.format(detail.taxed.base, sub.currency), Money.format(detail.taxed.tax, sub.currency)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                ListDivider()
                InfoRow(stringResource(R.string.status), statusLabel(sub.status))
                detail.category?.let { InfoRow(stringResource(R.string.category), it.name) }
                detail.next?.let { InfoRow(stringResource(R.string.next_charge), "${it.shortDate(today)} · ${it.relativeLabel(today).lowercase()}") }
                sub.trialEndDate?.let(LocalDate::ofEpochDay)?.takeIf { it >= today }?.let {
                    InfoRow(stringResource(R.string.free_trial), stringResource(R.string.trial_until, it.shortDate(today)))
                }
                InfoRow(
                    stringResource(R.string.monthly_equivalent),
                    stringResource(R.string.per_month, Money.format(detail.monthly.cents, detail.monthly.currency)),
                    extra = equivalentLabel(detail.monthly.cents, detail.monthly.currency),
                )
                if (sub.note.isNotBlank()) InfoRow(stringResource(R.string.note), sub.note)
                ListDivider()
            }
            if (detail.upcoming.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.upcoming_charges), Modifier.padding(horizontal = 16.dp)) }
                items(detail.upcoming) { date ->
                    // Pasado el mes, la etiqueta relativa ya es la fecha misma: no se repite.
                    val relative = date.relativeLabel(today).lowercase()
                    InfoRow(date.shortDate(today), relative.takeIf { it != date.shortDate(today).lowercase() }.orEmpty())
                }
            }
            item {
                SectionTitle(stringResource(R.string.paid_total), Modifier.padding(horizontal = 16.dp))
                if (detail.paid.isEmpty()) {
                    Text(stringResource(R.string.no_charges_yet), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                } else {
                    detail.paid.forEach { paid ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            MoneyText(paid.cents, paid.currency, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (detail.charges.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.charge_history), Modifier.padding(horizontal = 16.dp)) }
                items(detail.charges, key = { it.id }) { charge ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(LocalDate.ofEpochDay(charge.date).shortDate(today), style = MaterialTheme.typography.bodyLarge)
                        Column(horizontalAlignment = Alignment.End) {
                            MoneyText(charge.amountCents, charge.currency)
                            if (charge.taxCents > 0) {
                                Text(
                                    stringResource(R.string.includes_taxes, Money.format(charge.taxCents, charge.currency)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    ListDivider()
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_subscription_title)) },
            text = { Text(stringResource(R.string.delete_subscription_message)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; viewModel.delete() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (resumeDialog) {
        DatePickerDialogFor(
            initial = LocalDate.now(),
            onDismiss = { resumeDialog = false },
            onPick = { resumeDialog = false; viewModel.resume(it) },
            title = stringResource(R.string.resume_title),
        )
    }
}

/** Acciones según el estado: lo habitual (pausar / reanudar) destacado y cancelar siempre a mano. */
@Composable
private fun ActionBar(status: SubStatus, onPause: () -> Unit, onCancel: () -> Unit, onResume: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (status) {
            SubStatus.ACTIVE -> {
                OutlinedButton(onClick = onPause, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.pause)) }
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel_subscription)) }
            }
            SubStatus.PAUSED -> {
                Button(onClick = onResume, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.resume)) }
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel_subscription)) }
            }
            SubStatus.CANCELLED -> Button(onClick = onResume, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.reactivate)) }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, extra: String? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 16.dp)) {
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (extra != null) Text(extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
