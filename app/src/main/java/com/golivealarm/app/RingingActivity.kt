package com.golivealarm.app

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class RingingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
        )
        setContentView(R.layout.activity_ringing)
        val reason = intent.getStringExtra(RingingService.EXTRA_REASON) ?: RingingService.REASON_TIME
        val channel = intent.getStringExtra(RingingService.EXTRA_CHANNEL)
        val platform = intent.getStringExtra(RingingService.EXTRA_PLATFORM)
        val reasonText = findViewById<TextView>(R.id.ringReasonText)
        reasonText.text = when (reason) {
            RingingService.REASON_LIVE -> getString(
                R.string.ringing_live,
                channel ?: "A channel",
                platform ?: "Live",
            )
            RingingService.REASON_TEST -> getString(R.string.ringing_test)
            else -> getString(R.string.ringing_time)
        }
        findViewById<Button>(R.id.stopButton).setOnClickListener {
            RingingService.stop(this)
            finish()
        }
    }
}
