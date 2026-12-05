package com.pairtime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ScheduleWidget.updateAll(context)
        Toast.makeText(context, "Расписание обновлено", Toast.LENGTH_SHORT).show()
    }
}
