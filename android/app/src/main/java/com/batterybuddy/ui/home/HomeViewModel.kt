package com.batterybuddy.ui.home

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.di.AppModule
import com.batterybuddy.permission.PermissionManager
import com.batterybuddy.service.BatteryMonitorService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PermissionState {
    data object Granted : PermissionState()
    data object Needed : PermissionState()
    data class Rationale(val permission: String) : PermissionState()
    data class Denied(val permission: String) : PermissionState()
    data object Loading : PermissionState()
}

class HomeViewModel(
    private val batteryRepository: BatteryRepository,
    private val permissionManager: PermissionManager,
    private val appModule: AppModule,
    private val context: Context
) : ViewModel() {

    private val _batteryState = MutableStateFlow(BatteryState(0, com.batterybuddy.data.model.BatteryStatus.UNKNOWN, false, false))
    val batteryState: StateFlow<BatteryState> = _batteryState.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _permissionState = MutableStateFlow<PermissionState>(PermissionState.Loading)
    val permissionState: StateFlow<PermissionState> = _permissionState.asStateFlow()

    init {
        // Get initial battery state
        _batteryState.value = batteryRepository.getCurrentBatteryState()

        // Observe battery changes
        viewModelScope.launch {
            batteryRepository.batteryState.collect { state ->
                _batteryState.value = state
            }
        }

        // Check initial monitoring state
        viewModelScope.launch {
            _isMonitoring.value = appModule.providePreferenceManager().isMonitoringEnabled
        }

        // Check permissions
        checkPermissionState()
    }

    fun startMonitoring() {
        BatteryMonitorService.start(context)
        _isMonitoring.value = true
        viewModelScope.launch {
            appModule.providePreferenceManager().isMonitoringEnabled = true
        }
    }

    fun stopMonitoring() {
        BatteryMonitorService.stop(context)
        _isMonitoring.value = false
        viewModelScope.launch {
            appModule.providePreferenceManager().isMonitoringEnabled = false
        }
    }

    fun toggleMonitoring() {
        if (_isMonitoring.value) {
            stopMonitoring()
        } else {
            startMonitoring()
        }
    }

    fun checkPermissions(activity: Activity): Boolean {
        return if (permissionManager.hasPostNotifications()) {
            _permissionState.value = PermissionState.Granted
            true
        } else {
            _permissionState.value = PermissionState.Needed
            false
        }
    }

    fun handlePermissionResult(requestCode: Int, grantResults: IntArray) {
        if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            _permissionState.value = PermissionState.Granted
        } else {
            _permissionState.value = PermissionState.Denied(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun openSettings(activity: Activity) {
        permissionManager.openAppSettings(activity)
    }

    private fun checkPermissionState() {
        _permissionState.value = if (permissionManager.areAllPermissionsGranted()) {
            PermissionState.Granted
        } else {
            PermissionState.Needed
        }
    }
}
