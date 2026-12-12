package com.visionvx.app.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.core.os.LocaleListCompat
import com.visionvx.app.R
import com.visionvx.app.data.VxStore
import com.visionvx.app.overlay.OverlayService
import com.visionvx.app.ui.FeatureTile
import com.visionvx.app.ui.GhostButton
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.Routes
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted

/**
 * Language, theme, shortcuts to each feature's controls, backup and restore, and reset.
 * Backups are plain JSON text that the user copies and pastes themselves.
 */
@Composable
fun SettingsScreen(store: VxStore, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    var message by remember { mutableStateOf<String?>(null) }
    var importText by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    val languageTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val isArabic = languageTag.startsWith("ar")
    val copiedText = stringResource(R.string.settings_copied)
    val restoredText = stringResource(R.string.settings_restore_done)
    val failedText = stringResource(R.string.settings_restore_failed)

    ScreenFrame(title = stringResource(R.string.settings_title)) {
        SectionTitle(stringResource(R.string.settings_language))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isArabic,
                onClick = { setAppLanguage("en") },
                label = { Text("English") },
            )
            FilterChip(
                selected = isArabic,
                onClick = { setAppLanguage("ar") },
                label = { Text("العربية") },
            )
        }
        NoteBox(stringResource(R.string.settings_language_hint))

        SectionTitle(stringResource(R.string.settings_theme))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !store.charcoalTheme,
                onClick = { store.setCharcoalTheme(false) },
                label = { Text(stringResource(R.string.settings_theme_black)) },
            )
            FilterChip(
                selected = store.charcoalTheme,
                onClick = { store.setCharcoalTheme(true) },
                label = { Text(stringResource(R.string.settings_theme_charcoal)) },
            )
        }

        SectionTitle(stringResource(R.string.settings_features))
        FeatureTile(
            icon = Icons.Filled.Layers,
            title = stringResource(R.string.settings_overlay),
            subtitle = if (store.overlayEnabled) stringResource(R.string.state_on)
            else stringResource(R.string.state_off),
        ) { onOpen(Routes.OVERLAY) }
        FeatureTile(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.settings_notifications),
        ) { onOpen(Routes.VOICE) }
        FeatureTile(
            icon = Icons.Filled.GpsFixed,
            title = stringResource(R.string.settings_crosshair),
        ) { onOpen(Routes.CROSSHAIR) }
        FeatureTile(
            icon = Icons.Filled.GraphicEq,
            title = stringResource(R.string.settings_sound),
        ) { onOpen(Routes.SOUND) }
        FeatureTile(
            icon = Icons.Filled.Tune,
            title = stringResource(R.string.settings_profiles),
            subtitle = store.profiles.size.toString(),
        ) { onOpen(Routes.SENSITIVITY) }

        SectionTitle(stringResource(R.string.settings_backup_title))
        GhostButton(stringResource(R.string.settings_backup)) {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText("VISION VX backup", store.exportJson()))
            message = copiedText
        }
        NoteBox(stringResource(R.string.settings_export_hint))
        OutlinedTextField(
            value = importText,
            onValueChange = { importText = it },
            label = { Text(stringResource(R.string.settings_restore_hint)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        NeonButton(stringResource(R.string.settings_restore)) {
            if (store.importJson(importText)) {
                message = restoredText
                activity?.recreate()
            } else {
                message = failedText
            }
        }

        SectionTitle(stringResource(R.string.settings_reset_title))
        GhostButton(stringResource(R.string.settings_reset)) { confirmReset = true }

        SectionTitle(stringResource(R.string.settings_about))
        GlowCard {
            Text("VISION VX", style = MaterialTheme.typography.titleLarge, color = Neon)
            Text(
                stringResource(R.string.settings_version, "1.0.0"),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
            Text(
                stringResource(R.string.settings_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
            )
        }

        message?.let { NoteBox(it, highlight = true) }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = com.visionvx.app.ui.theme.VxCharcoal,
            title = { Text(stringResource(R.string.settings_reset), color = Color.White) },
            text = { Text(stringResource(R.string.settings_reset_confirm), color = VxMuted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    OverlayService.stop(context)
                    store.resetAll()
                    activity?.recreate()
                }) {
                    Text(stringResource(R.string.confirm), color = Neon)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.cancel), color = VxMuted)
                }
            },
        )
    }
}

private fun setAppLanguage(tag: String) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
}
