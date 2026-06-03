package com.batterybuddy.ui.alert

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.batterybuddy.R
import com.batterybuddy.di.AppModule
import com.batterybuddy.ui.theme.BatteryBuddyTheme

class AlertActivity : ComponentActivity() {

    private val alertViewModel: AlertViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val batteryLevel = intent?.getIntExtra(EXTRA_BATTERY_LEVEL, 80) ?: 80
                val appModule = AppModule.getInstance(this@AlertActivity)
                @Suppress("UNCHECKED_CAST")
                return AlertViewModel(
                    batteryRepository = appModule.provideBatteryRepository(),
                    alertManager = appModule.provideAlertManager(),
                    batteryLevel = batteryLevel
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Wake screen + show over lock screen
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)

        setContent {
            BatteryBuddyTheme {
                AlertScreen(viewModel = alertViewModel, onDismiss = { finish() })
            }
        }

        alertViewModel.startAutoDismissTimer()
    }

    override fun onDestroy() {
        alertViewModel.dismiss()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_BATTERY_LEVEL = "extra_battery_level"
        const val EXTRA_IS_CHARGING = "extra_is_charging"
    }
}

@Composable
fun AlertScreen(viewModel: AlertViewModel, onDismiss: () -> Unit) {
    val percentage by viewModel.batteryPercentage.collectAsState()
    val secondsLeft by viewModel.remainingSeconds.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFD32F2F))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.alert_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "$percentage%",
            fontSize = 72.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.alert_notification_text),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                viewModel.stopAndCancelSession()
                onDismiss()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color(0xFFD32F2F)
            ),
            modifier = Modifier.size(width = 200.dp, height = 56.dp)
        ) {
            Text(
                text = stringResource(R.string.stop_alerts),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.auto_dismiss, secondsLeft),
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
