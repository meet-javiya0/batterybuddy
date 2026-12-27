package com.batterybuddy

import android.app.Application
import com.batterybuddy.di.AppModule

class BatteryBuddyApp : Application() {
    val appModule by lazy { AppModule(this) }

    override fun onCreate() {
        super.onCreate()
        appModule.createNotificationChannels()
    }
}
