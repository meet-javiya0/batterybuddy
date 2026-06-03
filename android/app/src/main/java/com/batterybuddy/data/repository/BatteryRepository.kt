package com.batterybuddy.data.repository

import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.source.BatteryDataSource
import com.batterybuddy.data.source.PreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext

class BatteryRepository(
    private val batteryDataSource: BatteryDataSource,
    private val preferenceManager: PreferenceManager,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) {

    val batteryState: SharedFlow<BatteryState> = batteryDataSource.observeBatteryChanges()
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    val chargingState: Flow<Boolean> = batteryState.map { it.isCharging }

    fun getCurrentBatteryState(): BatteryState {
        return batteryDataSource.getCurrentBatteryState()
    }

    suspend fun isAlertShownThisSession(): Boolean = withContext(Dispatchers.IO) {
        preferenceManager.isAlertShownForSession
    }

    suspend fun markAlertShown() = withContext(Dispatchers.IO) {
        preferenceManager.isAlertShownForSession = true
    }

    suspend fun cancelAlertSession() = withContext(Dispatchers.IO) {
        preferenceManager.alertCancelledForSession = true
        preferenceManager.isAlertShownForSession = true
    }

    suspend fun resetAlertSession() = withContext(Dispatchers.IO) {
        preferenceManager.resetAlertSession()
    }

    suspend fun isCurrentlyCharging(): Boolean = withContext(Dispatchers.IO) {
        preferenceManager.isCharging
    }

    suspend fun setChargingStatus(charging: Boolean) = withContext(Dispatchers.IO) {
        preferenceManager.isCharging = charging
    }

    fun registerBatteryReceiver() {
        batteryDataSource.registerBatteryReceiver()
    }

    fun unregisterBatteryReceiver() {
        batteryDataSource.unregisterBatteryReceiver()
    }
}
