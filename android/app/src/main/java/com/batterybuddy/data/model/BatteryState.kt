package com.batterybuddy.data.model

data class BatteryState(
    val level: Int,
    val status: BatteryStatus,
    val isCharging: Boolean,
    val isFull: Boolean
)
