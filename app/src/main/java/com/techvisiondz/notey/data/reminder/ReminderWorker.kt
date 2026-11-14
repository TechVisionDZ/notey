package com.techvisiondz.notey.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.techvisiondz.notey.MainActivity
import com.techvisiondz.notey.R
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.domain.richtext.RichText
import com.techvisiondz.notey.settings.UserPreferences
import com.techvisiondz.notey.settings.withAppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val noteId = inputData.getString(KEY_NOTE_ID) ?: return@withContext Result.failure()
        // Workers run on the application context, which does not carry the
        // activity-level language override, so apply the stored language here.
        val localizedContext = applicationContext.withAppLanguage(
            UserPreferences(applicationContext).language.value
        )
        val titleInput = inputData.getString(KEY_TITLE)
            ?: localizedContext.getString(R.string.notifications_fallback_title)
        val contentInput = inputData.getString(KEY_CONTENT) ?: ""

        val database = NoteyDatabase.getInstance(applicationContext)
        val noteEntity = database.noteDao().getNoteById(noteId)

        if (noteEntity == null || noteEntity.isDeleted || noteEntity.isArchived || noteEntity.reminderTimestamp == null) {
            return@withContext Result.success()
        }

        val title = noteEntity.title.ifBlank {
            titleInput.ifBlank { localizedContext.getString(R.string.common_untitled_note) }
        }
        val plainContent = RichText.toPlainText(noteEntity.content.ifBlank { contentInput })
        val textPreview = if (plainContent.isNotBlank()) {
            plainContent
        } else {
            localizedContext.getString(R.string.notifications_fallback_body)
        }

        showNotification(noteId, title, textPreview, localizedContext)
        Result.success()
    }

    private fun showNotification(
        noteId: String,
        title: String,
        text: String,
        localizedContext: Context
    ) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelId = "reminders_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                localizedContext.getString(R.string.notifications_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = localizedContext.getString(R.string.notifications_channel_description)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra("note_id", noteId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notificationManager.notify(noteId.hashCode(), notification)
    }

    companion object {
        const val KEY_NOTE_ID = "note_id"
        const val KEY_TITLE = "note_title"
        const val KEY_CONTENT = "note_content"
    }
}
