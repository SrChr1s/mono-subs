package com.monosubs.app.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.ExchangeRateSyncer
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [micros] es null mientras no haya cotización de [currency]. */
data class RateRow(val currency: String, val micros: Long?)

data class RatesUiState(
    val main: String,
    val usdType: String,
    /** El tipo de dólar solo importa si alguna suscripción está en USD. */
    val showUsdType: Boolean,
    val rows: List<RateRow>,
    /** epoch ms de la última actualización; 0 = nunca. */
    val syncedAt: Long,
)

@HiltViewModel
class ExchangeRatesViewModel @Inject constructor(
    rates: ExchangeRateRepository,
    subscriptions: SubscriptionRepository,
    private val settings: SettingsRepository,
    private val syncer: ExchangeRateSyncer,
) : ViewModel() {
    /** null = todavía cargando. */
    val ui: StateFlow<RatesUiState?> = combine(rates.observeMicros(), settings.settings, subscriptions.observeAll()) { micros, current, subs ->
        // Se listan las monedas que usa alguna suscripción: son las que hace falta convertir.
        val currencies = subs.map { it.currency }.filter { it != current.mainCurrency }.distinct().sorted()
        RatesUiState(
            main = current.mainCurrency,
            usdType = current.usdRateType,
            showUsdType = "USD" in currencies,
            rows = currencies.map { RateRow(it, micros[it]) },
            syncedAt = current.ratesSyncedAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var refreshing by mutableStateOf(false)
        private set
    /** La última actualización manual no se pudo hacer (sin conexión o la API no respondió). */
    var failed by mutableStateOf(false)
        private set

    fun refresh() {
        if (refreshing) return
        viewModelScope.launch {
            refreshing = true
            failed = !syncer.refresh()
            refreshing = false
        }
    }

    fun selectUsdType(type: String) {
        viewModelScope.launch {
            settings.setUsdRateType(type)
            refresh()
        }
    }
}
