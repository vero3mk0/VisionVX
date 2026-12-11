package com.visionvx.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.visionvx.app.data.PlayStyle
import com.visionvx.app.data.SensSlot
import com.visionvx.app.data.SensitivityEngine
import com.visionvx.app.data.SensitivityProfile
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.GhostButton
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.LabeledSlider
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted
import kotlin.math.roundToInt

/**
 * Starting-point sensitivity values by play style, adjusted for screen size. Values can
 * be edited, saved as named profiles, stepped back one version, and copied out by hand.
 */
@Composable
fun SensitivityScreen(store: VxStore) {
    val context = LocalContext.current
    val diagonal = remember { DeviceProfiler.read(context).diagonalInches }
    var style by remember { mutableStateOf(PlayStyle.BALANCED) }
    var values by remember { mutableStateOf(SensitivityEngine.recommend(diagonal, PlayStyle.BALANCED)) }
    var loadedId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }

    val labels = SensSlot.entries.associateWith { stringResource(it.labelRes) }
    val savedText = stringResource(R.string.sens_saved_ok)
    val noHistory = stringResource(R.string.sens_no_history)
    val restoredText = stringResource(R.string.sens_restored)
    val copiedText = stringResource(R.string.sens_copied)
    val loaded = store.profiles.firstOrNull { it.id == loadedId }

    ScreenFrame(title = stringResource(R.string.sens_title)) {
        NoteBox(stringResource(R.string.sens_disclaimer), highlight = true)

        SectionTitle(stringResource(R.string.sens_style_title))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayStyle.entries.forEach { option ->
                FilterChip(
                    selected = style == option,
                    onClick = {
                        style = option
                        values = SensitivityEngine.recommend(diagonal, option)
                        loadedId = null
                    },
                    label = { Text(stringResource(option.labelRes)) },
                )
            }
        }

        SectionTitle(stringResource(R.string.sens_values_title))
        GlowCard {
            SensSlot.entries.forEach { slot ->
                val current = values[slot.key] ?: 1
                LabeledSlider(
                    label = labels.getValue(slot),
                    value = current.toFloat(),
                    range = 1f..100f,
                    valueText = current.toString(),
                    onChange = { v -> values = values + (slot.key to v.roundToInt()) },
                )
            }
        }

        NeonButton(stringResource(R.string.sens_reset)) {
            values = SensitivityEngine.recommend(diagonal, style)
            loadedId = null
        }
        GhostButton(stringResource(R.string.sens_copy)) {
            val text = SensSlot.entries.joinToString("\n") { "${labels.getValue(it)}: ${values[it.key]}" }
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText("VISION VX", text))
            status = copiedText
        }
        NoteBox(stringResource(R.string.sens_copy_hint))

        SectionTitle(stringResource(R.string.sens_save_title))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.sens_profile_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        NeonButton(stringResource(R.string.sens_save), enabled = name.isNotBlank()) {
            store.upsertProfile(SensitivityProfile.create(name.trim(), style, values))
            name = ""
            status = savedText
        }
        if (loaded != null) {
            GhostButton(stringResource(R.string.sens_update)) {
                store.upsertProfile(loaded.withNewValues(values).copy(style = style.key))
                status = savedText
            }
        }

        SectionTitle(stringResource(R.string.sens_saved_profiles))
        if (store.profiles.isEmpty()) {
            NoteBox(stringResource(R.string.sens_empty))
        }
        store.profiles.forEach { profile ->
            GlowCard {
                Text(
                    profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    stringResource(PlayStyle.fromKey(profile.style).labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VxMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        style = PlayStyle.fromKey(profile.style)
                        values = profile.values
                        loadedId = profile.id
                    }) {
                        Text(stringResource(R.string.sens_load), color = Neon)
                    }
                    TextButton(onClick = {
                        val previous = profile.restorePrevious()
                        if (previous == null) {
                            status = noHistory
                        } else {
                            store.upsertProfile(previous)
                            if (loadedId == profile.id) values = previous.values
                            status = restoredText
                        }
                    }) {
                        Text(stringResource(R.string.sens_restore), color = Neon)
                    }
                    TextButton(onClick = {
                        store.deleteProfile(profile.id)
                        if (loadedId == profile.id) loadedId = null
                    }) {
                        Text(stringResource(R.string.sens_delete), color = VxMuted)
                    }
                }
            }
        }

        status?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Neon) }
    }
}
