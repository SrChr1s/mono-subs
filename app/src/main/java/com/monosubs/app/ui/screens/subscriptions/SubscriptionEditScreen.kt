package com.monosubs.app.ui.screens.subscriptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.domain.CycleUnit
import com.monosubs.app.domain.taxesApply
import com.monosubs.app.domain.withTaxes
import com.monosubs.app.ui.components.AmountField
import com.monosubs.app.ui.components.CategoryGrid
import com.monosubs.app.ui.components.DatePickerField
import com.monosubs.app.ui.components.DropdownField
import com.monosubs.app.ui.components.equivalentLabel
import com.monosubs.app.ui.components.RemindOptions
import com.monosubs.app.ui.components.cycleUnitLabel
import com.monosubs.app.ui.components.remindLabel
import com.monosubs.app.util.Money
import com.monosubs.app.util.Percent
import com.monosubs.app.util.SupportedCurrencies

private data class CyclePreset(val labelRes: Int, val unit: CycleUnit, val every: Int)

private val presets = listOf(
    CyclePreset(R.string.cycle_weekly, CycleUnit.WEEK, 1),
    CyclePreset(R.string.cycle_monthly, CycleUnit.MONTH, 1),
    CyclePreset(R.string.cycle_quarterly, CycleUnit.MONTH, 3),
    CyclePreset(R.string.cycle_yearly, CycleUnit.YEAR, 1),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionEditScreen(onClose: () -> Unit, viewModel: SubscriptionEditViewModel = hiltViewModel()) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val nameFocus = remember { FocusRequester() }

    LaunchedEffect(viewModel.finished) { if (viewModel.finished) onClose() }
    // Una suscripción nueva arranca con el teclado abierto en el nombre; al editar una existente no.
    LaunchedEffect(viewModel.loading) {
        if (!viewModel.loading && !viewModel.isEditing) runCatching { nameFocus.requestFocus() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (viewModel.isEditing) R.string.edit_subscription else R.string.new_subscription)) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                },
            )
        },
        bottomBar = {
            Button(
                onClick = viewModel::save,
                enabled = !viewModel.loading,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) { Text(stringResource(R.string.save)) }
        },
    ) { padding ->
        if (viewModel.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = viewModel.name,
                onValueChange = { viewModel.name = it },
                label = { Text(stringResource(R.string.name)) },
                isError = viewModel.nameError,
                supportingText = if (viewModel.nameError) ({ Text(stringResource(R.string.name_required)) }) else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
            )

            AmountField(
                value = viewModel.amountText,
                onValueChange = { viewModel.amountText = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                currency = viewModel.currency,
                isError = viewModel.amountError,
            )
            DropdownField(
                label = stringResource(R.string.currency),
                selectedText = currencyLabel(viewModel.currency),
                options = SupportedCurrencies,
                optionLabel = { currencyLabel(it) },
                onSelect = { viewModel.currency = it },
                modifier = Modifier.fillMaxWidth(),
            )

            val mainCurrency by viewModel.mainCurrency.collectAsStateWithLifecycle()
            val taxTotalBp by viewModel.taxTotalBp.collectAsStateWithLifecycle()
            if (taxesApply(viewModel.currency, mainCurrency)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.add_taxes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = viewModel.includeTaxes, onCheckedChange = { viewModel.includeTaxes = it })
                    }
                    if (taxTotalBp == 0) {
                        HintText(stringResource(R.string.add_taxes_none))
                    } else if (viewModel.includeTaxes) {
                        val total = viewModel.taxedPreviewCents
                        HintText(
                            if (total == null) stringResource(R.string.add_taxes_preview_no_amount, Percent.format(taxTotalBp))
                            else stringResource(R.string.add_taxes_preview, Percent.format(taxTotalBp), Money.format(total, viewModel.currency)),
                        )
                    }
                }
            }

            // Lo que se va a pagar (con impuestos si corresponde) pasado a la moneda principal.
            val payable = viewModel.amountCents?.let {
                if (taxesApply(viewModel.currency, mainCurrency) && viewModel.includeTaxes) withTaxes(it, taxTotalBp).total else it
            }
            payable?.let { equivalentLabel(it, viewModel.currency) }?.let { HintText(it) }

            SectionLabel(stringResource(R.string.billing_cycle))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = viewModel.cycleUnit == preset.unit && viewModel.every == preset.every,
                        onClick = { viewModel.setPreset(preset.unit, preset.every) },
                        label = { Text(stringResource(preset.labelRes)) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = viewModel.everyText,
                    onValueChange = { viewModel.everyText = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.cycle_every)) },
                    isError = viewModel.everyError,
                    supportingText = if (viewModel.everyError) ({ Text(stringResource(R.string.invalid_every)) }) else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.4f),
                )
                val count = viewModel.every ?: 1
                DropdownField(
                    label = stringResource(R.string.cycle_unit),
                    selectedText = cycleUnitLabel(viewModel.cycleUnit, count),
                    options = CycleUnit.entries,
                    optionLabel = { cycleUnitLabel(it, count) },
                    onSelect = { viewModel.cycleUnit = it },
                    modifier = Modifier.weight(0.6f),
                )
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.free_trial), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = viewModel.trial, onCheckedChange = { viewModel.trial = it })
            }
            if (viewModel.trial) {
                DatePickerField(stringResource(R.string.trial_ends), viewModel.trialEnd, { viewModel.trialEnd = it }, Modifier.fillMaxWidth())
                HintText(stringResource(R.string.trial_hint))
            } else {
                DatePickerField(stringResource(R.string.charge_date), viewModel.anchor, { viewModel.anchor = it }, Modifier.fillMaxWidth())
                HintText(stringResource(R.string.charge_date_hint))
            }

            SectionLabel(stringResource(R.string.category))
            CategoryGrid(
                categories = categories,
                selectedId = viewModel.categoryId,
                onSelect = { id -> viewModel.categoryId = if (viewModel.categoryId == id) null else id },
            )

            DropdownField(
                label = stringResource(R.string.remind_label),
                selectedText = remindLabel(viewModel.remindDaysBefore),
                options = RemindOptions,
                optionLabel = { remindLabel(it) },
                onSelect = { viewModel.remindDaysBefore = it },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = viewModel.note,
                onValueChange = { viewModel.note = it },
                label = { Text(stringResource(R.string.note)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.size(4.dp))
        }
    }
}

/** "USD (US$)", pero solo "EUR" cuando el símbolo repite el código. */
private fun currencyLabel(code: String): String {
    val symbol = Money.symbol(code)
    return if (symbol == code) code else "$code ($symbol)"
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
