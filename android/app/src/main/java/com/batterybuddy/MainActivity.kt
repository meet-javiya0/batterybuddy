package com.batterybuddy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.batterybuddy.di.AppModule
import com.batterybuddy.ui.home.HomeScreen
import com.batterybuddy.ui.home.HomeViewModel
import com.batterybuddy.ui.home.PermissionState
import com.batterybuddy.ui.theme.BatteryBuddyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appModule = AppModule.getInstance(this)
        val viewModel = HomeViewModel(
            batteryRepository = appModule.provideBatteryRepository(),
            permissionManager = appModule.providePermissionManager(),
            appModule = appModule,
            context = applicationContext
        )

        setContent {
            BatteryBuddyTheme {
                val permissionState by viewModel.permissionState.collectAsState()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (isGranted) {
                        viewModel.handlePermissionResult(0, intArrayOf(PackageManager.PERMISSION_GRANTED))
                    } else {
                        viewModel.handlePermissionResult(0, intArrayOf(PackageManager.PERMISSION_DENIED))
                    }
                }

                LaunchedEffect(permissionState) {
                    if (permissionState is PermissionState.Needed) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }
                }

                HomeScreen(viewModel = viewModel)
            }
        }
    }
}
