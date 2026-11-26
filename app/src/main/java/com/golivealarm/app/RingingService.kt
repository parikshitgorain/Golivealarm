package com.golivealarm.app

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import com.golivealarm.app.logic.RingSession
import com.golivealarm.app.logic.VolumeMapper

/**
 * Rings the alarm and keeps ringing until the user presses Stop.
 * No timer, no auto stop and no auto snooze: the sound, the vibration
 * and the wake lock are released only in stopRinging, which runs only
 * from the Stop button or from the service being destroyed after Stop.
 * It does not know or care which platform triggered it.
 */
class RingingService : Service() {

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var previousVolume: Int = -1
    private val session = RingSession()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRinging()
            return START_NOT_STICKY
        }
        val reason = intent?.getStringExtra(EXTRA_REASON) ?: REASON_TIME
        val channel = intent?.getStringExtra(EXTRA_CHANNEL)
        val platform = intent?.getStringExtra(EXTRA_PLATFORM)
        NotificationHelper.createChannel(this)
        startForeground(NOTIFICATION_ID, buildNotification(reason, channel, platform))
        startRinging(reason, channel, platform)
        return START_STICKY
    }

    private fun startRinging(reason: String, channel: String?, platform: String?) {
        if (!session.start()) return
        val prefs = Prefs(this)
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        previousVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        val target = VolumeMapper.toStreamVolume(prefs.volumePercent, max)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)

        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "LiveAlarm:ring",
        ).apply {
            acquire(10 * 60 * 1000L)
        }

        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        val pattern = longArrayOf(0, 1000, 1000)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }

        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            player = MediaPlayer().apply {
                setDataSource(this@RingingService, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            player = null
        }

        val ringIntent = Intent(this, RingingActivity::class.java).apply {
            putExtra(EXTRA_REASON, reason)
            putExtra(EXTRA_CHANNEL, channel)
            putExtra(EXTRA_PLATFORM, platform)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(ringIntent)
    }

    private fun buildNotification(reason: String, channel: String?, platform: String?): Notification {
        val text = when (reason) {
            REASON_LIVE -> (channel ?: "A channel") + " is live on " + (platform ?: "Live")
            REASON_TEST -> "Test ring"
            else -> "Your time alarm is ringing"
        }
        val ringIntent = Intent(this, RingingActivity::class.java).apply {
            putExtra(EXTRA_REASON, reason)
            putExtra(EXTRA_CHANNEL, channel)
            putExtra(EXTRA_PLATFORM, platform)
        }
        val fullScreen = PendingIntent.getActivity(
            this, 0, ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, RingingService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
            .setContentTitle("GoLive Alarm")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setFullScreenIntent(fullScreen, true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(android.R.drawable.ic_delete, "STOP", stopPending)
            .build()
    }

    private fun stopRinging() {
        val restored = session.stop(previousVolume)
        try {
            player?.stop()
        } catch (e: Exception) {
        }
        player?.release()
        player = null
        vibrator?.cancel()
        vibrator = null
        if (previousVolume >= 0) {
            try {
                val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.setStreamVolume(AudioManager.STREAM_ALARM, restored, 0)
            } catch (e: Exception) {
            }
        }
        previousVolume = -1
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (session.isRinging) {
            stopRinging()
        }
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.golivealarm.app.STOP"
        const val EXTRA_REASON = "reason"
        const val EXTRA_CHANNEL = "channel"
        const val EXTRA_PLATFORM = "platform"
        const val REASON_TIME = "time"
        const val REASON_LIVE = "live"
        const val REASON_TEST = "test"

        fun start(context: Context, reason: String, channel: String?) {
            val intent = Intent(context, RingingService::class.java).apply {
                putExtra(EXTRA_REASON, reason)
                putExtra(EXTRA_CHANNEL, channel)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun startLive(context: Context, channel: String, platformDisplayName: String) {
            val intent = Intent(context, RingingService::class.java).apply {
                putExtra(EXTRA_REASON, REASON_LIVE)
                putExtra(EXTRA_CHANNEL, channel)
                putExtra(EXTRA_PLATFORM, platformDisplayName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, RingingService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
