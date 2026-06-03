package com.batterybuddy.util

import android.content.Intent
import android.os.BatteryManager
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.model.BatteryStatus

fun Intent.toBatteryState(): BatteryState {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)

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