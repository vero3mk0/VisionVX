package com.visionvx.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A finished play session. Temperatures and battery come from the system battery broadcast. */
data class PlaySession(
    val startMs: Long,
    val endMs: Long,
    val peakTempC: Float?,
    val batteryStart: Int?,
    val batteryEnd: Int?,
) {
    val durationMs: Long get() = endMs - startMs
}

/** A session that is running. Kept in preferences so it survives the app being closed. */
data class ActiveSession(
    val startMs: Long,
    val batteryStart: Int?,
    val peakTempC: Float?,
    val breakEveryMin: Int,
    val lastBreakMs: Long,
)

/**
 * Play sessions: start, end, a short history, and break reminders. Everything is read from
 * the system battery broadcast. Nothing here looks at the game itself.
 */
object SessionStore {

    private const val PREFS = "visionvx_prefs"
    private const val KEY_ACTIVE = "session_active"
    private const val KEY_HISTORY = "session_history"
    private const val KEY_BREAK_MIN = "session_break_min"

    const val MAX_HISTORY = 10
    val BREAK_CHOICES = listOf(30, 45, 60)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun breakEveryMinutes(context: Context): Int = prefs(context).getInt(KEY_BREAK_MIN, 45)

    fun setBreakEveryMinutes(context: Context, minutes: Int) {
        prefs(context).edit().putInt(KEY_BREAK_MIN, minutes).apply()
    }

    fun active(context: Context): ActiveSession? {
        val raw = prefs(context).getString(KEY_ACTIVE, null) ?: return null
        return try {
            val o = JSONObject(raw)
            ActiveSession(
                startMs = o.getLong("start"),
                batteryStart = if (o.isNull("bstart")) null else o.getInt("bstart"),
                peakTempC = if (o.isNull("peak")) null else o.getDouble("peak").toFloat(),
                breakEveryMin = o.optInt("break", 45),
                lastBreakMs = o.optLong("lastbreak", o.getLong("start")),
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun saveActive(context: Context, session: ActiveSession?) {
        val editor = prefs(context).edit()
        if (session == null) {
            editor.remove(KEY_ACTIVE)
        } else {
            val o = JSONObject()
                .put("start", session.startMs)
                .put("bstart", session.batteryStart ?: JSONObject.NULL)
                .put("peak", session.peakTempC?.toDouble() ?: JSONObject.NULL)
                .put("break", session.breakEveryMin)
                .put("lastbreak", session.lastBreakMs)
            editor.putString(KEY_ACTIVE, o.toString())
        }
        editor.apply()
    }

    fun history(context: Context): List<PlaySession> {
        val raw = prefs(context).getString(KEY_HISTORY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PlaySession(
                    startMs = o.getLong("start"),
                    endMs = o.getLong("end"),
                    peakTempC = if (o.isNull("peak")) null else o.getDouble("peak").toFloat(),
                    batteryStart = if (o.isNull("bstart")) null else o.getInt("bstart"),
                    batteryEnd = if (o.isNull("bend")) null else o.getInt("bend"),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeHistory(context: Context, list: List<PlaySession>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject()
                    .put("start", s.startMs)
                    .put("end", s.endMs)
                    .put("peak", s.peakTempC?.toDouble() ?: JSONObject.NULL)
                    .put("bstart", s.batteryStart ?: JSONObject.NULL)
                    .put("bend", s.batteryEnd ?: JSONObject.NULL)
            )
        }
        prefs(context).edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun start(context: Context, batteryPercent: Int?, tempC: Float?) {
        val now = System.currentTimeMillis()
        saveActive(
            context,
            ActiveSession(now, batteryPercent, tempC, breakEveryMinutes(context), now),
        )
    }

    /** Ends the running session, stores it, and returns it. Returns null if none was running. */
    fun stop(context: Context, batteryPercent: Int?): PlaySession? {
        val act = active(context) ?: return null
        val session = PlaySession(
            startMs = act.startMs,
            endMs = System.currentTimeMillis(),
            peakTempC = act.peakTempC,
            batteryStart = act.batteryStart,
            batteryEnd = batteryPercent,
        )
        writeHistory(context, (listOf(session) + history(context)).take(MAX_HISTORY))
        saveActive(context, null)
        return session
    }

    /** Keeps the highest temperature of the running session up to date. */
    fun updatePeak(context: Context, tempC: Float?) {
        if (tempC == null) return
        val act = active(context) ?: return
        val peak = maxOf(tempC, act.peakTempC ?: tempC)
        if (peak != act.peakTempC) saveActive(context, act.copy(peakTempC = peak))
    }

    /** True once per break interval while a session runs. Asking again restarts the interval. */
    fun takeBreakReminder(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val act = active(context) ?: return false
        if (nowMs - act.lastBreakMs < act.breakEveryMin * 60_000L) return false
        saveActive(context, act.copy(lastBreakMs = nowMs))
        return true
    }
}
