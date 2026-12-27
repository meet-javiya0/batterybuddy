package com.batterybuddy

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.batterybuddy.di.AppModule
import com.batterybuddy.ui.home.HomeScreen
import com.batterybuddy.ui.home.HomeViewModel
import com.batterybuddy.ui.home.MissingPermission
import com.batterybuddy.ui.theme.BatteryBuddyTheme

class MainActivity : ComponentActivity() {

    // The default factory keeps the first Application it sees in a static, which breaks tests
    private val viewModel: HomeViewModel by viewModels {
        viewModelFactory { initializer { HomeViewModel(application) } }
    }
    private val permissionManager by lazy { AppModule.getInstance(this).permissionManager }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // After repeated denials Android stops showing the dialog; settings is the only way left.
            if (!granted && !shouldShowRequestPermissionRationale(NOTIFICATION_PERMISSION)) {
                startActivity(permissionManager.notificationSettingsIntent())
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BatteryBuddyTheme {
                val batteryState by viewModel.batteryState.collectAsStateWithLifecycle()
                val isMonitoring by viewModel.isMonitoring.collectAsStateWithLifecycle()
                val alertThreshold by viewModel.alertThreshold.collectAsStateWithLifecycle()
                val missingPermission by viewModel.missingPermission.collectAsStateWithLifecycle()

                HomeScreen(
                    batteryState = batteryState,
                    isMonitoring = isMonitoring,
                    alertThreshold = alertThreshold,
                    missingPermission = missingPermission,
                    onMonitoringChange = viewModel::setMonitoring,
                    onThresholdChange = viewModel::setAlertThreshold,
                    onRequestPermission = ::requestPermission
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    private fun requestPermission(missing: MissingPermission) {
        when (missing) {
            MissingPermission.NOTIFICATIONS -> {
                val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, NOTIFICATION_PERMISSION) !=
                    PackageManager.PERMISSION_GRANTED
                if (canAsk) {
                    notificationPermissionLauncher.launch(NOTIFICATION_PERMISSION)
                } else {
                    startActivity(permissionManager.notificationSettingsIntent())
                }
            }

            MissingPermission.FULL_SCREEN_ALERT ->
                startActivity(permissionManager.fullScreenIntentSettingsIntent())

            MissingPermission.START_ON_CHARGE ->
                startActivity(permissionManager.exactAlarmSettingsIntent())
        }
    }

    private companion object {
        // Inlined constant; only requested on Android 13+, where it exists.
        const val NOTIFICATION_PERMISSION = "android.permission.POST_NOTIFICATIONS"
    }
}
