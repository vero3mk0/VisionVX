package com.visionvx.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.visionvx.app.R
import com.visionvx.app.data.GameWatch
import com.visionvx.app.data.VxStore
import com.visionvx.app.overlay.OverlayService
import com.visionvx.app.ui.GhostButton
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.LabeledSlider
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.OnResume
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.SwitchRow
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted
import kotlin.math.roundToInt

/**
 * Starts, refreshes, or stops the overlay service to match the saved preferences.
 * The service also runs when auto-open for a game is on, so it can watch for that game.
 */
internal fun applyOverlayState(context: Context, store: VxStore) {
    val gameWatch = GameWatch.autoStart(context) && GameWatch.hasUsageAccess(context)
    if (store.overlayEnabled || store.crosshairOverlay || gameWatch) {
        OverlayService.start(context)
    } else {
        OverlayService.stop(context)
    }
}

private fun openOverlayPermission(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openUsageAccess(context: Context) {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/**
 * Optional floating button and side panel. The permission is requested only here, and
 * only when the user turns the overlay on.
 */
@Composable
fun OverlayScreen(store: VxStore, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(OverlayService.canDraw(context)) }
    OnResume { granted = OverlayService.canDraw(context) }
    var usageGranted by remember { mutableStateOf(GameWatch.hasUsageAccess(context)) }
    OnResume { usageGranted = GameWatch.hasUsageAccess(context) }
    var autoGame by remember { mutableStateOf(GameWatch.autoStart(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    val blocked = stringResource(R.string.overlay_blocked)
    val usageNeeded = stringResource(R.string.game_usage_needed)
    val side = if (store.overlayOnLeft) stringResource(R.string.overlay_side_left)
    else stringResource(R.string.overlay_side_right)

    ScreenFrame(title = stringResource(R.string.overlay_title), onBack = onBack) {
        NoteBox(stringResource(R.string.overlay_experimental), highlight = true)
        NoteBox(stringResource(R.string.overlay_permission_body))

        GlowCard {
            Text(
                stringResource(if (granted) R.string.overlay_granted else R.string.overlay_not_granted),
                style = MaterialTheme.typography.titleMedium,
                color = if (granted) Neon else VxMuted,
            )
            if (!granted) {
                GhostButton(stringResource(R.string.overlay_grant)) {
                    openOverlayPermission(context)
                }
            }
        }

        GlowCard {
            SwitchRow(stringResource(R.string.overlay_enable), store.overlayEnabled) { on ->
                if (on && !granted) {
                    message = blocked
                } else {
                    message = null
                    store.setOverlayEnabled(on)
                    applyOverlayState(context, store)
                }
            }
            LabeledSlider(
                label = stringResource(R.string.overlay_size),
                value = store.overlayButtonDp.toFloat(),
                range = 32f..72f,
                valueText = "${store.overlayButtonDp} dp",
                onChange = {
                    store.setOverlayButtonDp(it.roundToInt())
                    applyOverlayState(context, store)
                },
            )
            LabeledSlider(
                label = stringResource(R.string.overlay_opacity),
                value = store.overlayAlpha,
                range = 0.3f..1f,
                valueText = "${(store.overlayAlpha * 100).roundToInt()}%",
                onChange = {
                    store.setOverlayAlpha(it)
                    applyOverlayState(context, store)
                },
            )
        }

        SectionTitle(stringResource(R.string.overlay_position))
        GlowCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = store.overlayOnLeft,
                    onClick = {
                        store.setOverlayOnLeft(true)
                        applyOverlayState(context, store)
                    },
                    label = { Text(stringResource(R.string.overlay_side_left)) },
                )
                FilterChip(
                    selected = !store.overlayOnLeft,
                    onClick = {
                        store.setOverlayOnLeft(false)
                        applyOverlayState(context, store)
                    },
                    label = { Text(stringResource(R.string.overlay_side_right)) },
                )
            }
            LabeledSlider(
                label = stringResource(R.string.overlay_height),
                value = store.overlayYFraction,
                range = 0f..0.9f,
                valueText = "${(store.overlayYFraction * 100).roundToInt()}%",
                onChange = {
                    store.setOverlayYFraction(it)
                    applyOverlayState(context, store)
                },
            )
            Text(
                stringResource(R.string.overlay_panel_hint, side),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
        }

        SectionTitle(stringResource(R.string.game_title))
        GlowCard {
            Text(
                stringResource(R.string.game_pubg_global),
                style = MaterialTheme.typography.titleMedium,
                color = Neon,
            )
            Text(
                stringResource(if (usageGranted) R.string.game_usage_granted else R.string.game_usage_missing),
                style = MaterialTheme.typography.bodyMedium,
                color = if (usageGranted) Neon else VxMuted,
            )
            if (!usageGranted) {
                GhostButton(stringResource(R.string.game_usage_grant)) {
                    openUsageAccess(context)
                }
            }
            SwitchRow(stringResource(R.string.game_auto_switch), autoGame) { on ->
                if (on && !usageGranted) {
                    message = usageNeeded
                } else {
                    message = null
                    autoGame = on
                    GameWatch.setAutoStart(context, on)
                    applyOverlayState(context, store)
                }
            }
            NoteBox(stringResource(R.string.game_usage_note))
        }

        message?.let { NoteBox(it, highlight = true) }
        NoteBox(stringResource(R.string.overlay_pubg_note))
    }
}
