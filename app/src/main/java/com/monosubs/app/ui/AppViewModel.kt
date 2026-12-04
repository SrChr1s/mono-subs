package com.monosubs.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.MascotEventBus
import com.monosubs.app.data.repository.AppSettings
import com.monosubs.app.data.repository.ChargeRepository
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.ExchangeRateSyncer
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.domain.Rates
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    charges: ChargeRepository,
    exchangeRates: ExchangeRateRepository,
    private val rateSyncer: ExchangeRateSyncer,
    val mascotEvents: MascotEventBus,
) : ViewModel() {
    init {
        // Al abrir la app se registran los cobros que ocurrieron mientras estuvo cerrada.
        viewModelScope.launch { charges.materializeAll() }
    }

    /** Cada vez que la app vuelve a primer plano: refresca las cotizaciones si están viejas. */
    fun refreshRatesIfStale() {
        viewModelScope.launch { rateSyncer.refreshIfStale() }
    }

    /** Cotizaciones vigentes (respecto de la moneda principal) para mostrar equivalentes en toda la app. */
    val rates: StateFlow<Rates?> = combine(exchangeRates.observeMicros(), settingsRepository.settings) { micros, current ->
        Rates(current.mainCurrency, micros)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** null mientras se leen los ajustes: la splash screen se mantiene hasta que haya valor. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
