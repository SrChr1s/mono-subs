package com.monosubs.app.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.RemoveResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val DEFAULT_ICON = "category"
private const val DEFAULT_COLOR = 0xFF90A4AE

@HiltViewModel
class CategoriesViewModel @Inject constructor(private val repository: CategoryRepository) : ViewModel() {
    val categories: StateFlow<List<CategoryEntity>> =
        repository.observeActive().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Categoría en edición; `id == 0` es una nueva. null = diálogo cerrado. */
    var editing by mutableStateOf<CategoryEntity?>(null)
        private set
    var name by mutableStateOf("")
    var iconKey by mutableStateOf(DEFAULT_ICON)
    var colorArgb by mutableStateOf(DEFAULT_COLOR)
    var showErrors by mutableStateOf(false)
        private set

    /** Avisos puntuales para el snackbar (hoy: "se archivó en vez de borrarse"). */
    private val _archived = Channel<Unit>(Channel.BUFFERED)
    val archived = _archived.receiveAsFlow()

    fun openNew() {
        editing = CategoryEntity(name = "", iconKey = DEFAULT_ICON, colorArgb = DEFAULT_COLOR)
        name = ""; iconKey = DEFAULT_ICON; colorArgb = DEFAULT_COLOR; showErrors = false
    }

    fun openEdit(category: CategoryEntity) {
        editing = category
        name = category.name; iconKey = category.iconKey; colorArgb = category.colorArgb; showErrors = false
    }

    fun dismiss() { editing = null }

    val nameError get() = showErrors && name.isBlank()

    fun save() {
        val current = editing ?: return
        if (name.isBlank()) { showErrors = true; return }
        viewModelScope.launch {
            repository.save(current.copy(name = name.trim(), iconKey = iconKey, colorArgb = colorArgb))
            editing = null
        }
    }

    fun remove() {
        val current = editing ?: return
        viewModelScope.launch {
            val result = repository.remove(current.id)
            editing = null
            if (result == RemoveResult.Archived) _archived.send(Unit)
        }
    }
}
