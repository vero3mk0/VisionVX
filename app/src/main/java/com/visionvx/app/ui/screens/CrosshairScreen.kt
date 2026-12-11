package com.visionvx.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.visionvx.app.R
import com.visionvx.app.crosshair.CrosshairRenderer
import com.visionvx.app.crosshair.CrosshairStyle
import com.visionvx.app.data.VxStore
import com.visionvx.app.overlay.OverlayService
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.LabeledSlider
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.SwitchRow
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted
import kotlin.math.roundToInt

/** Colours offered in the studio, as ARGB values. */
private val CROSSHAIR_COLORS = listOf(
    0xFF39FF14.toInt(), // neon
    0xFFFFFFFF.toInt(), // white
    0xFFFF3B3B.toInt(), // red
    0xFF00E5FF.toInt(), // cyan
)

/**
 * Crosshair studio with a live preview. The optional on-screen guide is drawn by the
 * overlay service only where Android allows it. It never aims or reacts to the game.
 */
@Composable
fun CrosshairScreen(store: VxStore, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    val blocked = stringResource(R.string.overlay_blocked)
    val style = CrosshairStyle.fromKey(store.crosshairStyle)
    val styles = listOf(
        CrosshairStyle.DOT to R.string.xh_dot,
        CrosshairStyle.CIRCLE to R.string.xh_circle,
        CrosshairStyle.PLUS to R.string.xh_plus,
        CrosshairStyle.X to R.string.xh_x,
    )

    ScreenFrame(title = stringResource(R.string.xh_title), onBack = onBack) {
        NoteBox(stringResource(R.string.xh_disclaimer), highlight = true)

        SectionTitle(stringResource(R.string.xh_preview))
        GlowCard {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black),
            ) {
                drawIntoCanvas { canvas ->
                    CrosshairRenderer.draw(
                        kind = style,
                        canvas = canvas.nativeCanvas,
                        centerX = size.width / 2f,
                        centerY = size.height / 2f,
                        sizePx = store.crosshairSizeDp.dp.toPx(),
                        argb = store.crosshairColor,
                        alphaFraction = store.crosshairAlpha,
                    )
                }
            }
        }

        SectionTitle(stringResource(R.string.xh_shape))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            styles.forEach { (kind, labelRes) ->
                FilterChip(
                    selected = style == kind,
                    onClick = { store.setCrosshairStyle(kind.key) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }

        SectionTitle(stringResource(R.string.xh_color))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CROSSHAIR_COLORS.forEach { argb ->
                val selected = store.crosshairColor == argb
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) Color.White else VxMuted,
                            shape = CircleShape,
                        )
                        .clickable {
                            store.setCrosshairColor(argb)
                            applyOverlayState(context, store)
                        },
                )
            }
        }

        GlowCard {
            LabeledSlider(
                label = stringResource(R.string.xh_size),
                value = store.crosshairSizeDp.toFloat(),
                range = 8f..80f,
                valueText = "${store.crosshairSizeDp} dp",
                onChange = {
                    store.setCrosshairSizeDp(it.roundToInt())
                    applyOverlayState(context, store)
                },
            )
            LabeledSlider(
                label = stringResource(R.string.xh_opacity),
                value = store.crosshairAlpha,
                range = 0.2f..1f,
                valueText = "${(store.crosshairAlpha * 100).roundToInt()}%",
                onChange = {
                    store.setCrosshairAlpha(it)
                    applyOverlayState(context, store)
                },
            )
        }

        GlowCard {
            SwitchRow(stringResource(R.string.xh_enable_overlay), store.crosshairOverlay) { on ->
                if (on && !OverlayService.canDraw(context)) {
                    message = blocked
                } else {
                    message = null
                    store.setCrosshairOverlay(on)
                    applyOverlayState(context, store)
                }
            }
            Text(
                stringResource(R.string.xh_overlay_note),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
        }
        message?.let { NoteBox(it, highlight = true) }
    }
}
