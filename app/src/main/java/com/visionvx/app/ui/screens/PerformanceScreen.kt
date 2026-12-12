package com.visionvx.app.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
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
import com.visionvx.app.R
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.MemorySnapshot
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.InfoRow
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxCharcoal
import com.visionvx.app.ui.theme.VxCharcoalLight
import com.visionvx.app.ui.theme.VxMuted
import kotlinx.coroutines.delay

/**
 * Game mode, live memory, battery and temperature readings, plus safe guidance. The one-tap
 * guide only opens an Android settings page after the user confirms. It never stops apps or
 * changes system settings itself.
 */
@Composable
fun PerformanceScreen() {
    val context = LocalContext.current
    var memory by remember { mutableStateOf<MemorySnapshot?>(DeviceProfiler.memory(context)) }
    var battery by remember { mutableStateOf(DeviceProfiler.batteryReading(context)) }
    var showConfirm by remember { mutableStateOf(false) }
    val unavailable = stringResource(R.string.device_unavailable)

    LaunchedEffect(Unit) {
        while (true) {
            memory = DeviceProfiler.memory(context)
            battery = DeviceProfiler.batteryReading(context)
            delay(3000)
        }
    }

    // Game-mode verdict uses only the battery level and temperature the system reports.
    val level = battery.first
    val temp = battery.second
    val verdictRes = when {
        temp != null && temp >= 42f -> R.string.gm_verdict_hot
        level != null && level < 20 -> R.string.gm_verdict_low
        else -> R.string.gm_verdict_ready
    }

    ScreenFrame(title = stringResource(R.string.perf_title)) {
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
