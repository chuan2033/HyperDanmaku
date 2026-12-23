package com.chuanyi.hyperdanmaku

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

class App : Application(), XposedServiceHelper.OnServiceListener {
    override fun onCreate() {
        super.onCreate()
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        xposed = service
    }

    override fun onServiceDied(service: XposedService) {
        if (xposed === service) xposed = null
    }

    companion object {
        /** Connection to the framework, or null while the module is not active. */
        var xposed by mutableStateOf<XposedService?>(null)
            private set
    }
}
