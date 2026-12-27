package com.batterybuddy.data.source

import android.content.Context
import androidx.core.content.edit
import com.batterybuddy.data.model.AlertThreshold

class PreferenceManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** What the user asked for; the service may still be stopped (for example after a reboot). */
    var isMonitoringEnabled: Boolean
        get() = prefs.getBoolean(KEY_MONITORING_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_MONITORING_ENABLED, value) }

    /** Battery percentage to alert at. */
    var alertThreshold: Int
        get() = prefs.getInt(KEY_ALERT_THRESHOLD, AlertThreshold.DEFAULT)
        set(value) = prefs.edit {
            putInt(KEY_ALERT_THRESHOLD, value.coerceIn(AlertThreshold.MIN, AlertThreshold.MAX))
        }

    var isAlertShownForSession: Boolean
        get() = prefs.getBoolean(KEY_ALERT_SHOWN, false)
        set(value) = prefs.edit { putBoolean(KEY_ALERT_SHOWN, value) }

    var alertCancelledForSession: Boolean
        get() = prefs.getBoolean(KEY_ALERT_CANCELLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ALERT_CANCELLED, value) }

    fun resetAlertSession() = prefs.edit {
        putBoolean(KEY_ALERT_SHOWN, false)
        putBoolean(KEY_ALERT_CANCELLED, false)
    }

    companion object {
        private const val PREFS_NAME = "batterybuddy"
        private const val KEY_ALERT_THRESHOLD = "alert_threshold"
        private const val KEY_ALERT_SHOWN = "alert_shown_for_session"
        private const val KEY_MONITORING_ENABLED = "monitoring_enabled"
        private const val KEY_ALERT_CANCELLED = "alert_cancelled_for_session"
    }
}
