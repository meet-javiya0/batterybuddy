package com.batterybuddy

import android.app.Application
import com.batterybuddy.di.AppModule

class BatteryBuddyApp : Application() {
    val appModule: AppModule by lazy { AppModule.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        appModule.createNotificationChannels()
        appModule.providePreferenceManager().resetAlertSession()
    }
}
