package com.visionvx.app.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxBlack
import com.visionvx.app.ui.theme.VxCharcoalLight
import com.visionvx.app.ui.theme.VxMuted

/** A label with a neon-accented switch on the right. */
@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) Color.White else VxMuted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VxBlack,
                checkedTrackColor = Neon,
                uncheckedThumbColor = VxMuted,
                uncheckedTrackColor = VxCharcoalLight,
            ),
        )
    }
}
