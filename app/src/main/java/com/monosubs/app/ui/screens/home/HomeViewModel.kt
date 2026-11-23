package com.monosubs.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.Rates
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.domain.SummaryItem
import com.monosubs.app.domain.billingAnchor
import com.monosubs.app.domain.chargesBetween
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
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    subscriptions: SubscriptionRepository,
    categories: CategoryRepository,
    exchangeRates: ExchangeRateRepository,
    settings: SettingsRepository,
    taxes: TaxRepository,
) : ViewModel() {
    /** null = todavía cargando (así no se muestra un "$ 0" falso al abrir). */
    val uiState: StateFlow<HomeUiState?> = combine(
        subscriptions.observeAll(),
        categories.observeAll(),
        exchangeRates.observeMicros(),
        settings.settings.map { it.mainCurrency }.distinctUntilChanged(),
        taxes.observeTotalBp(),
    ) { subs, cats, micros, main, taxBp ->
        build(subs.filter { it.status == SubStatus.ACTIVE }, cats, Rates(main, micros), taxBp, LocalDate.now())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun build(active: List<SubscriptionEntity>, cats: List<CategoryEntity>, rates: Rates, taxBp: Int, today: LocalDate): HomeUiState {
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

        return HomeUiState(
            mainCurrency = rates.main,
            activeCount = active.size,
            monthlyCents = summary.monthlyCents,
            yearlyCents = summary.yearlyCents,
            missingCurrencies = summary.missingCurrencies.toList(),
            categories = summary.byCategory.mapIndexed { i, t -> CategoryRow(t.categoryId?.let(categoryById::get), t.monthlyCents, percents[i]) },
            upcoming = upcoming,
            trials = trials,
        )
    }
}
