package com.visionvx.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.visionvx.app.R
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.InfoRow
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted

@Composable
fun DeviceScreen(onBack: (() -> Unit)?) {
    val context = LocalContext.current
    var device by remember { mutableStateOf(DeviceProfiler.read(context)) }
    val unavailable = stringResource(R.string.device_unavailable)
    val yes = stringResource(R.string.state_yes)
    val no = stringResource(R.string.state_no)

    ScreenFrame(title = stringResource(R.string.device_title), onBack = onBack) {
        GlowCard {
            Text(
                stringResource(R.string.device_profile_title),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            Text(
                stringResource(tierNameRes(device.tier)),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Text(
                stringResource(R.string.device_profile_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
        }
        GlowCard {
            InfoRow(
                stringResource(R.string.device_manufacturer_model),
                "${device.manufacturer} ${device.model}",
            )
            InfoRow(stringResource(R.string.device_android), device.androidVersion)
            InfoRow(
                stringResource(R.string.device_ram),
                device.ramTotalMb?.let { "$it MB" } ?: unavailable,
            )
            InfoRow(
                stringResource(R.string.device_cpu),
                device.cpuName?.let { "$it · ${device.cpuCores} cores" } ?: "${device.cpuCores} cores",
            )
            InfoRow(
                stringResource(R.string.device_display),
                "${device.widthPx} × ${device.heightPx}" +
                    (device.diagonalInches?.let { " · %.1f in".format(it) } ?: ""),
            )
            InfoRow(
                stringResource(R.string.device_refresh),
                device.refreshHz?.let { "%.0f Hz".format(it) } ?: unavailable,
            )
            InfoRow(stringResource(R.string.sens_gyro), if (device.hasGyroscope) yes else no)
            InfoRow(
                stringResource(R.string.device_battery),
                device.batteryPercent?.let { "$it%" } ?: unavailable,
            )
            InfoRow(
                stringResource(R.string.device_temperature),
                device.batteryTempC?.let { "%.1f °C".format(it) } ?: unavailable,
            )
        }
        NoteBox(
            "${stringResource(R.string.device_sensors)} (${device.sensorNames.size}): " +
                device.sensorNames.joinToString(", ").ifEmpty { unavailable }
        )
        NeonButton(stringResource(R.string.device_reread)) {
            device = DeviceProfiler.read(context)
        }
    }
}
