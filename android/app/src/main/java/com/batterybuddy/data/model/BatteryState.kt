package com.batterybuddy.data.model

/**
 * @property isPluggedIn whether external power is connected. This is not the same as [isCharging]:
 * phones that cap charging (for example at 80%) report "not charging" while still plugged in.
 */
data class BatteryState(
    val level: Int,
    val status: BatteryStatus,
    val isCharging: Boolean,
    val isFull: Boolean,
    val isPluggedIn: Boolean
) {
    companion object {
        val UNKNOWN = BatteryState(
            level = 0,
            status = BatteryStatus.UNKNOWN,
            isCharging = false,
            isFull = false,
            isPluggedIn = false
        )
    }
}
