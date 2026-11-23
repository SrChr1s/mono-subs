package com.monosubs.app.ui.screens.subscriptions

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.monosubs.app.R
import com.monosubs.app.data.MascotEventBus
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.ChargeRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.domain.TaxedAmount
import com.monosubs.app.domain.monthlyEquivalent
import com.monosubs.app.domain.nextChargeDate
import com.monosubs.app.domain.upcomingCharges
import com.monosubs.app.ui.navigation.SubscriptionDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private const val UPCOMING_COUNT = 3

data class SubscriptionDetailUi(
    val sub: SubscriptionEntity,
    val category: CategoryEntity?,
    val charges: List<ChargeEntity>,
    val next: LocalDate?,
    val upcoming: List<LocalDate>,
    /** Total pagado, uno por moneda en que se cobró (si cambió de moneda, no se mezclan sin cotización). */
    val paid: List<Amount>,
    val monthly: Amount,
    /** Precio por ciclo y los impuestos que se le suman (0 si no lleva). */
    val taxed: TaxedAmount,
)

@HiltViewModel
class SubscriptionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val subscriptions: SubscriptionRepository,
    categories: CategoryRepository,
    charges: ChargeRepository,
    settings: SettingsRepository,
    taxes: TaxRepository,
    private val mascot: MascotEventBus,
) : ViewModel() {
    val id: Long = savedStateHandle.toRoute<SubscriptionDetail>().id

    /** La suscripción se borró (o nunca existió): la pantalla se cierra. */
    var finished by mutableStateOf(false)
        private set

    val ui: StateFlow<SubscriptionDetailUi?> = combine(
        subscriptions.observeById(id).onEach { if (it == null) finished = true },
        categories.observeAll(),
        charges.observeBySubscription(id),
        settings.settings.map { it.mainCurrency }.distinctUntilChanged(),
        taxes.observeTotalBp(),
    ) { sub, cats, history, main, taxBp ->
        if (sub == null) return@combine null
        val today = LocalDate.now()
        val info = sub.billingInfo()
        val taxed = sub.taxed(taxBp, main)
        SubscriptionDetailUi(
            sub = sub,
            category = sub.categoryId?.let { cid -> cats.firstOrNull { it.id == cid } },
            charges = history,
            next = nextChargeDate(info, today),
            upcoming = upcomingCharges(info, today, UPCOMING_COUNT),
            paid = history.groupBy { it.currency }.map { (currency, list) -> Amount(list.sumOf { it.amountCents }, currency) },
            monthly = Amount(monthlyEquivalent(taxed.total, sub.cycle), sub.currency),
            taxed = taxed,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pause() {
        viewModelScope.launch {
            subscriptions.pause(id)
            mascot.emit(MonoMood.SLEEPING, R.string.mascot_sub_paused)
        }
    }

    fun cancel() {
        viewModelScope.launch {
            subscriptions.cancel(id)
            mascot.emit(MonoMood.SAVING, R.string.mascot_sub_cancelled)
        }
    }

    /** Sirve para reanudar una pausada y para reactivar una cancelada. */
    fun resume(nextCharge: LocalDate) {
        viewModelScope.launch {
            subscriptions.resume(id, nextCharge)
            mascot.emit(MonoMood.WAVE, R.string.mascot_sub_resumed)
        }
    }

    fun delete() {
        viewModelScope.launch { subscriptions.delete(id) }
    }
}
