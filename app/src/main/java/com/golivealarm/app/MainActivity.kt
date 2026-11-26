package com.golivealarm.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.golivealarm.app.logic.AlarmTime
import com.golivealarm.app.logic.LivePlatformRegistry

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    /** Platforms shown in the selector. Only Kick works today. */
    private val platformChoices = listOf("Kick", "Twitch (coming soon)", "YouTube (coming soon)")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)
        NotificationHelper.createChannel(this)

        val timePicker = findViewById<TimePicker>(R.id.timePicker)
        timePicker.setIs24HourView(false)
        timePicker.hour = prefs.alarmHour
        timePicker.minute = prefs.alarmMinute

        val alarmState = findViewById<TextView>(R.id.alarmStateText)
        val alarmSwitch = findViewById<Switch>(R.id.alarmSwitch)
        val platformSpinner = findViewById<Spinner>(R.id.platformSpinner)
        val channelInput = findViewById<EditText>(R.id.channelInput)
        val liveState = findViewById<TextView>(R.id.liveStateText)
        val liveSwitch = findViewById<Switch>(R.id.liveSwitch)
        val liveStatus = findViewById<TextView>(R.id.liveStatusText)
        val volumeText = findViewById<TextView>(R.id.volumeText)
        val volumeSeek = findViewById<SeekBar>(R.id.volumeSeek)
        val statusText = findViewById<TextView>(R.id.statusText)
        val permButton = findViewById<Button>(R.id.permButton)
        val batteryButton = findViewById<Button>(R.id.batteryButton)

        // Platform selector: Kick is selectable, the rest are shown but
        // disabled, so the structure is visible and a new platform only
        // needs one new class plus one entry here.
        val platformAdapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            platformChoices,
        ) {
            override fun isEnabled(position: Int): Boolean {
                return position == 0
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getDropDownView(position, convertView, parent) as TextView
                view.isEnabled = isEnabled(position)
                return view
            }
        }.apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        platformSpinner.adapter = platformAdapter
        platformSpinner.setSelection(0, false)
        platformSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (position != 0) {
                    val name = platformChoices[position].substringBefore(" (")
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.platform_coming_soon, name),
                        Toast.LENGTH_LONG,
                    ).show()
                    platformSpinner.setSelection(0)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        fun refreshAlarmText() {
            alarmSwitch.isChecked = prefs.alarmEnabled
            alarmState.text = if (prefs.alarmEnabled && prefs.alarmSet) {
                getString(R.string.alarm_set_to, AlarmTime.describe(prefs.alarmHour, prefs.alarmMinute))
            } else {
                getString(R.string.alarm_not_set)
            }
        }

        fun refreshLiveText() {
            liveSwitch.isChecked = prefs.liveEnabled
            val slug = prefs.liveChannelSlug
            liveState.text = if (slug != null) {
                getString(R.string.live_saved, slug)
            } else {
                getString(R.string.live_none)
            }
            val state = prefs.lastLiveState
            val checked = prefs.lastCheckText
            liveStatus.text = when {
                state == "live" -> getString(R.string.live_now)
                state == "offline" -> getString(R.string.offline_now)
                state == "not_found" -> getString(R.string.channel_not_found)
                state == "error" -> getString(R.string.check_error)
                checked != null -> getString(R.string.last_checked, checked)
                else -> ""
            }
        }

        fun refreshVolume() {
            volumeSeek.progress = prefs.volumePercent
            volumeText.text = getString(R.string.volume_value, prefs.volumePercent)
        }

        fun refreshPermissions() {
            val needsExact = !AlarmHelper.canScheduleExact(this)
            val needsNotify = Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            permButton.text = when {
                needsExact -> getString(R.string.perm_exact)
                needsNotify -> getString(R.string.perm_notify)
                else -> getString(R.string.status_ok)
            }
            permButton.setOnClickListener {
                if (needsExact) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } else if (needsNotify) {
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        1001,
                    )
                }
            }
            val power = getSystemService(POWER_SERVICE) as PowerManager
            batteryButton.visibility = if (power.isIgnoringBatteryOptimizations(packageName)) {
                View.GONE
            } else {
                View.VISIBLE
            }
            statusText.text = getString(R.string.status_ok)
        }

        refreshAlarmText()
        refreshLiveText()
        refreshVolume()
        refreshPermissions()

        findViewById<Button>(R.id.saveAlarmButton).setOnClickListener {
            prefs.alarmHour = timePicker.hour
            prefs.alarmMinute = timePicker.minute
            prefs.alarmSet = true
            prefs.alarmEnabled = true
            AlarmHelper.schedule(this)
            refreshAlarmText()
            Toast.makeText(
                this,
                getString(R.string.alarm_set_to, AlarmTime.describe(prefs.alarmHour, prefs.alarmMinute)),
                Toast.LENGTH_SHORT,
            ).show()
        }

        alarmSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.alarmEnabled = checked
            if (checked) AlarmHelper.schedule(this) else AlarmHelper.cancel(this)
            refreshAlarmText()
        }

        findViewById<Button>(R.id.saveChannelButton).setOnClickListener {
            val platform = LivePlatformRegistry.get(prefs.livePlatformId)
                ?: LivePlatformRegistry.available.first()
            val slug = platform.parseChannel(channelInput.text.toString())
            if (slug == null) {
                Toast.makeText(this, R.string.live_bad_name, Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            prefs.livePlatformId = platform.id
            prefs.liveChannelSlug = slug
            prefs.lastLiveStreamId = null
            prefs.liveEnabled = true
            LivePollService.start(this)
            LiveCheckWorker.enqueue(this)
            refreshLiveText()
            Toast.makeText(this, R.string.live_saved_ok, Toast.LENGTH_SHORT).show()
        }

        liveSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.liveEnabled = checked
            if (checked && prefs.liveChannelSlug != null) {
                LivePollService.start(this)
                LiveCheckWorker.enqueue(this)
            } else {
                LivePollService.stop(this)
                LiveCheckWorker.cancel(this)
            }
            refreshLiveText()
        }

        volumeSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seek: SeekBar?, value: Int, fromUser: Boolean) {
                if (fromUser) {
                    prefs.volumePercent = value
                    refreshVolume()
                }
            }

            override fun onStartTrackingTouch(seek: SeekBar?) {}
            override fun onStopTrackingTouch(seek: SeekBar?) {}
        })

        findViewById<Button>(R.id.fullVolumeButton).setOnClickListener {
            prefs.volumePercent = 100
            refreshVolume()
        }

        findViewById<Button>(R.id.testRingButton).setOnClickListener {
            RingingService.start(this, RingingService.REASON_TEST, null)
        }

        batteryButton.setOnClickListener {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            try {
                startActivity(intent)
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh live status text when returning to the app.
        val liveStatus = findViewById<TextView>(R.id.liveStatusText)
        val state = prefs.lastLiveState
        liveStatus.text = when {
            state == "live" -> getString(R.string.live_now)
            state == "offline" -> getString(R.string.offline_now)
            state == "not_found" -> getString(R.string.channel_not_found)
            state == "error" -> getString(R.string.check_error)
            else -> ""
        }
    }
}
