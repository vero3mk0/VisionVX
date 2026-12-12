package com.visionvx.app.session

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.visionvx.app.MainActivity
import com.visionvx.app.R
import com.visionvx.app.VisionVxApp
import com.visionvx.app.data.SessionStore
import com.visionvx.app.ui.Routes

/**
 * Runs while a play session is on. It shows a live timer in the notification bar, sends a
 * heat alert and break reminders, and keeps the highest temperature up to date. It only reads
 * the system battery broadcast. It never looks at the game.
 */
class SessionService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var heatWarned = false
    private var receiverRegistered = false

    private val breakTick = object : Runnable {
        override fun run() {
            if (SessionStore.takeBreakReminder(this@SessionService)) {
                alert(R.string.session_alert_break, R.string.session_break_due, NOTIFICATION_BREAK)
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val tenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            if (tenths == Int.MIN_VALUE) return
            val tempC = tenths / 10f
            SessionStore.updatePeak(context, tempC)
            if (tempC >= HEAT_ALERT_C) {
                if (!heatWarned) {
                    heatWarned = true
                    alert(R.string.session_alert_heat, R.string.session_heat_alert, NOTIFICATION_HEAT)
                }
            } else if (tempC < HEAT_REARM_C) {
                heatWarned = false
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android expects startForeground() soon after every startForegroundService() call.
        ensureForeground()
        if (intent?.action == ACTION_STOP) {
            SessionController.stop(this)
            stopSelf()
            return START_NOT_STICKY
        }
        if (SessionStore.active(this) == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        handler.removeCallbacks(breakTick)
        handler.post(breakTick)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(breakTick)
        if (receiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    private fun ensureForeground() {
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    /** Ongoing notification with a live chronometer and a Stop button. */
    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this,
            REQ_STOP,
            Intent(this, SessionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val startedAt = SessionStore.active(this)?.startMs ?: System.currentTimeMillis()
        return NotificationCompat.Builder(this, VisionVxApp.CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.session_running))
            .setContentText(getString(R.string.session_notif_text))
            .setUsesChronometer(true)
            .setWhen(startedAt)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp(REQ_OPEN))
            .addAction(0, getString(R.string.session_stop), stopIntent)
            .build()
    }

    /** Heat and break alerts. Skipped quietly when notifications are not allowed. */
    private fun alert(titleRes: Int, textRes: Int, id: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notification = NotificationCompat.Builder(this, VisionVxApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(titleRes))
            .setContentText(getString(textRes))
            .setAutoCancel(true)
            .setContentIntent(openApp(id))
            .build()
        NotificationManagerCompat.from(this).notify(id, notification)
    }

    private fun openApp(requestCode: Int): PendingIntent = PendingIntent.getActivity(
        this,
        requestCode,
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_ROUTE, Routes.PERFORMANCE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val ACTION_STOP = "com.visionvx.app.session.STOP"
        private const val NOTIFICATION_ID = 702
        private const val NOTIFICATION_HEAT = 703
        private const val NOTIFICATION_BREAK = 704
        private const val REQ_OPEN = 21
        private const val REQ_STOP = 22
        private const val HEAT_ALERT_C = 42f
        private const val HEAT_REARM_C = 40f
        private const val TICK_MS = 60_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, SessionService::class.java),
            )
        }
    }
}
