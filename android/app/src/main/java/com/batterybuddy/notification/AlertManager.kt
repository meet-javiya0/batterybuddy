package com.batterybuddy.notification

import com.batterybuddy.data.model.BatteryState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Owns the alert that is on screen. The service and the alert screen must share one instance. */
class AlertManager(private val notificationHelper: NotificationHelper) {

    private val _isAlertActive = MutableStateFlow(false)
    val isAlertActive: StateFlow<Boolean> = _isAlertActive.asStateFlow()

    /** Returns false if the notification could not be posted, so the caller can retry later. */
    fun triggerAlert(state: BatteryState): Boolean {
        val shown = notificationHelper.showAlertNotification(state)
        if (shown) _isAlertActive.value = true
        return shown
    }

    fun dismissAlert() {
        _isAlertActive.value = false
        notificationHelper.cancelAlertNotification()
    }
}
