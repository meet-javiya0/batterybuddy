package com.batterybuddy.notification

import com.batterybuddy.data.model.BatteryState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Owns the ringing alert. The service and the alert screen must share one instance. */
class AlertManager(
    private val notificationHelper: NotificationHelper,
    private val alarmPlayer: AlarmPlayer,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    private var timeoutJob: Job? = null

    /**
     * Rings until [dismissAlert], or for [MAX_RINGING_MS] if nobody is there. Returns false if the
     * notification could not be posted; it does not ring then, as there would be no way to stop it.
     */
    fun triggerAlert(state: BatteryState): Boolean {
        if (!notificationHelper.showAlertNotification(state)) return false
        alarmPlayer.start()
        _isRinging.value = true
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(MAX_RINGING_MS)
            dismissAlert()
        }
        return true
    }

    fun dismissAlert() {
        if (_isRinging.value) alarmPlayer.stop()
        _isRinging.value = false
        notificationHelper.cancelAlertNotification()
        timeoutJob?.cancel()
    }

    companion object {
        const val MAX_RINGING_MS = 45_000L
    }
}
