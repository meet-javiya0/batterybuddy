package com.batterybuddy.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.batterybuddy.di.AppModule

/** Resumes monitoring after a reboot or an app update, if the user had it turned on. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        if (!AppModule.getInstance(context).batteryRepository.isMonitoringEnabled) return

        try {
            BatteryMonitorService.start(context)
        } catch (e: IllegalStateException) {
            // Background start refused; monitoring resumes when the app is next opened
            Log.w("BootReceiver", "Could not resume monitoring", e)
        }
    }
}
