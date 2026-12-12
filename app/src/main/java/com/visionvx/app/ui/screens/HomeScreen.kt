package com.visionvx.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.visionvx.app.R
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.SessionStore
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.FeatureTile
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.OnResume
import com.visionvx.app.ui.QuickTile
import com.visionvx.app.ui.Routes
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted

@Composable
fun HomeScreen(store: VxStore, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val device = remember { DeviceProfiler.read(context) }
    var sessionRunning by remember { mutableStateOf(SessionStore.active(context) != null) }
    OnResume { sessionRunning = SessionStore.active(context) != null }
    val on = stringResource(R.string.state_on)
    val off = stringResource(R.string.state_off)
    val running = stringResource(R.string.session_running)
    val idle = stringResource(R.string.session_idle)

    ScreenFrame(title = stringResource(R.string.home_title)) {
        Text(
            stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = VxMuted,
        )
        GlowCard(onClick = { onOpen(Routes.DEVICE) }) {
            Text(
                stringResource(R.string.home_device_card),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            Text(
                "${device.manufacturer} ${device.model}",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Text(
                "${stringResource(R.string.device_tier)}: ${stringResource(tierNameRes(device.tier))}",
                color = VxMuted,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuickTile(
                icon = Icons.Filled.Timer,
                label = stringResource(R.string.home_quick_session),
                modifier = Modifier.weight(1f),
                value = if (sessionRunning) running else idle,
            ) { onOpen(Routes.PERFORMANCE) }
            QuickTile(
                icon = Icons.Filled.Lightbulb,
                label = stringResource(R.string.home_quick_tips),
                modifier = Modifier.weight(1f),
            ) { onOpen(Routes.TIPS) }
        }
        FeatureTile(
            icon = Icons.Filled.Smartphone,
            title = stringResource(R.string.home_feature_device),
        ) { onOpen(Routes.DEVICE) }
        FeatureTile(
            icon = Icons.Filled.Tablet,
            title = stringResource(R.string.home_feature_ipad),
        ) { onOpen(Routes.IPAD) }
        FeatureTile(
            icon = Icons.Filled.Layers,
            title = stringResource(R.string.home_feature_overlay),
            subtitle = if (store.overlayEnabled) on else off,
        ) { onOpen(Routes.OVERLAY) }
        FeatureTile(
            icon = Icons.Filled.GpsFixed,
            title = stringResource(R.string.home_feature_crosshair),
            subtitle = if (store.crosshairOverlay) on else off,
        ) { onOpen(Routes.CROSSHAIR) }
        FeatureTile(
            icon = Icons.Filled.GraphicEq,
            title = stringResource(R.string.home_feature_sound),
            subtitle = stringResource(R.string.snd_experimental),
        ) { onOpen(Routes.SOUND) }
        FeatureTile(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.home_feature_voice),
        ) { onOpen(Routes.VOICE) }
        FeatureTile(
            icon = Icons.Filled.Lightbulb,
            title = stringResource(R.string.home_tile_tips),
            subtitle = stringResource(R.string.home_tile_tips_sub),
        ) { onOpen(Routes.TIPS) }
        NoteBox(stringResource(R.string.home_disclaimer))
    }
}

/** Maps the detected tier to its display label. */
internal fun tierNameRes(tier: com.visionvx.app.data.DeviceTier): Int = when (tier) {
    com.visionvx.app.data.DeviceTier.HIGH -> R.string.tier_high
    com.visionvx.app.data.DeviceTier.MID -> R.string.tier_mid
    com.visionvx.app.data.DeviceTier.ENTRY -> R.string.tier_entry
}
