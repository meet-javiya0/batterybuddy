package com.batterybuddy.notification

import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.source.PreferenceManager

/**
 * Decides when to alert: once per charging session, when the level reaches the
 * percentage the user chose.
 *
 * A session ends when the charger is unplugged. If the battery instead drains well below the
 * threshold while plugged in, the alert re-arms, unless the user chose to stop alerts.
 */
class ChargeAlertController(
    private val preferenceManager: PreferenceManager,
    private val alertManager: AlertManager
) {

    fun onBatteryUpdate(state: BatteryState) {
        val threshold = preferenceManager.alertThreshold
        when {
            !state.isPluggedIn -> {
                preferenceManager.resetAlertSession()
                alertManager.dismissAlert()
            }

            // Some batteries report full at 99%, which must still satisfy a 100% setting
            state.level >= threshold || state.isFull -> {
                val alreadyHandled = preferenceManager.isAlertShownForSession ||
                    preferenceManager.alertCancelledForSession
                if (!alreadyHandled && alertManager.triggerAlert(state)) {
                    preferenceManager.isAlertShownForSession = true
                }
            }

            state.level <= threshold - REARM_MARGIN_PERCENT ->
                preferenceManager.isAlertShownForSession = false
        }
    }

    companion object {
        /** Stops a level hovering around the threshold from alerting again and again. */
        const val REARM_MARGIN_PERCENT = 5
    }
}
