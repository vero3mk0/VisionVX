package com.visionvx.app.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.view.Display
import kotlin.math.sqrt

enum class DeviceTier { HIGH, MID, ENTRY }

/** Everything VISION VX can read without a sensitive permission. Unknown values stay null. */
data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val ramTotalMb: Long?,
    val cpuName: String?,
    val cpuCores: Int,
    val widthPx: Int,
    val heightPx: Int,
    val diagonalInches: Double?,
    val refreshHz: Float?,
    val sensorNames: List<String>,
    val hasGyroscope: Boolean,
    val batteryPercent: Int?,
    val batteryTempC: Float?,
    val tier: DeviceTier,
)

data class MemorySnapshot(val totalMb: Long, val availableMb: Long, val lowMemory: Boolean)

object DeviceProfiler {

    private const val MB = 1024L * 1024L

    fun read(context: Context): DeviceInfo {
        val app = context.applicationContext
        val metrics = app.resources.displayMetrics
        val ramTotal = memory(app)?.totalMb
        val refresh = (app.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager)
            .getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate
        val diagonal = if (metrics.xdpi > 0f && metrics.ydpi > 0f) {
            val w = metrics.widthPixels / metrics.xdpi
            val h = metrics.heightPixels / metrics.ydpi
            sqrt((w * w + h * h).toDouble())
        } else null
        val sensorManager = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensors = sensorManager.getSensorList(Sensor.TYPE_ALL)
            .map { it.name }
            .distinct()
            .sorted()
        val (percent, tempC) = batteryReading(app)

        return DeviceInfo(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            ramTotalMb = ramTotal,
            cpuName = cpuName(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            widthPx = metrics.widthPixels,
            heightPx = metrics.heightPixels,
            diagonalInches = diagonal,
            refreshHz = refresh,
            sensorNames = sensors,
            hasGyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null,
            batteryPercent = percent,
            batteryTempC = tempC,
            tier = tierFor(ramTotal),
        )
    }

    /** Current memory figures from the system. Needs no permission. */
    fun memory(context: Context): MemorySnapshot? {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return MemorySnapshot(info.totalMem / MB, info.availMem / MB, info.lowMemory)
    }

    /** Battery percentage and temperature from the sticky battery broadcast. */
    fun batteryReading(context: Context): Pair<Int?, Float?> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return Pair(null, null)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else null
        val tenthsC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempC = if (tenthsC == Int.MIN_VALUE) null else tenthsC / 10f
        return Pair(percent, tempC)
    }

    /**
     * Honest heuristic: tier is based on total RAM only. Android does not expose a
     * reliable "device class" through public APIs, so this is a starting point.
     */
    fun tierFor(ramTotalMb: Long?): DeviceTier = when {
        ramTotalMb == null -> DeviceTier.MID
        ramTotalMb <= 4096 -> DeviceTier.ENTRY
        ramTotalMb <= 8192 -> DeviceTier.MID
        else -> DeviceTier.HIGH
    }

    /** SoC name where Android exposes it (API 31+), otherwise the hardware string. */
    private fun cpuName(): String? {
        val soc = if (Build.VERSION.SDK_INT >= 31) {
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && it != Build.UNKNOWN }
                .joinToString(" ")
        } else ""
        if (soc.isNotBlank()) return soc
        return Build.HARDWARE.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
    }
}
