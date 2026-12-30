package com.example

import android.app.Application
import com.example.util.DeviceIntegration

class NotiCapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            DeviceIntegration.createNotificationChannels(this)
        }
    }
}
