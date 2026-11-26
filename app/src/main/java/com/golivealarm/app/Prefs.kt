package com.golivealarm.app

import android.content.Context
import android.content.SharedPreferences
import com.golivealarm.app.logic.KickLivePlatform
import com.golivealarm.app.logic.VolumeMapper

class Prefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("golive_alarm", Context.MODE_PRIVATE)

    var alarmHour: Int
        get() = prefs.getInt(KEY_ALARM_HOUR, 7)
        set(value) = prefs.edit().putInt(KEY_ALARM_HOUR, value).apply()

    var alarmMinute: Int
        get() = prefs.getInt(KEY_ALARM_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_ALARM_MINUTE, value).apply()

    var alarmEnabled: Boolean
        get() = prefs.getBoolean(KEY_ALARM_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ALARM_ENABLED, value).apply()

    var alarmSet: Boolean
        get() = prefs.getBoolean(KEY_ALARM_SET, false)
        set(value) = prefs.edit().putBoolean(KEY_ALARM_SET, value).apply()

    /** Stable id of the live platform being watched, for example "kick". */
    var livePlatformId: String
        get() = prefs.getString(KEY_PLATFORM_ID, KickLivePlatform.id) ?: KickLivePlatform.id
        set(value) = prefs.edit().putString(KEY_PLATFORM_ID, value).apply()

    /** Channel slug on the selected platform. Falls back to the older Kick key. */
    var liveChannelSlug: String?
        get() = prefs.getString(KEY_CHANNEL_SLUG, null)
            ?: prefs.getString(KEY_KICK_SLUG, null)
        set(value) = prefs.edit().putString(KEY_CHANNEL_SLUG, value).apply()

    var liveEnabled: Boolean
        get() = prefs.getBoolean(KEY_LIVE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LIVE_ENABLED, value).apply()

    var volumePercent: Int
        get() = prefs.getInt(KEY_VOLUME, VolumeMapper.DEFAULT_PERCENT)
        set(value) = prefs.edit().putInt(KEY_VOLUME, VolumeMapper.clampPercent(value)).apply()

    var lastLiveStreamId: String?
        get() = prefs.getString(KEY_LAST_LIVE_ID, null)
        set(value) = prefs.edit().putString(KEY_LAST_LIVE_ID, value).apply()

    var lastCheckText: String?
        get() = prefs.getString(KEY_LAST_CHECK, null)
        set(value) = prefs.edit().putString(KEY_LAST_CHECK, value).apply()

    var lastLiveState: String?
        get() = prefs.getString(KEY_LAST_STATE, null)
        set(value) = prefs.edit().putString(KEY_LAST_STATE, value).apply()

    companion object {
        const val KEY_ALARM_HOUR = "alarm_hour"
        const val KEY_ALARM_MINUTE = "alarm_minute"
        const val KEY_ALARM_ENABLED = "alarm_enabled"
        const val KEY_ALARM_SET = "alarm_set"
        const val KEY_PLATFORM_ID = "live_platform_id"
        const val KEY_CHANNEL_SLUG = "live_channel_slug"
        const val KEY_KICK_SLUG = "kick_slug"
        const val KEY_LIVE_ENABLED = "live_enabled"
        const val KEY_VOLUME = "volume_percent"
        const val KEY_LAST_LIVE_ID = "last_live_id"
        const val KEY_LAST_CHECK = "last_check"
        const val KEY_LAST_STATE = "last_state"
    }
}
