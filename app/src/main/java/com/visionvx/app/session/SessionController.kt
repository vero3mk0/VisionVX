package com.visionvx.app.session

import android.content.Context
import android.content.Intent
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.SessionStore

/** Starts and ends a play session. The app and the notification's Stop button both use this. */
object SessionController {

    fun start(context: Context) {
        val (level, temp) = DeviceProfiler.batteryReading(context)
        SessionStore.start(context, level, temp)
        SessionService.start(context)
    }

    fun stop(context: Context) {
        val (level, _) = DeviceProfiler.batteryReading(context)
        SessionStore.stop(context, level)
        context.stopService(Intent(context, SessionService::class.java))
    }
}
