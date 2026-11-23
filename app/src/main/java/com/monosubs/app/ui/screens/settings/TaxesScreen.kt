package com.monosubs.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.ui.components.ListDivider
import com.monosubs.app.util.Percent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaxesScreen(onBack: () -> Unit, viewModel: TaxesViewModel = hiltViewModel()) {
    val taxes by viewModel.taxes.collectAsStateWithLifecycle()
    val totalBp by viewModel.totalBp.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.taxes_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::openNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_tax)) },
            )
        },
    ) { padding ->
        val list = taxes ?: return@Scaffold
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Text(
                    stringResource(R.string.taxes_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (list.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.taxes_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                }
            }
            items(list, key = { it.id }) { tax ->
                ListItem(
                    headlineContent = { Text(tax.name) },
                    trailingContent = { Text(Percent.format(tax.basisPoints), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.clickable { viewModel.openEdit(tax) },
                )
            }
            if (list.size > 1) {
                item {
                    ListDivider(Modifier.padding(top = 8.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(stringResource(R.string.taxes_total), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(Percent.format(totalBp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    viewModel.editing?.let { tax ->
        val isNew = tax.id == 0L
        AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(stringResource(if (isNew) R.string.new_tax else R.string.edit_tax)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = viewModel.name,
                        onValueChange = { viewModel.name = it },
                        label = { Text(stringResource(R.string.tax_name)) },
                        isError = viewModel.nameError,
                        supportingText = { if (viewModel.nameError) Text(stringResource(R.string.name_required)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = viewModel.percentText,
                        onValueChange = { viewModel.percentText = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                        label = { Text(stringResource(R.string.tax_percent)) },
                        suffix = { Text("%") },
                        isError = viewModel.percentError,
                        supportingText = { if (viewModel.percentError) Text(stringResource(R.string.invalid_percent)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                }
            },
            confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(R.string.save)) } },
            dismissButton = {
                Row {
                    if (!isNew) {
                        TextButton(onClick = viewModel::remove) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = viewModel::dismiss) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
}
