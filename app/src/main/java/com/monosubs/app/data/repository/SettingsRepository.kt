package com.monosubs.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.monosubs.app.domain.DEFAULT_USD_RATE_TYPE
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    /** Moneda en la que se muestran los totales; el resto se convierte con las cotizaciones de la API. */
    val mainCurrency: String = "ARS",
    val onboardingDone: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Material You (colores del fondo de pantalla). Apagado por defecto para respetar la paleta del mono. */
    val dynamicColor: Boolean = false,
    val remindersEnabled: Boolean = true,
    /** Anticipación general del aviso; cada suscripción puede pisarla. 0 = el mismo día del cobro. */
    val defaultRemindDaysBefore: Int = 1,
    /** Hora del día (0–23) a la que llega el aviso. */
    val reminderHour: Int = 9,
    /** Qué dólar usar para pasar a la moneda principal (la `casa` de DolarApi: oficial, blue, tarjeta...). */
    val usdRateType: String = DEFAULT_USD_RATE_TYPE,
    /** Cuándo se bajaron las cotizaciones por última vez (epoch ms); 0 = nunca. */
    val ratesSyncedAt: Long = 0,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private object Keys {
        val mainCurrency = stringPreferencesKey("main_currency")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val remindersEnabled = booleanPreferencesKey("reminders_enabled")
        val defaultRemindDaysBefore = intPreferencesKey("default_remind_days_before")
        val reminderHour = intPreferencesKey("reminder_hour")
        val usdRateType = stringPreferencesKey("usd_rate_type")
        val ratesSyncedAt = longPreferencesKey("rates_synced_at")
        val sentReminders = stringSetPreferencesKey("sent_reminders")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun setMainCurrency(code: String) = context.dataStore.edit { it[Keys.mainCurrency] = code }
    suspend fun setOnboardingDone(done: Boolean) = context.dataStore.edit { it[Keys.onboardingDone] = done }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.themeMode] = mode.name }
    suspend fun setDynamicColor(enabled: Boolean) = context.dataStore.edit { it[Keys.dynamicColor] = enabled }

    suspend fun setUsdRateType(type: String) = context.dataStore.edit { it[Keys.usdRateType] = type }
    suspend fun setRatesSyncedAt(millis: Long) = context.dataStore.edit { it[Keys.ratesSyncedAt] = millis }

    suspend fun setRemindersEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.remindersEnabled] = enabled }
    suspend fun setDefaultRemindDaysBefore(days: Int) = context.dataStore.edit { it[Keys.defaultRemindDaysBefore] = days.coerceIn(0, 30) }
    suspend fun setReminderHour(hour: Int) = context.dataStore.edit { it[Keys.reminderHour] = hour.coerceIn(0, 23) }

    /** Claves de los avisos ya enviados (ver `Reminder.key`), para no repetirlos entre corridas del worker. */
    suspend fun sentReminders(): Set<String> = context.dataStore.data.first()[Keys.sentReminders] ?: emptySet()

    /**
     * Registra [keys] como enviados y descarta los de fechas ya pasadas (la clave termina en el epochDay del
     * cobro o del fin de prueba), así el conjunto no crece indefinidamente.
     */
    suspend fun markReminded(keys: Collection<String>, today: LocalDate) = context.dataStore.edit { prefs ->
        val limit = today.toEpochDay()
        val kept = (prefs[Keys.sentReminders] ?: emptySet()).filter { (it.substringAfterLast(':').toLongOrNull() ?: 0) >= limit }
        prefs[Keys.sentReminders] = (kept + keys).toSet()
    }

    private fun Preferences.toSettings() = AppSettings(
        mainCurrency = this[Keys.mainCurrency] ?: "ARS",
        onboardingDone = this[Keys.onboardingDone] ?: false,
        themeMode = this[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        dynamicColor = this[Keys.dynamicColor] ?: false,
        remindersEnabled = this[Keys.remindersEnabled] ?: true,
        defaultRemindDaysBefore = this[Keys.defaultRemindDaysBefore] ?: 1,
        reminderHour = this[Keys.reminderHour] ?: 9,
        usdRateType = this[Keys.usdRateType] ?: DEFAULT_USD_RATE_TYPE,
        ratesSyncedAt = this[Keys.ratesSyncedAt] ?: 0,
    )
}
