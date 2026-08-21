package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_MESSAGES_ID = "privatechat_messages_channel"
        const val CHANNEL_CALLS_ID = "privatechat_calls_channel"
        private const val NOTIFICATION_ID_MESSAGE = 1001
        private const val NOTIFICATION_ID_CALL = 1002
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val msgChannel = NotificationChannel(
                CHANNEL_MESSAGES_ID,
                "Private Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for incoming private encrypted messages"
                enableVibration(true)
            }

            val callChannel = NotificationChannel(
                CHANNEL_CALLS_ID,
                "Private Calls",
                NotificationManager.IMPORTANCE_MAX
            ).apply {
                description = "Notifications for incoming encrypted voice and video calls"
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(msgChannel)
            notificationManager.createNotificationChannel(callChannel)
        }
    }

    /**
     * Shows a privacy-safe notification.
     * Complies strictly with security rules: does NOT expose plaintext message content in notification bar.
     */
    fun showPrivacySafeMessageNotification(senderUsername: String? = null) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Maryam"
        val content = if (senderUsername != null) "New message from $senderUsername" else "New message"

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID_MESSAGE, notification)
    }
}
