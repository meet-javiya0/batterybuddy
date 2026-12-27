package com.batterybuddy.data.source

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.util.toBatteryState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BatteryDataSource(private val context: Context) {

    fun getCurrentBatteryState(): BatteryState {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return intent?.toBatteryState() ?: BatteryState.UNKNOWN
    }

    /**
     * Emits the current state and every later change; the receiver lives only while collected.
     *
     * Only ACTION_BATTERY_CHANGED is observed. It is also sent on plug and unplug, whereas
     * ACTION_POWER_CONNECTED/DISCONNECTED carry no battery extras and would read as 0%.
     */
    fun observeBatteryChanges(): Flow<BatteryState> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                trySend(intent.toBatteryState())
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        awaitClose { context.unregisterReceiver(receiver) }
    }
}
