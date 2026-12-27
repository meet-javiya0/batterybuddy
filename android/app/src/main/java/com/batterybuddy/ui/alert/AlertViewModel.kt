package com.batterybuddy.ui.alert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.notification.AlertManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlertViewModel(
    private val batteryRepository: BatteryRepository,
    private val alertManager: AlertManager,
    val batteryLevel: Int
) : ViewModel() {

    /** Becomes true once the alert is over, by any route; the screen then closes itself. */
    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    init {
        // Ringing also ends on unplug, timeout, or Stop in the notification. The current value is
        // skipped: it is false when the screen is opened from a notification that outlived the process.
        viewModelScope.launch {
            alertManager.isRinging.drop(1).first { ringing -> !ringing }
            _isFinished.value = true
        }
    }

    fun stop() {
        batteryRepository.cancelAlertSession()
        alertManager.dismissAlert()
        _isFinished.value = true
    }
}
