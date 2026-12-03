package com.camiguinmarket.app

import android.app.Application
import com.onesignal.OneSignal
import org.osmdroid.config.Configuration

class CamiguinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        if (BuildConfig.ONESIGNAL_APP_ID.isNotBlank()) {
            OneSignal.initWithContext(this, BuildConfig.ONESIGNAL_APP_ID)
        }
    }
}
