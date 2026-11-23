package com.monosubs.app.data

import androidx.annotation.StringRes
import com.monosubs.app.domain.MonoMood
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

data class MascotEvent(val mood: MonoMood, @StringRes val message: Int)

/** Los ViewModels avisan acá y la raíz de la app muestra al mono reaccionando, sin acoplar pantallas. */
@Singleton
class MascotEventBus @Inject constructor() {
    private val _events = MutableSharedFlow<MascotEvent>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<MascotEvent> = _events.asSharedFlow()

    fun emit(mood: MonoMood, @StringRes message: Int) {
        _events.tryEmit(MascotEvent(mood, message))
    }
}
