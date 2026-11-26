package com.golivealarm.app

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.golivealarm.app.logic.LivePlatformRegistry
import kotlin.concurrent.thread

/**
 * Foreground service that checks the selected live platform every 2 minutes
 * while live alerts are on. It rings once per new live stream and never on
 * a network error or a bad channel name. An unknown platform stops the
 * service instead of ringing.
 */
class LivePollService : Service() {

    @Volatile
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.createChannel(this)
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!running) {
            running = true
            thread(name = "live-poll", isDaemon = true) { pollLoop() }
        }
        return START_STICKY
    }

    private fun pollLoop() {
        while (running) {
            val prefs = Prefs(this)
            val platform = LivePlatformRegistry.get(prefs.livePlatformId)
            val slug = prefs.liveChannelSlug
            if (!prefs.liveEnabled || platform == null || slug.isNullOrBlank()) {
                stopSelf()
                return
            }
            val result = LiveApi.check(platform, slug)
            LiveCheckWorker.recordCheck(prefs, result)
            val (shouldRing, newLastId) = platform.shouldRing(result, prefs.lastLiveStreamId)
            prefs.lastLiveStreamId = newLastId
            if (shouldRing) {
                RingingService.startLive(this, slug, platform.displayName)
            }
            try {
                Thread.sleep(LiveApi.POLL_INTERVAL_MILLIS)
            } catch (e: InterruptedException) {
                return
            }
        }
    }

    private fun buildNotification(): Notification {
        val prefs = Prefs(this)
        val platform = LivePlatformRegistry.get(prefs.livePlatformId)
        val text = "Watching " + (prefs.liveChannelSlug ?: (platform?.displayName ?: "Live"))
        val openIntent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
            .setContentTitle("GoLive Alarm")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 2001

        fun start(context: Context) {
            val intent = Intent(context, LivePollService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LivePollService::class.java))
        }
    }
}
