package com.batterybuddy

import android.app.Application

class BatteryBuddyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // DI and notification channels will be initialized here
    }
}
