package com.techvisiondz.notey.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {
    fun scheduleReminder(noteId: String, title: String, content: String, triggerAtMillis: Long) {
        val delay = triggerAtMillis - System.currentTimeMillis()
        if (delay <= 0) return

        val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_NOTE_ID to noteId,
                    ReminderWorker.KEY_TITLE to title,
                    ReminderWorker.KEY_CONTENT to content
                )
            )
            .build()

        runCatching {
            WorkManager.getInstance(context)
                .enqueueUniqueWork("reminder_$noteId", ExistingWorkPolicy.REPLACE, workRequest)
        }
    }

    fun cancelReminder(noteId: String) {
        runCatching {
            WorkManager.getInstance(context)
                .cancelUniqueWork("reminder_$noteId")
        }
    }
}
