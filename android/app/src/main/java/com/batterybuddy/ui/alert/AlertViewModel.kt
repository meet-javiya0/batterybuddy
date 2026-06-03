package com.batterybuddy.ui.alert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.notification.AlertManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlertViewModel(
    private val batteryRepository: BatteryRepository,
    private val alertManager: AlertManager,
    batteryLevel: Int
) : ViewModel() {

    private val _batteryPercentage = MutableStateFlow(batteryLevel)
    val batteryPercentage: StateFlow<Int> = _batteryPercentage.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(30)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private var autoDismissJob: Job? = null

    fun dismiss() {
        autoDismissJob?.cancel()
        alertManager.dismissAlert()
    }

    fun stopAndCancelSession() {
        autoDismissJob?.cancel()
        viewModelScope.launch {
            batteryRepository.cancelAlertSession()
        }
        alertManager.cancelSession()
    }

    fun startAutoDismissTimer(delayMs: Long = 30_000L) {
        autoDismissJob?.cancel()
        autoDismissJob = viewModelScope.launch {
            val totalSeconds = (delayMs / 1000).toInt()
            for (i in totalSeconds downTo 1) {
                _remainingSeconds.value = i
                delay(1000)
            }
            // Auto-dismiss after timer completes
            dismiss()
        }
    }

    override fun onCleared() {
        autoDismissJob?.cancel()
        super.onCleared()
    }
}
