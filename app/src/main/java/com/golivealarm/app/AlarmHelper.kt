package com.golivealarm.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.golivealarm.app.logic.AlarmTime

object AlarmHelper {

    const val ACTION_TIME_ALARM = "com.golivealarm.app.TIME_ALARM"

    fun schedule(context: Context) {
        val prefs = Prefs(context)
        if (!prefs.alarmEnabled || !prefs.alarmSet) return
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            return
        }
        val trigger = AlarmTime.nextTriggerMillis(prefs.alarmHour, prefs.alarmMinute, System.currentTimeMillis())
        val intent = Intent(context, AlarmReceiver::class.java).setAction(ACTION_TIME_ALARM)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).setAction(ACTION_TIME_ALARM)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.cancel(pending)
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return manager.canScheduleExactAlarms()
    }
}
