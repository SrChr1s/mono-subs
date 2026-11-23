package com.monosubs.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.ui.components.CategoryIconMap
import com.monosubs.app.ui.components.ColorChoices
import com.monosubs.app.ui.components.ColorPicker
import com.monosubs.app.ui.components.IconAvatar
import com.monosubs.app.ui.components.categoryIcon

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(onBack: () -> Unit, viewModel: CategoriesViewModel = hiltViewModel()) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val archivedMessage = stringResource(R.string.category_archived)
    LaunchedEffect(viewModel) { viewModel.archived.collect { snackbar.showSnackbar(archivedMessage) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.categories)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::openNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_category)) },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 96.dp)) {
            items(categories, key = { it.id }) { c ->
                ListItem(
                    headlineContent = { Text(c.name) },
                    leadingContent = { IconAvatar(categoryIcon(c.iconKey), Color(c.colorArgb)) },
                    modifier = Modifier.clickable { viewModel.openEdit(c) },
                )
            }
        }
    }

    viewModel.editing?.let { category ->
        val isNew = category.id == 0L
        AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(stringResource(if (isNew) R.string.new_category else R.string.edit_category)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = viewModel.name,
                        onValueChange = { viewModel.name = it },
                        label = { Text(stringResource(R.string.name)) },
                        isError = viewModel.nameError,
                        supportingText = { if (viewModel.nameError) Text(stringResource(R.string.name_required)) },
                        singleLine = true,
                    )
                    Text(stringResource(R.string.color), style = MaterialTheme.typography.titleSmall)
                    ColorPicker(viewModel.colorArgb, ColorChoices, onSelect = { viewModel.colorArgb = it })
                    Text(stringResource(R.string.icon), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryIconMap.forEach { (key, icon) ->
                            val selected = viewModel.iconKey == key
                            IconAvatar(
                                icon,
                                if (selected) Color(viewModel.colorArgb) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { viewModel.iconKey = key },
                                size = 44.dp,
                            )
                        }
                    }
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
