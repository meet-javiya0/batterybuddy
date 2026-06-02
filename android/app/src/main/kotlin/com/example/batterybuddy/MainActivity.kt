package com.example.batterybuddy

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val CHANNEL = "com.batterybuddy/battery_info"
    private val SOUND_CHANNEL = "com.batterybuddy/alert_sound"
    private val FOREGROUND_CHANNEL = "com.batterybuddy/foreground_svc"

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
    }

    private var mediaPlayer: MediaPlayer? = null

    // Pending permission request result callback
    private var pendingPermissionResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        // ── Battery info channel (existing) ───────────────────────────────
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "getBatteryDetails" -> {
                    try {
                        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
                            applicationContext.registerReceiver(null, filter)
                        }

                        val temperature = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
                        val voltage = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
                        val healthInt = batteryStatus?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

                        val health = when (healthInt) {
                            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
                            else -> "Unknown"
                        }

                        val batteryManager = getSystemService(BATTERY_SERVICE) as BatteryManager
                        val currentNow = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                        val currentMa = Math.abs(currentNow) / 1000

                        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            batteryManager.getIntProperty(5)
                        } else {
                            -1
                        }

                        result.success(mapOf(
                            "temperatureTenths" to temperature,
                            "voltageMv" to voltage,
                            "health" to health,
                            "currentMa" to currentMa,
                            "cycleCount" to cycleCount
                        ))
                    } catch (e: Exception) {
                        result.error("BATTERY_ERROR", e.message, null)
                    }
                }
                "getAndroidSdkVersion" -> {
                    result.success(Build.VERSION.SDK_INT)
                }
                else -> result.notImplemented()
            }
        }

        // ── Alert sound channel (existing) ─────────────────────────────────
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, SOUND_CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "playAlarm" -> {
                    try {
                        stopAlarm()
                        var alarmUri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        if (alarmUri == null) {
                            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        }

                        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)

                        mediaPlayer = MediaPlayer().apply {
                            setDataSource(applicationContext, alarmUri!!)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_ALARM)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                        .build()
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                setAudioStreamType(AudioManager.STREAM_ALARM)
                            }
                            isLooping = true
                            prepare()
                            start()
                        }
                        result.success(true)
                    } catch (e: Exception) {
                        result.error("SOUND_ERROR", e.message, null)
                    }
                }
                "stopAlarm" -> {
                    stopAlarm()
                    result.success(true)
                }
                else -> result.notImplemented()
            }
        }

        // ── Foreground service bridge (NEW) ───────────────────────────────
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, FOREGROUND_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "startService" -> {
                        val intent = Intent(this, BatteryForegroundService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            startForegroundService(intent)
                        } else {
                            startService(intent)
                        }
                        result.success(true)
                    }
                    "stopService" -> {
                        val intent = Intent(this, BatteryForegroundService::class.java).apply {
                            action = BatteryForegroundService.ACTION_STOP
                        }
                        startService(intent)
                        result.success(true)
                    }
                    "dismissAlert" -> {
                        val intent = Intent(this, BatteryForegroundService::class.java).apply {
                            action = BatteryForegroundService.ACTION_DISMISS_ALERT
                        }
                        startService(intent)
                        result.success(true)
                    }
                    "isServiceRunning" -> {
                        val isRunning = isServiceRunning(BatteryForegroundService::class.java)
                        result.success(isRunning)
                    }
                    "getAlertFiredState" -> {
                        val prefs = getSharedPreferences("batterybuddy_prefs", MODE_PRIVATE)
                        result.success(prefs.getBoolean("alertFiredThisSession", false))
                    }
                    "checkNotificationPermission" -> {
                        val granted = hasNotificationPermission()
                        result.success(granted)
                    }
                    "requestNotificationPermission" -> {
                        if (hasNotificationPermission()) {
                            result.success(true)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pendingPermissionResult = result
                            requestPermissions(
                                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                PERMISSION_REQUEST_CODE
                            )
                        } else {
                            // API < 33 — permission implicitly granted
                            result.success(true)
                        }
                    }
                    "checkFullScreenIntentPermission" -> {
                        val granted = hasFullScreenIntentPermission()
                        result.success(granted)
                    }
                    "requestFullScreenIntentPermission" -> {
                        if (hasFullScreenIntentPermission()) {
                            result.success(true)
                        } else if (Build.VERSION.SDK_INT >= 34) {
                            pendingPermissionResult = result
                            requestPermissions(
                                arrayOf(Manifest.permission.USE_FULL_SCREEN_INTENT),
                                PERMISSION_REQUEST_CODE + 1
                            )
                        } else {
                            // API < 34 — permission implicitly granted
                            result.success(true)
                        }
                    }
                    else -> result.notImplemented()
                }
            }
    }

    // ── Intent Handling (from full-screen notification) ──────────────────────

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAlertIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        // Handle intent when activity is created fresh (e.g., cold start from notification)
        handleAlertIntent(intent)
    }

    /**
     * Check if the intent contains alert extras from a full-screen notification.
     * If so, forward them to Flutter via MethodChannel so it can navigate to the alert screen.
     */
    private fun handleAlertIntent(intent: Intent) {
        if (intent.hasExtra("navigate_to") && intent.getStringExtra("navigate_to") == "alert") {
            val engine = flutterEngine
            if (engine != null) {
                val channel = MethodChannel(engine.dartExecutor.binaryMessenger, FOREGROUND_CHANNEL)
                channel.invokeMethod("onAlertFromNotification", mapOf(
                    "thresholdReached" to intent.getIntExtra("thresholdReached", 80)
                ))
            }
        }
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    /** Check if POST_NOTIFICATIONS permission is granted (API 33+). */
    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Permission implicitly granted on older versions
        }
    }

    /** Check if USE_FULL_SCREEN_INTENT permission is granted (API 34+). */
    private fun hasFullScreenIntentPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 34) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.USE_FULL_SCREEN_INTENT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Permission implicitly granted on older versions
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        val callback = pendingPermissionResult
        if (callback != null) {
            val granted = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            callback.success(granted)
            pendingPermissionResult = null
        }
    }

    // ── Service check ────────────────────────────────────────────────────────

    private fun isServiceRunning(serviceClass: Class<*>): Boolean {
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        return manager.getRunningServices(Integer.MAX_VALUE)
            .any { it.service.className == serviceClass.name }
    }

    // ── Sound management (existing) ──────────────────────────────────────────

    private fun stopAlarm() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }
}
