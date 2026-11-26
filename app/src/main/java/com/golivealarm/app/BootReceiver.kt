package com.golivealarm.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = Prefs(context)
        if (prefs.alarmEnabled) {
            AlarmHelper.schedule(context)
        }
        if (prefs.liveEnabled && prefs.liveChannelSlug != null) {
            LivePollService.start(context)
            LiveCheckWorker.enqueue(context)
        }
    }
}
