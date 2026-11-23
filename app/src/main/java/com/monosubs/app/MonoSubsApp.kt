package com.monosubs.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.work.Notifications
import com.monosubs.app.work.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MonoSubsApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var notifications: Notifications

    // WorkManager se inicializa solo al usarlo, con la fábrica de Hilt (el initializer por defecto está quitado del manifest).
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        notifications.ensureChannel()
        // Al arrancar se asegura que la corrida diaria exista (o no, si los avisos están apagados).
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            val current = settings.settings.first()
            if (current.remindersEnabled) scheduler.schedule(current.reminderHour, replace = false) else scheduler.cancel()
        }
    }
}
