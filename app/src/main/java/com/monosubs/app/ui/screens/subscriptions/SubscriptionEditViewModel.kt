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
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.CycleUnit
import com.monosubs.app.domain.MonoMood
import com.monosubs.app.domain.TAXED_CURRENCY
import com.monosubs.app.domain.taxesApply
import com.monosubs.app.domain.withTaxes
import com.monosubs.app.ui.navigation.SubscriptionEdit
import com.monosubs.app.util.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private const val MAX_EVERY = 999
private const val DEFAULT_TRIAL_DAYS = 7L

@HiltViewModel
class SubscriptionEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val subscriptions: SubscriptionRepository,
    categoryRepository: CategoryRepository,
    settingsRepository: SettingsRepository,
    taxRepository: TaxRepository,
    private val mascot: MascotEventBus,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<SubscriptionEdit>()
    val editingId: Long = route.id
    val isEditing get() = editingId != 0L

    val categories: StateFlow<List<CategoryEntity>> =
        categoryRepository.observeActive().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    var name by mutableStateOf("")
    var amountText by mutableStateOf("")
    var currency by mutableStateOf("ARS")
    var cycleUnit by mutableStateOf(CycleUnit.MONTH)
    var everyText by mutableStateOf("1")
    var anchor by mutableStateOf(LocalDate.now())
    var trial by mutableStateOf(false)
    var trialEnd by mutableStateOf(LocalDate.now().plusDays(DEFAULT_TRIAL_DAYS))
    var categoryId by mutableStateOf<Long?>(null)
    /** Una suscripción nueva arranca sumando impuestos (solo tiene efecto si es en USD). */
    var includeTaxes by mutableStateOf(true)
    var note by mutableStateOf("")
    /** null = usar la anticipación general de Ajustes. */
    var remindDaysBefore by mutableStateOf<Int?>(null)

    /** El usuario ya tocó "Guardar" con datos inválidos: recién ahí se muestran los errores. */
    var showErrors by mutableStateOf(false)
        private set
    var loading by mutableStateOf(true)
        private set
    var finished by mutableStateOf(false)
        private set

    private var original: SubscriptionEntity? = null

    /** Moneda principal y suma de impuestos cargados: para saber si el interruptor aplica y mostrar el total. */
    val mainCurrency: StateFlow<String> =
        settingsRepository.settings.map { it.mainCurrency }.stateIn(viewModelScope, SharingStarted.Eagerly, "ARS")
    val taxTotalBp: StateFlow<Int> = taxRepository.observeTotalBp().stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** El interruptor de impuestos solo aparece en las suscripciones en USD (y con otra moneda principal). */
    val taxesApplicable: Boolean get() = taxesApply(currency, mainCurrency.value)

    /** Precio con impuestos para la vista previa; null si todavía no hay un monto válido. */
    val taxedPreviewCents: Long? get() = amountCents?.let { withTaxes(it, taxTotalBp.value).total }

    init {
        viewModelScope.launch {
            val existing = if (isEditing) subscriptions.getById(editingId) else null
            when {
                existing != null -> {
                    original = existing
                    name = existing.name
                    amountText = Money.toInputString(existing.amountCents)
                    currency = existing.currency
                    cycleUnit = existing.cycleUnit
                    everyText = existing.cycleEvery.toString()
                    anchor = LocalDate.ofEpochDay(existing.anchorDate)
                    existing.trialEndDate?.let { trial = true; trialEnd = LocalDate.ofEpochDay(it) }
                    categoryId = existing.categoryId
                    note = existing.note
                    includeTaxes = existing.includeTaxes
                    remindDaysBefore = existing.remindDaysBefore
                }
                isEditing -> finished = true // la suscripción ya no existe
                else -> currency = settingsRepository.settings.first().mainCurrency
            }
            loading = false
        }
    }

    val amountCents: Long? get() = Money.parseCents(amountText)?.takeIf { it > 0 }
    val every: Int? get() = everyText.toIntOrNull()?.takeIf { it in 1..MAX_EVERY }

    val nameError get() = showErrors && name.isBlank()
    val amountError get() = showErrors && amountCents == null
    val everyError get() = showErrors && every == null

    fun setPreset(unit: CycleUnit, every: Int) {
        cycleUnit = unit
        everyText = every.toString()
    }

    fun save() {
        val amount = amountCents
        val cycleEvery = every
        if (name.isBlank() || amount == null || cycleEvery == null) {
            showErrors = true
            return
        }
        viewModelScope.launch {
            // Con prueba gratis el primer cobro es el fin de la prueba, y de ahí corre el ciclo.
            val firstCharge = if (trial) trialEnd else anchor
            val base = original ?: SubscriptionEntity(name = "", amountCents = 0, currency = currency, anchorDate = 0)
            subscriptions.save(
                base.copy(
                    id = editingId,
                    name = name.trim(),
                    amountCents = amount,
                    currency = currency,
                    cycleUnit = cycleUnit,
                    cycleEvery = cycleEvery,
                    anchorDate = firstCharge.toEpochDay(),
                    categoryId = categoryId,
                    trialEndDate = if (trial) trialEnd.toEpochDay() else null,
                    note = note.trim(),
                    remindDaysBefore = remindDaysBefore,
                    includeTaxes = includeTaxes && currency == TAXED_CURRENCY,
                ),
            )
            if (!isEditing) mascot.emit(MonoMood.CELEBRATE, R.string.mascot_sub_added)
            finished = true
        }
    }
}
