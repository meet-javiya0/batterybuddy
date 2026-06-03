package com.batterybuddy.notification

import android.content.Context
import com.batterybuddy.data.model.BatteryState
import java.util.concurrent.atomic.AtomicBoolean

class AlertManager(
    private val context: Context,
    private val notificationHelper: NotificationHelper
) {
    private val isAlertActive = AtomicBoolean(false)

    fun triggerAlert(state: BatteryState): Boolean {
        if (!isAlertActive.compareAndSet(false, true)) {
            return false // Alert already active
        }
        val notification = notificationHelper.buildAlertNotification(state)
        notificationHelper.showAlertNotification(notification)
        return true
    }

    fun dismissAlert() {
        isAlertActive.set(false)
        notificationHelper.cancelAlertNotification()
    }

    fun cancelSession() {
        isAlertActive.set(false)
        notificationHelper.cancelAlertNotification()
    }

    fun isAlertCurrentlyActive(): Boolean = isAlertActive.get()
}
