package com.mobilecampus.weather

import android.app.Application
import android.util.Log
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.AppMetricaConfig

class WeatherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.APPMETRICA_API_KEY.isNotBlank()) {
            runCatching {
                val config = AppMetricaConfig.newConfigBuilder(BuildConfig.APPMETRICA_API_KEY)
                    .apply { if (BuildConfig.DEBUG) withLogs() }
                    .build()
                AppMetrica.activate(this, config)
                AppMetrica.enableActivityAutoTracking(this)
                Analytics.active = true
                Log.i("QuietSkyAnalytics", "AppMetrica activated")
                Analytics.event("app_open")
            }.onFailure { Log.e("QuietSkyAnalytics", "Activation failed", it) }
        }
    }
}

object Analytics {
    var active = false
        internal set

    fun event(name: String): Boolean {
        if (!active) return false
        return runCatching {
            AppMetrica.reportEvent(name)
            Log.i("QuietSkyAnalytics", "Event reported: $name")
        }.isSuccess
    }

    fun sendTestEvent(): Boolean {
        if (!event("demo_event")) return false
        return runCatching { AppMetrica.sendEventsBuffer() }.isSuccess
    }
}
