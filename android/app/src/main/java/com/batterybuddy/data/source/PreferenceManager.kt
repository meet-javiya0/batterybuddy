package com.batterybuddy.data.source

import android.content.Context
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.model.BatteryStatus

class PreferenceManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isAlertShownForSession: Boolean
        get() = prefs.getBoolean(KEY_ALERT_SHOWN, false)
        set(value) = prefs.edit().putBoolean(KEY_ALERT_SHOWN, value).apply()

    var isCharging: Boolean
        get() = prefs.getBoolean(KEY_IS_CHARGING, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_CHARGING, value).apply()

    var isMonitoringEnabled: Boolean
        get() = prefs.getBoolean(KEY_MONITORING_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_MONITORING_ENABLED, value).apply()

    var alertCancelledForSession: Boolean
        get() = prefs.getBoolean(KEY_ALERT_CANCELLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ALERT_CANCELLED, value).apply()

    fun resetAlertSession() {
        prefs.edit()
            .putBoolean(KEY_ALERT_SHOWN, false)
            .putBoolean(KEY_ALERT_CANCELLED, false)
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "batterybuddy"
        const val KEY_ALERT_SHOWN = "alert_shown_for_session"
        const val KEY_IS_CHARGING = "is_currently_charging"
        const val KEY_MONITORING_ENABLED = "monitoring_enabled"
        const val KEY_ALERT_CANCELLED = "alert_cancelled_for_session"
    }
}
