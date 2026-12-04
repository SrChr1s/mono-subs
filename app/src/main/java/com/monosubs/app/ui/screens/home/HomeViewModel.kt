package com.monosubs.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.repository.ChargeRepository
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.Rates
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.domain.SummaryItem
import com.monosubs.app.domain.MonthProgress
import com.monosubs.app.domain.billingAnchor
import com.monosubs.app.domain.chargesBetween
import com.monosubs.app.domain.monthProgress
import com.monosubs.app.domain.percentages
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
import javax.inject.Inject

private const val UPCOMING_DAYS = 30L
private const val TRIAL_WARNING_DAYS = 7L

data class CategoryRow(val category: CategoryEntity?, val monthlyCents: Long, val percent: Int)
/** [amountCents] es lo que realmente se cobra: el precio más los impuestos si corresponde. */
data class UpcomingCharge(val sub: SubscriptionEntity, val category: CategoryEntity?, val amountCents: Long)
data class UpcomingGroup(val date: LocalDate, val charges: List<UpcomingCharge>)
data class TrialEnding(val sub: SubscriptionEntity, val endsOn: LocalDate)

data class HomeUiState(
    val mainCurrency: String,
    val activeCount: Int,
    val monthlyCents: Long,
    val yearlyCents: Long,
    val missingCurrencies: List<String>,
    val categories: List<CategoryRow>,
    val upcoming: List<UpcomingGroup>,
    val trials: List<TrialEnding>,
    /** Lo que ya se pagó y lo que falta pagar del mes en curso. */
    val month: MonthProgress,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    subscriptions: SubscriptionRepository,
    categories: CategoryRepository,
    charges: ChargeRepository,
    exchangeRates: ExchangeRateRepository,
    settings: SettingsRepository,
    taxes: TaxRepository,
) : ViewModel() {
    /** null = todavía cargando (así no se muestra un "$ 0" falso al abrir). */
    /** Cotizaciones y porcentaje de impuestos: lo que hace falta para pasar un precio a lo que realmente se paga. */
    private val money = combine(
        exchangeRates.observeMicros(),
        settings.settings.map { it.mainCurrency }.distinctUntilChanged(),
        taxes.observeTotalBp(),
    ) { micros, main, taxBp -> Rates(main, micros) to taxBp }

    val uiState: StateFlow<HomeUiState?> = combine(
        subscriptions.observeAll(),
        categories.observeAll(),
        charges.observeAll(),
        money,
    ) { subs, cats, history, (rates, taxBp) ->
        build(subs.filter { it.status == SubStatus.ACTIVE }, cats, history, rates, taxBp, LocalDate.now())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun build(
        active: List<SubscriptionEntity>,
        cats: List<CategoryEntity>,
        history: List<ChargeEntity>,
        rates: Rates,
        taxBp: Int,
        today: LocalDate,
    ): HomeUiState {
        val categoryById = cats.associateBy { it.id }
        val summary = summarize(active.map { SummaryItem(Amount(it.taxed(taxBp, rates.main).total, it.currency), it.cycle, it.categoryId) }, rates)
        val percents = percentages(summary.byCategory.map { it.monthlyCents })

        val upcoming = active
            .flatMap { sub ->
                val info = sub.billingInfo()
                chargesBetween(info.billingAnchor(), info.cycle, today, today.plusDays(UPCOMING_DAYS))
                    .map { it to UpcomingCharge(sub, sub.categoryId?.let(categoryById::get), sub.taxed(taxBp, rates.main).total) }
            }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (date, charges) -> UpcomingGroup(date, charges.sortedBy { it.sub.name.lowercase() }) }

        val trials = active
            .mapNotNull { sub -> sub.trialEndDate?.let(LocalDate::ofEpochDay)?.takeIf { it in today..today.plusDays(TRIAL_WARNING_DAYS) }?.let { TrialEnding(sub, it) } }
            .sortedBy { it.endsOn }

        // Lo pagado: cobros registrados de los días ya pasados del mes. Lo que falta: de hoy (inclusive,
        // todavía no se dio por pagado) al último día del mes, proyectado con las suscripciones activas.
        val monthStart = today.withDayOfMonth(1)
        val monthEnd = today.withDayOfMonth(today.lengthOfMonth())
        val paid = history
            .filter { it.date >= monthStart.toEpochDay() && it.date < today.toEpochDay() }
            .map { Amount(it.amountCents, it.currency) }
        val remaining = active.flatMap { sub ->
            val info = sub.billingInfo()
            val total = Amount(sub.taxed(taxBp, rates.main).total, sub.currency)
            chargesBetween(info.billingAnchor(), info.cycle, today, monthEnd).map { total }
        }

        return HomeUiState(
            mainCurrency = rates.main,
            activeCount = active.size,
            monthlyCents = summary.monthlyCents,
            yearlyCents = summary.yearlyCents,
            missingCurrencies = summary.missingCurrencies.toList(),
            categories = summary.byCategory.mapIndexed { i, t -> CategoryRow(t.categoryId?.let(categoryById::get), t.monthlyCents, percents[i]) },
            upcoming = upcoming,
            trials = trials,
            month = monthProgress(paid, remaining, rates),
        )
    }
}
