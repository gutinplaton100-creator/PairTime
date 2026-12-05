package com.pairtime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmPlanner.plan(context)
        RefreshScheduler.ensure(context)
        ScheduleWidget.updateAll(context)
    }
}
