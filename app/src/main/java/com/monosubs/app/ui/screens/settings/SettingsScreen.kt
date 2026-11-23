package com.monosubs.app.ui.screens.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monosubs.app.R
import com.monosubs.app.data.repository.ThemeMode
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.domain.TAXED_CURRENCY
import com.monosubs.app.ui.components.DropdownField
import com.monosubs.app.ui.components.MonoMascot
import com.monosubs.app.ui.components.RemindOptions
import com.monosubs.app.ui.components.SectionTitle
import com.monosubs.app.ui.components.remindLabel
import com.monosubs.app.util.Percent
import com.monosubs.app.util.SupportedCurrencies
import com.monosubs.app.work.canPostNotifications
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenRates: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTaxes: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasRates by viewModel.hasRates.collectAsStateWithLifecycle()
    val taxTotalBp by viewModel.taxTotalBp.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val resources = LocalResources.current
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var pendingCurrency by remember { mutableStateOf<String?>(null) }

    // Con los avisos activos pero las notificaciones bloqueadas no llegaría nada: se muestra y se ofrece arreglarlo.
    var canNotify by remember { mutableStateOf(context.canPostNotifications()) }
    LifecycleResumeEffect(Unit) {
        canNotify = context.canPostNotifications()
        onPauseOrDispose { }
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = context.canPostNotifications()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { m ->
            snackbar.showSnackbar(
                when (m) {
                    is SettingsViewModel.Message.Res -> resources.getString(m.id)
                    is SettingsViewModel.Message.Text -> m.text
                },
            )
        }
    }

    val today = LocalDate.now()
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(viewModel::exportJson) }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { it?.let(viewModel::exportCsv) }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pendingImport = it }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionTitle(stringResource(R.string.onboarding_currency))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SupportedCurrencies.forEach { code ->
                    FilterChip(
                        selected = settings.mainCurrency == code,
                        onClick = {
                            when {
                                code == settings.mainCurrency -> Unit
                                hasRates -> pendingCurrency = code
                                else -> viewModel.setMainCurrency(code)
                            }
                        },
                        label = { Text(code) },
                    )
                }
            }
            Text(
                stringResource(R.string.main_currency_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.rates_title)) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenRates),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.taxes_title)) },
                supportingContent = if (settings.mainCurrency == TAXED_CURRENCY) ({ Text(stringResource(R.string.taxes_not_applied)) }) else null,
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (taxTotalBp > 0) Text(Percent.format(taxTotalBp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                },
                modifier = Modifier.clickable(onClick = onOpenTaxes),
            )

            SectionTitle(stringResource(R.string.reminders_section))
            ListItem(
                headlineContent = { Text(stringResource(R.string.enable_reminders)) },
                supportingContent = { Text(stringResource(R.string.enable_reminders_hint)) },
                trailingContent = {
                    Switch(checked = settings.remindersEnabled, onCheckedChange = { on ->
                        viewModel.setRemindersEnabled(on)
                        if (on && !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    })
                },
            )
            if (settings.remindersEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                    DropdownField(
                        label = stringResource(R.string.remind_advance),
                        selectedText = remindLabel(settings.defaultRemindDaysBefore),
                        options = RemindOptions.filterNotNull(),
                        optionLabel = { remindLabel(it) },
                        onSelect = viewModel::setRemindDays,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownField(
                        label = stringResource(R.string.remind_hour),
                        selectedText = stringResource(R.string.hour_format, settings.reminderHour),
                        options = (0..23).toList(),
                        optionLabel = { stringResource(R.string.hour_format, it) },
                        onSelect = viewModel::setReminderHour,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!canNotify) {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.notifications_blocked),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { openNotificationSettings(context) }) { Text(stringResource(R.string.open_system_settings)) }
                    }
                }
            }

            SectionTitle(stringResource(R.string.appearance))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = {
                            Text(
                                stringResource(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> R.string.theme_system
                                        ThemeMode.LIGHT -> R.string.theme_light
                                        ThemeMode.DARK -> R.string.theme_dark
                                    },
                                ),
                            )
                        },
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.dynamic_color)) },
                    supportingContent = { Text(stringResource(R.string.dynamic_color_hint)) },
                    trailingContent = { Switch(checked = settings.dynamicColor, onCheckedChange = viewModel::setDynamicColor) },
                    modifier = Modifier.clickable { viewModel.setDynamicColor(!settings.dynamicColor) },
                )
            }

            SectionTitle(stringResource(R.string.organize))
            ListItem(
                headlineContent = { Text(stringResource(R.string.categories)) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenCategories),
            )

            SectionTitle(stringResource(R.string.data))
            ListItem(
                headlineContent = { Text(stringResource(R.string.export_backup)) },
                supportingContent = { Text(stringResource(R.string.export_backup_hint)) },
                modifier = Modifier.clickable { exportJson.launch("mono-subs-backup-$today.json") },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.import_backup)) },
                supportingContent = { Text(stringResource(R.string.import_backup_hint)) },
                modifier = Modifier.clickable { importJson.launch(arrayOf("*/*")) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.export_csv)) },
                supportingContent = { Text(stringResource(R.string.export_csv_hint)) },
                modifier = Modifier.clickable { exportCsv.launch("mono-subs-cobros-$today.csv") },
            )

            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MonoMascot(MonoMood.SITTING, size = 96.dp)
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.version, appVersion(context)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.about_tagline), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = { Text(stringResource(R.string.import_confirm_message)) },
            confirmButton = { TextButton(onClick = { pendingImport = null; viewModel.importJson(uri) }) { Text(stringResource(R.string.replace)) } },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    pendingCurrency?.let { code ->
        AlertDialog(
            onDismissRequest = { pendingCurrency = null },
            title = { Text(stringResource(R.string.change_currency_title)) },
            text = { Text(stringResource(R.string.change_currency_message, settings.mainCurrency, code)) },
            confirmButton = { TextButton(onClick = { pendingCurrency = null; viewModel.setMainCurrency(code) }) { Text(stringResource(R.string.change)) } },
            dismissButton = { TextButton(onClick = { pendingCurrency = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private fun appVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
