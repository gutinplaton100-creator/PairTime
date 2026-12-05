package com.pairtime

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ScheduleWidget.updateAll(context)
        AlarmPlanner.plan(context)
        if (!intent.getBooleanExtra("reminder", false)) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel("lessons", "Напоминания о занятиях", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(context, "lessons")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Через 10 минут занятие")
            .setContentText("${intent.getStringExtra("subject")} • ${intent.getStringExtra("start")} • каб. ${intent.getStringExtra("room")}")
            .setContentIntent(open).setAutoCancel(true).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
