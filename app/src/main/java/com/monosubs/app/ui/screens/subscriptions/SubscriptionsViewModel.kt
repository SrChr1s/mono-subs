package com.monosubs.app.ui.screens.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.domain.nextChargeDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class SubItem(val sub: SubscriptionEntity, val category: CategoryEntity?, val next: LocalDate?)

data class SubscriptionsUiState(val byStatus: Map<SubStatus, List<SubItem>>)

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    subscriptions: SubscriptionRepository,
    categories: CategoryRepository,
) : ViewModel() {
    /** null = todavía cargando (así no se muestra un "sin suscripciones" falso al abrir). */
    val uiState: StateFlow<SubscriptionsUiState?> = combine(subscriptions.observeAll(), categories.observeAll()) { subs, cats ->
        val today = LocalDate.now()
        val categoryById = cats.associateBy { it.id }
        val items = subs.map { SubItem(it, it.categoryId?.let(categoryById::get), nextChargeDate(it.billingInfo(), today)) }
        SubscriptionsUiState(
            SubStatus.entries.associateWith { status ->
                // Primero lo que se cobra antes; las pausadas/canceladas (sin próximo cobro) quedan por nombre.
                items.filter { it.sub.status == status }
                    .sortedWith(compareBy({ it.next?.toEpochDay() ?: Long.MAX_VALUE }, { it.sub.name.lowercase() }))
            },
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
