package com.visionvx.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.visionvx.app.R
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.theme.VxMuted

/** Short, general guidance for playing. It does not promise results. */
@Composable
fun TipsScreen(onBack: (() -> Unit)?) {
    ScreenFrame(title = stringResource(R.string.tips_title), onBack = onBack) {
        NoteBox(stringResource(R.string.tips_intro), highlight = true)
        TipCard(stringResource(R.string.tip_sens_t), stringResource(R.string.tip_sens_b))
        TipCard(stringResource(R.string.tip_graphics_t), stringResource(R.string.tip_graphics_b))
        TipCard(stringResource(R.string.tip_battery_t), stringResource(R.string.tip_battery_b))
        TipCard(stringResource(R.string.tip_heat_t), stringResource(R.string.tip_heat_b))
        TipCard(stringResource(R.string.tip_warmup_t), stringResource(R.string.tip_warmup_b))
        TipCard(stringResource(R.string.tip_overlay_t), stringResource(R.string.tip_overlay_b))
    }
}

@Composable
private fun TipCard(title: String, body: String) {
    GlowCard {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = VxMuted)
    }
}
