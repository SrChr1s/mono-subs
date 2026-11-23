package com.monosubs.app.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.ChargeRepository
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.DatedAmount
import com.monosubs.app.domain.Rates
import com.monosubs.app.domain.StatsSummary
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.domain.SummaryItem
import com.monosubs.app.domain.billingAnchor
import com.monosubs.app.domain.chargesBetween
import com.monosubs.app.domain.computeStats
import com.monosubs.app.domain.summarize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

const val PAST_MONTHS = 9
const val FUTURE_MONTHS = 2

/** Lo que se ahorra por las suscripciones dadas de baja, en la moneda principal. */
data class Savings(val count: Int, val monthlyCents: Long, val yearlyCents: Long)

data class StatsUiState(
    val mainCurrency: String,
    val stats: StatsSummary,
    val categories: Map<Long, CategoryEntity>,
    val savings: Savings?,
    /** Hay algo para mostrar (cobros registrados o proyectados). */
    val hasData: Boolean,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    subscriptions: SubscriptionRepository,
    categories: CategoryRepository,
    charges: ChargeRepository,
    exchangeRates: ExchangeRateRepository,
    settings: SettingsRepository,
    taxes: TaxRepository,
) : ViewModel() {
    /** null = todavía cargando. */
    /** Cotizaciones y porcentaje de impuestos: lo que hace falta para pasar un precio a lo que realmente se paga. */
    private val money = combine(
        exchangeRates.observeMicros(),
        settings.settings.map { it.mainCurrency }.distinctUntilChanged(),
        taxes.observeTotalBp(),
    ) { micros, main, taxBp -> Rates(main, micros) to taxBp }

    val uiState: StateFlow<StatsUiState?> = combine(
        subscriptions.observeAll(),
        categories.observeAll(),
        charges.observeAll(),
        money,
    ) { subs, cats, history, (rates, taxBp) ->
        build(subs, cats, history, rates, taxBp, LocalDate.now())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun build(
        subs: List<SubscriptionEntity>,
        cats: List<CategoryEntity>,
        history: List<ChargeEntity>,
        rates: Rates,
        taxBp: Int,
        today: LocalDate,
    ): StatsUiState {
        val categoryOfSub = subs.associate { it.id to it.categoryId }
        val paid = history.map { DatedAmount(LocalDate.ofEpochDay(it.date), Amount(it.amountCents, it.currency), categoryOfSub[it.subscriptionId]) }

        // Cobros futuros de las activas: desde mañana (los de hoy hacia atrás ya están en el historial).
        val endOfProjection = YearMonth.from(today).plusMonths(FUTURE_MONTHS.toLong()).atEndOfMonth()
        val projected = subs.filter { it.status == SubStatus.ACTIVE }.flatMap { sub ->
            val info = sub.billingInfo()
            chargesBetween(info.billingAnchor(), info.cycle, today.plusDays(1), endOfProjection)
                .map { DatedAmount(it, Amount(sub.taxed(taxBp, rates.main).total, sub.currency), sub.categoryId) }
        }

        val cancelled = subs.filter { it.status == SubStatus.CANCELLED }
        val saved = summarize(cancelled.map { SummaryItem(Amount(it.taxed(taxBp, rates.main).total, it.currency), it.cycle, it.categoryId) }, rates)

        return StatsUiState(
            mainCurrency = rates.main,
            stats = computeStats(paid, projected, rates, today, PAST_MONTHS, FUTURE_MONTHS),
            categories = cats.associateBy { it.id },
            savings = if (cancelled.isEmpty()) null else Savings(cancelled.size, saved.monthlyCents, saved.yearlyCents),
            hasData = paid.isNotEmpty() || projected.isNotEmpty(),
        )
    }
}
