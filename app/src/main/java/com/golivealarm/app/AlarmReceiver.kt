package com.golivealarm.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = Prefs(context)
        if (!prefs.alarmEnabled) return
        // Daily repeat: schedule tomorrow before ringing today.
        AlarmHelper.schedule(context)
        RingingService.start(context, RingingService.REASON_TIME, null)
    }
}
