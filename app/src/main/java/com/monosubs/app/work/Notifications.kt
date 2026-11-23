package com.monosubs.app.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.monosubs.app.MainActivity
import com.monosubs.app.R
import com.monosubs.app.domain.ChargeReminder
import com.monosubs.app.domain.Reminder
import com.monosubs.app.domain.TrialReminder
import com.monosubs.app.util.Money
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Esquema del deep link que abre el detalle de una suscripción desde una notificación. */
const val DEEP_LINK_BASE = "monosubs://subscription"

@Singleton
class Notifications @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = context.getString(R.string.reminder_channel_description) }
        manager.createNotificationChannel(channel)
    }

    fun canPost(): Boolean = context.canPostNotifications()

    @SuppressLint("MissingPermission") // canPost() ya lo verificó el llamador
    fun show(reminder: Reminder) {
        ensureChannel()
        val name = reminder.name
        val days = reminder.daysUntil
        val title = when (reminder) {
            is ChargeReminder -> when (days) {
                0 -> context.getString(R.string.reminder_charge_today, name)
                1 -> context.getString(R.string.reminder_charge_tomorrow, name)
                else -> context.getString(R.string.reminder_charge_days, name, days)
            }
            is TrialReminder -> when (days) {
                0 -> context.getString(R.string.reminder_trial_today, name)
                1 -> context.getString(R.string.reminder_trial_tomorrow, name)
                else -> context.getString(R.string.reminder_trial_days, name, days)
            }
        }
        val money = Money.format(reminder.amount.cents, reminder.amount.currency)
        val text = when (reminder) {
            is ChargeReminder -> context.getString(R.string.reminder_charge_amount, money)
            is TrialReminder -> context.getString(R.string.reminder_trial_amount, money)
        }
        val open = PendingIntent.getActivity(
            context,
            reminder.subId.toInt(),
            Intent(Intent.ACTION_VIEW, Uri.parse("$DEEP_LINK_BASE/${reminder.subId}"), context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mono)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        // Un id por aviso (no por suscripción): un cobro y el fin de su prueba no se pisan.
        manager.notify(reminder.key.hashCode(), notification)
    }

    private companion object {
        const val CHANNEL_ID = "charges"
    }
}

/** En Android 13+ hace falta el permiso; antes alcanza con que el usuario no las haya silenciado. */
fun Context.canPostNotifications(): Boolean {
    val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return permitted && NotificationManagerCompat.from(this).areNotificationsEnabled()
}
