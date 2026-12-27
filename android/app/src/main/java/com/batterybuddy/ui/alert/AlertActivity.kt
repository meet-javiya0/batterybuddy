package com.batterybuddy.ui.alert

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.batterybuddy.R
import com.batterybuddy.di.AppModule
import com.batterybuddy.notification.ChargeAlertController
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.ui.theme.BatteryBuddyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlertActivity : ComponentActivity() {

    private val alertViewModel: AlertViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val batteryLevel = intent.getIntExtra(
                    NotificationHelper.EXTRA_BATTERY_LEVEL,
                    ChargeAlertController.THRESHOLD_PERCENT
                )
                val appModule = AppModule.getInstance(this@AlertActivity)
                @Suppress("UNCHECKED_CAST")
                return AlertViewModel(
                    batteryRepository = appModule.batteryRepository,
                    alertManager = appModule.alertManager,
                    batteryLevel = batteryLevel
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                val secondsLeft by alertViewModel.remainingSeconds.collectAsStateWithLifecycle()
                AlertScreen(
                    percentage = alertViewModel.batteryLevel,
                    secondsLeft = secondsLeft,
                    onStop = alertViewModel::stopAndCancelSession
                )
            }
        }

        lifecycleScope.launch {
            alertViewModel.isFinished.first { it }
            finish()
        }
    }

    override fun onDestroy() {
        // Not on rotation, where the activity is recreated and the alert carries on
        if (isFinishing) alertViewModel.dismiss()
        super.onDestroy()
    }
}

@Composable
fun AlertScreen(percentage: Int, secondsLeft: Int, onStop: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFD32F2F))
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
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
            onClick = onStop,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color(0xFFD32F2F)
            ),
            modifier = Modifier.heightIn(min = 56.dp)
        ) {
            Text(
                text = stringResource(R.string.stop_alerts),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = pluralStringResource(R.plurals.auto_dismiss, secondsLeft, secondsLeft),
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
