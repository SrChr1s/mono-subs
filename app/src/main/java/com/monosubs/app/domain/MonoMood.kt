package com.monosubs.app.domain

import androidx.annotation.DrawableRes
import com.monosubs.app.R

/** Poses de la mascota (una por celda del sprite sheet). */
enum class MonoMood(@DrawableRes val drawable: Int) {
    WAVE(R.drawable.mono_wave),
    CELEBRATE(R.drawable.mono_celebrate),
    THINKING(R.drawable.mono_thinking),
    CONFUSED(R.drawable.mono_confused),
    SAVING(R.drawable.mono_saving),
    ANALYZING(R.drawable.mono_analyzing),
    RICH(R.drawable.mono_rich),
    BROKE(R.drawable.mono_broke),
    SHOPPING(R.drawable.mono_shopping),
    SLEEPING(R.drawable.mono_sleeping),
    SITTING(R.drawable.mono_sitting),
    PRESENTING(R.drawable.mono_presenting),
}
