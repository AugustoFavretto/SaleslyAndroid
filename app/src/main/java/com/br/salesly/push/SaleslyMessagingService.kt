package com.br.salesly.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.br.salesly.MainActivity
import com.br.salesly.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.UUID

/** Receives the FID after FCM registration and whenever Firebase changes it. */
class SaleslyMessagingService : FirebaseMessagingService() {
    override fun onRegistered(installationId: String) {
        PushInstallation.update(this, installationId)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val display = message.notification ?: return
        val notificationId = message.messageId ?: UUID.randomUUID().toString()
        val overdue = OverdueTaskPayload.taskId(message.data) != null
        val channel = if (overdue) "task_overdue" else "salesly_notifications"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(
                channel, if (overdue) "Tarefas em atraso" else "Notificações do Salesly",
                NotificationManager.IMPORTANCE_DEFAULT
            ))
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            action = "com.br.salesly.PUSH_TAP.$notificationId"
            putExtra("saleslyPushTap", true)
            PushDestination.keys.forEach { key ->
                message.data[key]?.let { putExtra(key, it) }
            }
        }
        val tap = PendingIntent.getActivity(this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(display.title)
            .setContentText(display.body)
            .setAutoCancel(true)
            .setContentIntent(tap)
            .build()
        runCatching { NotificationManagerCompat.from(this).notify(notificationId, 0, notification) }
    }
}
