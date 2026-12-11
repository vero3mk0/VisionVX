package com.visionvx.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.visionvx.app.R
import com.visionvx.app.data.DeviceInfo
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.DeviceTier
import com.visionvx.app.ui.FeatureTile
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.InfoRow
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.Routes
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxCharcoalLight
import com.visionvx.app.ui.theme.VxMuted

/** Graphics and FPS guidance. Only points at options the game itself shows. */
@Composable
fun GraphicsScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val device: DeviceInfo = remember { DeviceProfiler.read(context) }
    val presetText = stringResource(
        when (device.tier) {
            DeviceTier.HIGH -> R.string.gfx_preset_high
            DeviceTier.MID -> R.string.gfx_preset_mid
            DeviceTier.ENTRY -> R.string.gfx_preset_entry
        }
    )
    val unavailable = stringResource(R.string.device_unavailable)

    ScreenFrame(title = stringResource(R.string.gfx_title)) {
        NoteBox(stringResource(R.string.gfx_disclaimer), highlight = true)
        NoteBox(stringResource(R.string.gfx_compat_warning))
        if (device.tier == DeviceTier.ENTRY) {
            NoteBox(stringResource(R.string.gfx_warning_entry), highlight = true)
        }

        SectionTitle(stringResource(R.string.gfx_recommended))
        GlowCard {
            Text(
                stringResource(tierNameRes(device.tier)),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Text(presetText, style = MaterialTheme.typography.bodyMedium, color = VxMuted)
        }

        SectionTitle(stringResource(R.string.gfx_fps_title))
        GlowCard {
            Text(
                stringResource(R.string.gfx_fps_note),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
            )
            InfoRow(
                stringResource(R.string.device_refresh),
                device.refreshHz?.let { "%.0f Hz".format(it) } ?: unavailable,
            )
        }

        SectionTitle(stringResource(R.string.gfx_battery_title))
        NoteBox(stringResource(R.string.gfx_battery_tip))

        SectionTitle(stringResource(R.string.gfx_smooth_title))
        NoteBox(stringResource(R.string.gfx_smooth_tip))

        FeatureTile(
            icon = Icons.Filled.Tablet,
            title = stringResource(R.string.home_feature_ipad),
            subtitle = stringResource(R.string.ipad_title),
        ) { onOpen(Routes.IPAD) }
    }
}

/**
 * Wide-screen preview and guidance. It does not add a true iPad perspective to a phone
 * game; the previews only show proportions.
 */
@Composable
fun IpadScreen(onBack: (() -> Unit)?) {
    ScreenFrame(title = stringResource(R.string.ipad_title), onBack = onBack) {
        NoteBox(stringResource(R.string.ipad_body), highlight = true)

        SectionTitle(stringResource(R.string.ipad_preview_title))
        GlowCard {
            Text(
                "${stringResource(R.string.ipad_preview_wide)} · 4:3",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VxCharcoalLight)
                    .border(1.dp, Neon, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("4:3", color = Neon, style = MaterialTheme.typography.titleMedium)
            }
        }
        GlowCard {
            Text(
                "${stringResource(R.string.ipad_preview_phone)} · 19.5:9",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .aspectRatio(9f / 19.5f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VxCharcoalLight)
                    .border(1.dp, Neon, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("19.5:9", color = Neon, style = MaterialTheme.typography.labelLarge)
            }
        }

        NoteBox(stringResource(R.string.ipad_ratio))
        NoteBox(stringResource(R.string.ipad_compat))

        SectionTitle(stringResource(R.string.ipad_steps_title))
        NoteBox(stringResource(R.string.ipad_instructions))
    }
}
