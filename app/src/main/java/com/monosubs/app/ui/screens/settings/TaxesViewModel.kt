package com.monosubs.app.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.entity.TaxEntity
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.MAX_TAX_BP
import com.monosubs.app.util.Percent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaxesViewModel @Inject constructor(private val repository: TaxRepository) : ViewModel() {
    /** null = todavía cargando (así no se muestra un "no hay impuestos" falso al abrir). */
    val taxes: StateFlow<List<TaxEntity>?> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val totalBp: StateFlow<Int> =
        repository.observeTotalBp().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Impuesto en edición; `id == 0` es uno nuevo. null = diálogo cerrado. */
    var editing by mutableStateOf<TaxEntity?>(null)
        private set
    var name by mutableStateOf("")
    var percentText by mutableStateOf("")
    var showErrors by mutableStateOf(false)
        private set

    fun openNew() {
        editing = TaxEntity(name = "", basisPoints = 0)
        name = ""; percentText = ""; showErrors = false
    }

    fun openEdit(tax: TaxEntity) {
        editing = tax
        name = tax.name; percentText = Percent.toInput(tax.basisPoints); showErrors = false
    }

    fun dismiss() { editing = null }

    private val percentBp: Int? get() = Percent.parseBp(percentText)?.takeIf { it in 1..MAX_TAX_BP }

    val nameError get() = showErrors && name.isBlank()
    val percentError get() = showErrors && percentBp == null

    fun save() {
        val current = editing ?: return
        val bp = percentBp
        if (name.isBlank() || bp == null) { showErrors = true; return }
        viewModelScope.launch {
            repository.save(current.copy(name = name.trim(), basisPoints = bp))
            editing = null
        }
    }

    fun remove() {
        val current = editing ?: return
        viewModelScope.launch { repository.remove(current.id); editing = null }
    }
}
