package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_LABEL)
            ?.takeIf { it.isNotBlank() } ?: "Dalga"
        val id = intent.getIntExtra(NotificationHelper.EXTRA_REMINDER_ID, 1001)
        NotificationHelper.showNotification(
            context = context,
            channelId = NotificationHelper.CHANNEL_REMINDERS,
            notificationId = 2000 + id,
            title = "Dalga • $label",
            body = "Müzik molası zamanı! Listeni açıp dinlemeye başla."
        )
    }
}
