package com.monosubs.app.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.R
import com.monosubs.app.data.MascotEventBus
import com.monosubs.app.data.backup.BackupManager
import com.monosubs.app.data.backup.InvalidBackupException
import com.monosubs.app.data.repository.AppSettings
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.data.repository.ThemeMode
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.work.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val rates: ExchangeRateRepository,
    taxes: TaxRepository,
    private val backup: BackupManager,
    private val scheduler: ReminderScheduler,
    private val mascot: MascotEventBus,
) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    /** Suma de los impuestos cargados, en puntos básicos (para mostrarla en la fila de Ajustes). */
    val taxTotalBp: StateFlow<Int> =
        taxes.observeTotalBp().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Si hay cotizaciones cargadas: cambiar la moneda principal las invalida y hay que avisarlo. */
    val hasRates: StateFlow<Boolean> =
        rates.observeMicros().map { it.isNotEmpty() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Mensajes de resultado para el snackbar: recurso de texto o mensaje de error ya armado. */
    private val _messages = Channel<Message>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    sealed interface Message {
        data class Res(val id: Int) : Message
        data class Text(val text: String) : Message
    }

    fun setMainCurrency(code: String) = viewModelScope.launch {
        if (code == settings.value.mainCurrency) return@launch
        // Las cotizaciones valen respecto de la moneda anterior: dejarlas daría totales silenciosamente mal.
        rates.clear()
        repository.setMainCurrency(code)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { repository.setDynamicColor(enabled) }

    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setRemindersEnabled(enabled)
        if (enabled) scheduler.schedule(repository.settings.first().reminderHour, replace = true) else scheduler.cancel()
    }

    fun setRemindDays(days: Int) = viewModelScope.launch { repository.setDefaultRemindDaysBefore(days) }

    fun setReminderHour(hour: Int) = viewModelScope.launch {
        repository.setReminderHour(hour)
        if (repository.settings.first().remindersEnabled) scheduler.schedule(hour, replace = true)
    }

    fun exportJson(uri: Uri) = run(R.string.backup_exported) { backup.exportJson(uri) }
    fun exportCsv(uri: Uri) = run(R.string.csv_exported) { backup.exportCsv(uri) }
    fun importJson(uri: Uri) = run(R.string.backup_imported, celebrate = true) { backup.importJson(uri) }

    private fun run(success: Int, celebrate: Boolean = false, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                _messages.send(Message.Res(success))
                if (celebrate) mascot.emit(MonoMood.CELEBRATE, R.string.mascot_backup_restored)
            } catch (e: InvalidBackupException) {
                _messages.send(Message.Text(e.message ?: ""))
            } catch (e: Exception) {
                _messages.send(Message.Res(R.string.backup_error))
            }
        }
    }
}
