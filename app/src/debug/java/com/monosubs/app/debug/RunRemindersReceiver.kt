package com.monosubs.app.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.monosubs.app.work.DailyWorker

/** Dispara la revisión de avisos al instante para probarla sin esperar a la hora programada. */
class RunRemindersReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<DailyWorker>().build())
    }
}
