package com.batterybuddy.data.source

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.model.BatteryStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class BatteryDataSource(private val context: Context) {

    private val _batteryChanges = MutableSharedFlow<BatteryState>(replay = 1)
    val batteryChanges: SharedFlow<BatteryState> = _batteryChanges.asSharedFlow()

    private var receiver: BroadcastReceiver? = null

    fun getCurrentBatteryState(): BatteryState {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return intent?.toBatteryState() ?: BatteryState(
            level = 0,
            status = BatteryStatus.UNKNOWN,
            isCharging = false,
            isFull = false
        )
    }

    fun observeBatteryChanges(): SharedFlow<BatteryState> {
        return batteryChanges
    }

    fun registerBatteryReceiver() {
        if (receiver != null) return

        receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val state = intent.toBatteryState()
                _batteryChanges.tryEmit(state)
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }

        context.registerReceiver(receiver, filter)
    }

    fun unregisterBatteryReceiver() {
        receiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: IllegalArgumentException) {
                // Receiver not registered
            }
            receiver = null
        }
    }

    private fun Intent.toBatteryState(): BatteryState {
        val level = getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)

        val percentage = if (scale != 0) (level * 100) / scale else 0
        val batteryStatus = BatteryStatus.fromBatteryStatus(status)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL

        return BatteryState(
            level = percentage,
            status = batteryStatus,
            isCharging = isCharging,
            isFull = isFull
        )
    }
}
