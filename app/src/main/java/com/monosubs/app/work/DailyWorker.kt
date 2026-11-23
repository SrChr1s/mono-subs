package com.monosubs.app.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.monosubs.app.data.repository.ChargeRepository
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.ReminderInput
import com.monosubs.app.domain.dueReminders
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Corrida diaria: registra los cobros que ocurrieron y avisa los que vienen y las pruebas por terminar. */
@HiltWorker
class DailyWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val charges: ChargeRepository,
    private val subscriptions: SubscriptionRepository,
    private val settingsRepository: SettingsRepository,
    private val taxes: TaxRepository,
    private val notifications: Notifications,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        charges.materializeAll(today)

        val settings = settingsRepository.settings.first()
        // Sin permiso o con los avisos apagados no se marca nada como enviado: si el usuario los activa
        // después, todavía le llegan los que sigan vigentes.
        if (!settings.remindersEnabled || !notifications.canPost()) return Result.success()

        val taxBp = taxes.totalBp()
        val inputs = subscriptions.observeAll().first().map {
            // El aviso muestra lo que realmente se va a cobrar: con impuestos si la suscripción los lleva.
            ReminderInput(it.id, it.name, Amount(it.taxed(taxBp, settings.mainCurrency).total, it.currency), it.billingInfo(), it.remindDaysBefore)
        }
        val due = dueReminders(inputs, today, settings.defaultRemindDaysBefore, settingsRepository.sentReminders())
        due.forEach(notifications::show)
        settingsRepository.markReminded(due.map { it.key }, today)
        return Result.success()
    }
}
