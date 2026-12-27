package com.batterybuddy.data.repository

import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.source.BatteryDataSource
import com.batterybuddy.data.source.PreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.shareIn

class BatteryRepository(
    private val batteryDataSource: BatteryDataSource,
    private val preferenceManager: PreferenceManager,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {

    /** Live while anything collects it, so the home screen updates with monitoring on or off. */
    val batteryState: SharedFlow<BatteryState> = batteryDataSource.observeBatteryChanges()
        .shareIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), replay = 1)

    var isMonitoringEnabled: Boolean by preferenceManager::isMonitoringEnabled

    private val _alertThreshold = MutableStateFlow(preferenceManager.alertThreshold)
    val alertThreshold: StateFlow<Int> = _alertThreshold.asStateFlow()

    /** A new level is a new request, so it can alert again in the current charging session. */
    fun setAlertThreshold(percent: Int) {
        if (percent == _alertThreshold.value) return
        preferenceManager.alertThreshold = percent
        preferenceManager.resetAlertSession()
        _alertThreshold.value = preferenceManager.alertThreshold
    }

    fun getCurrentBatteryState(): BatteryState = batteryDataSource.getCurrentBatteryState()

    /** Silences alerts until the charger is unplugged. */
    fun cancelAlertSession() {
        preferenceManager.alertCancelledForSession = true
    }

    fun resetAlertSession() = preferenceManager.resetAlertSession()
}
