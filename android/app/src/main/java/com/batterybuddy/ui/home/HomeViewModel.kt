package com.batterybuddy.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.di.AppModule
import com.batterybuddy.service.BatteryMonitorService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

/** Something the user still has to allow for alerts to work fully. */
enum class MissingPermission { NOTIFICATIONS, FULL_SCREEN_ALERT }

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val appModule = AppModule.getInstance(application)
    private val batteryRepository = appModule.batteryRepository

    val batteryState: StateFlow<BatteryState> = batteryRepository.batteryState.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        batteryRepository.getCurrentBatteryState()
    )

    private val _isMonitoring = MutableStateFlow(batteryRepository.isMonitoringEnabled)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    val alertThreshold: StateFlow<Int> = batteryRepository.alertThreshold

    private val _missingPermission = MutableStateFlow(findMissingPermission())
    val missingPermission: StateFlow<MissingPermission?> = _missingPermission.asStateFlow()

    /** Called whenever the screen becomes visible, including on return from system settings. */
    fun onResume() {
        _missingPermission.value = findMissingPermission()
        // The switch says monitoring is on, so make that true if the system stopped the service.
        if (_isMonitoring.value && !BatteryMonitorService.isRunning) {
            BatteryMonitorService.start(getApplication())
        }
    }

    fun setMonitoring(enabled: Boolean) {
        // Saved first: the service reads it when it starts.
        batteryRepository.isMonitoringEnabled = enabled
        _isMonitoring.value = enabled
        if (enabled) {
            BatteryMonitorService.start(getApplication())
        } else {
            BatteryMonitorService.stop(getApplication())
        }
    }

    fun setAlertThreshold(percent: Int) = batteryRepository.setAlertThreshold(percent)

    private fun findMissingPermission(): MissingPermission? = with(appModule.permissionManager) {
        when {
            !canPostNotifications() -> MissingPermission.NOTIFICATIONS
            !canUseFullScreenIntent() -> MissingPermission.FULL_SCREEN_ALERT
            else -> null
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
