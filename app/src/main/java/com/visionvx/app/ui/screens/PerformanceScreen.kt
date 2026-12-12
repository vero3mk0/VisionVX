package com.visionvx.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.visionvx.app.R
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.MemorySnapshot
import com.visionvx.app.data.PlaySession
import com.visionvx.app.data.SessionStore
import com.visionvx.app.session.SessionController
import com.visionvx.app.ui.GhostButton
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.InfoRow
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.OnResume
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxCharcoal
import com.visionvx.app.ui.theme.VxCharcoalLight
import com.visionvx.app.ui.theme.VxMuted
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

/**
 * Play session timer, game mode checklist, live memory, battery and temperature readings, and
 * safe guidance. The one-tap guide only opens an Android settings page after the user confirms.
 * It never stops apps or changes system settings itself.
 */
@Composable
fun PerformanceScreen() {
    val context = LocalContext.current
    var memory by remember { mutableStateOf<MemorySnapshot?>(DeviceProfiler.memory(context)) }
    var battery by remember { mutableStateOf(DeviceProfiler.batteryReading(context)) }
    var showConfirm by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(SessionStore.active(context)) }
    var history by remember { mutableStateOf(SessionStore.history(context)) }
    var breakMinutes by remember { mutableStateOf(SessionStore.breakEveryMinutes(context)) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val unavailable = stringResource(R.string.device_unavailable)
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    OnResume {
        active = SessionStore.active(context)
        history = SessionStore.history(context)
    }

    // Clock and session state update every second. Memory and battery update every 3 seconds.
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            now = System.currentTimeMillis()
            active = SessionStore.active(context)
            if (tick % 3 == 0) {
                memory = DeviceProfiler.memory(context)
                battery = DeviceProfiler.batteryReading(context)
                SessionStore.updatePeak(context, battery.second)
            }
            tick++
            delay(1000)
        }
    }

    val running = active != null
    LaunchedEffect(running) { history = SessionStore.history(context) }

    // Game-mode verdict uses only the battery level and temperature the system reports.
    val level = battery.first
    val temp = battery.second
    val verdictRes = when {
        temp != null && temp >= 42f -> R.string.gm_verdict_hot
        level != null && level < 20 -> R.string.gm_verdict_low
        else -> R.string.gm_verdict_ready
    }

    val current = active
    val elapsedMs = current?.let { now - it.startMs } ?: 0L

    ScreenFrame(title = stringResource(R.string.perf_title)) {
        SectionTitle(stringResource(R.string.session_title))
        GlowCard {
            Text(
                stringResource(if (running) R.string.session_running else R.string.session_idle),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            Text(
                formatDuration(elapsedMs.coerceAtLeast(0L)),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
            )
            if (current != null) {
                Text(
                    stringResource(R.string.session_peak, tempText(current.peakTempC, unavailable)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VxMuted,
                )
            }
            Text(
                stringResource(R.string.session_break_label),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SessionStore.BREAK_CHOICES.forEach { minutes ->
                    FilterChip(
                        selected = breakMinutes == minutes,
                        onClick = {
                            breakMinutes = minutes
                            SessionStore.setBreakEveryMinutes(context, minutes)
                        },
                        label = { Text(stringResource(R.string.session_minutes, minutes)) },
                    )
                }
            }
            if (current == null) {
                NeonButton(stringResource(R.string.session_start)) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    SessionController.start(context)
                    active = SessionStore.active(context)
                }
            } else {
                GhostButton(stringResource(R.string.session_stop)) {
                    SessionController.stop(context)
                    active = null
                }
            }
        }

        val last = history.firstOrNull()
        if (last != null) {
            SectionTitle(stringResource(R.string.session_report_title))
            GlowCard {
                Text(
                    stringResource(
                        R.string.session_report,
                        formatDuration(last.durationMs),
                        tempText(last.peakTempC, unavailable),
                        batteryUsed(last, unavailable),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                )
            }
            val peaks = history.mapNotNull { it.peakTempC }
            GlowCard {
                Text(
                    stringResource(
                        R.string.session_stats,
                        formatDuration(history.maxOf { it.durationMs }),
                        if (peaks.isEmpty()) unavailable else "%.1f °C".format(peaks.average()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon,
                )
            }
        }

        SectionTitle(stringResource(R.string.session_history_title))
        if (history.isEmpty()) {
            NoteBox(stringResource(R.string.session_history_empty))
        } else {
            GlowCard {
                history.forEach { s ->
                    Text(
                        "${formatTime(s.startMs)} · ${formatDuration(s.durationMs)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        stringResource(
                            R.string.session_item_detail,
                            tempText(s.peakTempC, unavailable),
                            percentText(s.batteryStart, unavailable),
                            percentText(s.batteryEnd, unavailable),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = VxMuted,
                    )
                }
            }
        }

        SectionTitle(stringResource(R.string.gm_title))
        GlowCard {
            Text(
                stringResource(R.string.gm_status),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            Text(
                stringResource(verdictRes),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }
        GlowCard {
            Text(
                stringResource(R.string.gm_checklist_title),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            Text(stringResource(R.string.gm_check_1), color = Color.White)
            Text(stringResource(R.string.gm_check_2), color = Color.White)
            Text(stringResource(R.string.gm_check_3), color = Color.White)
            Text(stringResource(R.string.gm_check_4), color = Color.White)
        }

        GlowCard {
            Text(
                stringResource(R.string.perf_ram),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            val mem = memory
            if (mem != null) {
                val used = (mem.totalMb - mem.availableMb).coerceAtLeast(0L)
                Text(
                    "${mem.availableMb} MB / ${mem.totalMb} MB",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                LinearProgressIndicator(
                    progress = { (used.toFloat() / mem.totalMb).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = Neon,
                    trackColor = VxCharcoalLight,
                )
                if (mem.lowMemory) {
                    NoteBox(stringResource(R.string.perf_low_memory), highlight = true)
                }
            } else {
                Text(unavailable, color = VxMuted)
            }
        }

        GlowCard {
            InfoRow(
                stringResource(R.string.perf_battery),
                level?.let { "$it%" } ?: unavailable,
            )
            InfoRow(
                stringResource(R.string.perf_temp),
                temp?.let { "%.1f °C".format(it) } ?: unavailable,
            )
        }

        SectionTitle(stringResource(R.string.perf_tips_title))
        NoteBox(stringResource(R.string.perf_tip_background))
        NoteBox(stringResource(R.string.perf_tip_heat))

        SectionTitle(stringResource(R.string.perf_guide_title))
        GlowCard {
            Text(stringResource(R.string.perf_step_battery), color = Color.White)
            Text(stringResource(R.string.perf_step_app), color = Color.White)
            Text(stringResource(R.string.perf_step_saver), color = Color.White)
        }
        NoteBox(stringResource(R.string.perf_no_promise))
        NeonButton(stringResource(R.string.perf_optimize)) { showConfirm = true }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = VxCharcoal,
            title = { Text(stringResource(R.string.perf_optimize), color = Color.White) },
            text = { Text(stringResource(R.string.perf_optimize_confirm), color = VxMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    openBatterySettings(context)
                }) {
                    Text(stringResource(R.string.confirm), color = Neon)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text(stringResource(R.string.cancel), color = VxMuted)
                }
            },
        )
    }
}

private fun openBatterySettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun tempText(value: Float?, unavailable: String): String =
    value?.let { "%.1f °C".format(it) } ?: unavailable

private fun percentText(value: Int?, unavailable: String): String =
    value?.let { "$it%" } ?: unavailable

private fun batteryUsed(session: PlaySession, unavailable: String): String {
    val start = session.batteryStart ?: return unavailable
    val end = session.batteryEnd ?: return unavailable
    return "${(start - end).coerceAtLeast(0)}%"
}

/** mm:ss, or h:mm:ss after one hour. */
private fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun formatTime(ms: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))
