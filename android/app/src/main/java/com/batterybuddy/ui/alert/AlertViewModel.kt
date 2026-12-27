package com.batterybuddy.ui.alert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.notification.AlertManager
import kotlinx.coroutines.delay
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

    private val _remainingSeconds = MutableStateFlow(AUTO_DISMISS_SECONDS)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    /** Becomes true once the alert is over, by any route; the screen then closes itself. */
    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    init {
        // Started here rather than in the activity so rotation does not restart the countdown.
        viewModelScope.launch {
            while (_remainingSeconds.value > 0) {
                delay(1000)
                _remainingSeconds.value--
            }
            dismiss()
        }
        // The service ends the alert when the charger is unplugged. The current value is skipped:
        // it is false when the alert is opened from a notification that outlived the process.
        viewModelScope.launch {
            alertManager.isAlertActive.drop(1).first { active -> !active }
            _isFinished.value = true
        }
    }

    fun dismiss() {
        alertManager.dismissAlert()
        _isFinished.value = true
    }

    fun stopAndCancelSession() {
        batteryRepository.cancelAlertSession()
        dismiss()
    }

    private companion object {
        const val AUTO_DISMISS_SECONDS = 30
    }
}
