package com.batterybuddy.di

import android.content.Context
import com.batterybuddy.BatteryBuddyApp
import com.batterybuddy.alarm.AlarmScheduler
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.data.source.BatteryDataSource
import com.batterybuddy.data.source.PreferenceManager
import com.batterybuddy.notification.AlarmPlayer
import com.batterybuddy.notification.AlertManager
import com.batterybuddy.notification.ChargeAlertController
import com.batterybuddy.notification.NotificationChannels
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.permission.PermissionManager
import com.batterybuddy.service.MonitoringController

/** Hand-written dependency container; owned by [BatteryBuddyApp], one per process. */
class AppModule(private val appContext: Context) {

    private val preferenceManager by lazy { PreferenceManager(appContext) }

    val batteryRepository by lazy {
        BatteryRepository(BatteryDataSource(appContext), preferenceManager)
    }
    val notificationHelper by lazy { NotificationHelper(appContext) }
    val alertManager by lazy { AlertManager(notificationHelper, AlarmPlayer(appContext)) }
    val chargeAlertController by lazy { ChargeAlertController(preferenceManager, alertManager) }
    val alarmScheduler by lazy { AlarmScheduler(appContext) }
    val permissionManager by lazy { PermissionManager(appContext, alarmScheduler) }
    val monitoringController by lazy {
        MonitoringController(appContext, batteryRepository, permissionManager, alarmScheduler)
    }

    fun createNotificationChannels() {
        NotificationChannels.createChannels(appContext)
    }

    companion object {
        fun getInstance(context: Context): AppModule =
            (context.applicationContext as BatteryBuddyApp).appModule
    }
}
