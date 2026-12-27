package com.batterybuddy.util

import android.content.Intent
import android.os.BatteryManager
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.model.BatteryStatus

/** Reads the extras of an [Intent.ACTION_BATTERY_CHANGED] broadcast. */
fun Intent.toBatteryState(): BatteryState {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
    val plugged = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)

    val percentage = if (scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 0
    val isFull = status == BatteryManager.BATTERY_STATUS_FULL

    return BatteryState(
        level = percentage,
        status = BatteryStatus.fromBatteryStatus(status),
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || isFull,
        isFull = isFull,
        isPluggedIn = plugged != 0
    )
}
