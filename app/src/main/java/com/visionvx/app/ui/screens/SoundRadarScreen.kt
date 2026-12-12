package com.visionvx.app.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.visionvx.app.audio.DemoDirection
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
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted
import kotlin.math.roundToInt

private fun directionLabelRes(direction: DemoDirection): Int = when (direction) {
    DemoDirection.LEFT -> R.string.snd_guess_left
    DemoDirection.RIGHT -> R.string.snd_guess_right
    DemoDirection.FRONT -> R.string.snd_guess_front
    DemoDirection.REAR -> R.string.snd_guess_rear
}

/**
 * Experimental sound-direction TRAINING mode. It only plays generated cues. It never
 * listens to the microphone or game audio, and it never reports detected sounds.
 */
@Composable
fun SoundRadarScreen(store: VxStore, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val audio = remember { DemoAudio(context.applicationContext) }
    DisposableEffect(Unit) {
        onDispose { audio.shutdown() }
    }

    var target by remember { mutableStateOf<DemoDirection?>(null) }
    var answered by remember { mutableStateOf(true) }
    var lastGuess by remember { mutableStateOf<DemoDirection?>(null) }
    var score by remember { mutableStateOf(0) }
    var rounds by remember { mutableStateOf(0) }

    val labels = DemoDirection.entries.associateWith { stringResource(directionLabelRes(it)) }

    fun play(direction: DemoDirection) {
        if (store.soundSilent || store.dndGaming) return
        audio.playCue(direction, store.soundVolume, store.soundSharpTone)
        if (store.soundVoiceCues) {
            val lang = store.voiceLanguage
            val prefix = localized(context, lang, R.string.snd_spoken_prefix)
            val word = localized(context, lang, directionLabelRes(direction))
            audio.speak("$prefix $word", lang)
        }
    }

    ScreenFrame(title = stringResource(R.string.snd_title), onBack = onBack) {
        NoteBox(stringResource(R.string.snd_experimental), highlight = true)
        NoteBox(stringResource(R.string.snd_disclaimer))
        NoteBox(stringResource(R.string.snd_headphones))
        if (store.dndGaming) {
            NoteBox(stringResource(R.string.snd_dnd_active), highlight = true)
        }

        SectionTitle(stringResource(R.string.snd_demo_title))
        GlowCard {
            Text(
                stringResource(R.string.snd_sim_badge),
                style = MaterialTheme.typography.labelLarge,
                color = Neon,
            )
            Text(
                stringResource(R.string.snd_demo_prompt),
                style = MaterialTheme.typography.bodyLarge,
            )
            NeonButton(stringResource(R.string.snd_start_demo)) {
                val next = DemoDirection.entries.random()
                target = next
                answered = false
                lastGuess = null
                play(next)
            }
            val current = target
            GhostButton(stringResource(R.string.snd_replay), enabled = current != null) {
                current?.let { play(it) }
            }
            DemoDirection.entries.forEach { direction ->
                GhostButton(labels.getValue(direction), enabled = current != null && !answered) {
                    answered = true
                    rounds += 1
                    lastGuess = direction
                    if (direction == current) score += 1
                }
            }
            if (answered && current != null) {
                val guess = lastGuess
                val text = if (guess == current) {
                    stringResource(R.string.snd_correct)
                } else {
                    stringResource(R.string.snd_answer_was, labels.getValue(current))
                }
                Text(text, style = MaterialTheme.typography.bodyLarge, color = Neon)
            }
            Text(
                stringResource(R.string.snd_score, score, rounds),
                style = MaterialTheme.typography.labelLarge,
                color = VxMuted,
            )
        }
        NoteBox(stringResource(R.string.snd_tone_note))

        SectionTitle(stringResource(R.string.snd_settings_title))
        GlowCard {
            SwitchRow(stringResource(R.string.snd_silent), store.soundSilent) {
                store.setSoundSilent(it)
            }
            SwitchRow(stringResource(R.string.snd_voice), store.soundVoiceCues) {
                store.setSoundVoiceCues(it)
            }
            SwitchRow(stringResource(R.string.snd_tone_sharp), store.soundSharpTone) {
                store.setSoundSharpTone(it)
            }
            LabeledSlider(
                label = stringResource(R.string.snd_volume),
                value = store.soundVolume,
                range = 0f..1f,
                valueText = "${(store.soundVolume * 100).roundToInt()}%",
                onChange = { store.setSoundVolume(it) },
            )
        }
    }
}
