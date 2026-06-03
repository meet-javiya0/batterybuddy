package com.batterybuddy.di

import android.content.Context
import com.batterybuddy.alarm.AlarmScheduler
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.data.source.BatteryDataSource
import com.batterybuddy.data.source.PreferenceManager
import com.batterybuddy.notification.AlertManager
import com.batterybuddy.notification.NotificationChannels
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.permission.PermissionManager

class AppModule(private val appContext: Context) {

    private val preferenceManager: PreferenceManager by lazy { PreferenceManager(appContext) }
    private val batteryDataSource: BatteryDataSource by lazy { BatteryDataSource(appContext) }
    private val batteryRepository: BatteryRepository by lazy { BatteryRepository(batteryDataSource, preferenceManager) }

    fun provideBatteryRepository(): BatteryRepository = batteryRepository

    fun providePreferenceManager(): PreferenceManager = preferenceManager

    fun provideNotificationHelper(): NotificationHelper = NotificationHelper(appContext)
    fun provideAlertManager(): AlertManager = AlertManager(appContext, provideNotificationHelper())
    fun providePermissionManager(): PermissionManager = PermissionManager(appContext)
    fun provideAlarmScheduler(): AlarmScheduler = AlarmScheduler(appContext)

    fun createNotificationChannels() {
        NotificationChannels.createChannels(appContext)
    }

    companion object {
        @Volatile
        private var INSTANCE: AppModule? = null

        fun getInstance(context: Context): AppModule {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppModule(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
