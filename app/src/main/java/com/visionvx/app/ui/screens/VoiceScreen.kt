package com.visionvx.app.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.visionvx.app.R
import com.visionvx.app.audio.DemoAudio
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.GhostButton
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.LabeledSlider
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.NoteBox
import com.visionvx.app.ui.ScreenFrame
import com.visionvx.app.ui.SectionTitle
import com.visionvx.app.ui.SwitchRow
import com.visionvx.app.ui.localized
import com.visionvx.app.ui.theme.VxMuted
import kotlin.math.roundToInt

/**
 * Voice announcements, Do Not Disturb gaming mode, and notification controls. Announcements
 * only play sounds the user has turned on here.
 */
@Composable
fun VoiceScreen(store: VxStore, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val audio = remember { DemoAudio(context.applicationContext) }
    DisposableEffect(Unit) {
        onDispose { audio.shutdown() }
    }
    var status by remember { mutableStateOf<String?>(null) }
    val dndMessage = stringResource(R.string.voice_dnd_blocked)
    val cuesOffMessage = stringResource(R.string.voice_cues_off)
    val silentMessage = stringResource(R.string.voice_silent_blocked)

    ScreenFrame(title = stringResource(R.string.voice_title), onBack = onBack) {
        NoteBox(stringResource(R.string.voice_intro))

        SectionTitle(stringResource(R.string.voice_language))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = store.voiceLanguage == "en",
                onClick = { store.setVoiceLanguage("en") },
                label = { Text(stringResource(R.string.voice_lang_en)) },
            )
            FilterChip(
                selected = store.voiceLanguage == "ar",
                onClick = { store.setVoiceLanguage("ar") },
                label = { Text(stringResource(R.string.voice_lang_ar)) },
            )
        }

        GlowCard {
            SwitchRow(stringResource(R.string.snd_voice), store.soundVoiceCues) {
                store.setSoundVoiceCues(it)
            }
            LabeledSlider(
                label = stringResource(R.string.snd_volume),
                value = store.soundVolume,
                range = 0f..1f,
                valueText = "${(store.soundVolume * 100).roundToInt()}%",
                onChange = { store.setSoundVolume(it) },
            )
        }

        SectionTitle(stringResource(R.string.voice_dnd))
        GlowCard {
            SwitchRow(stringResource(R.string.voice_dnd), store.dndGaming) {
                store.setDndGaming(it)
            }
            Text(
                stringResource(R.string.voice_dnd_body),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
        }

        NeonButton(stringResource(R.string.voice_test)) {
            status = when {
                store.dndGaming -> dndMessage
                store.soundSilent -> silentMessage
                !store.soundVoiceCues -> cuesOffMessage
                else -> {
                    val lang = store.voiceLanguage
                    audio.speak(localized(context, lang, R.string.voice_test_line), lang)
                    null
                }
            }
        }

        SectionTitle(stringResource(R.string.voice_notifications))
        GlowCard {
            Text(
                stringResource(R.string.voice_notif_note),
                style = MaterialTheme.typography.bodyMedium,
                color = VxMuted,
            )
            GhostButton(stringResource(R.string.voice_notif_settings)) {
                openNotificationSettings(context)
            }
        }
        NoteBox(stringResource(R.string.voice_sound_note))

        status?.let { NoteBox(it, highlight = true) }
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
