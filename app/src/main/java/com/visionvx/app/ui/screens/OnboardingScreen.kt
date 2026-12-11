package com.visionvx.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.visionvx.app.R
import com.visionvx.app.data.DeviceInfo
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.GhostButton
import com.visionvx.app.ui.GlowCard
import com.visionvx.app.ui.InfoRow
import com.visionvx.app.ui.NeonButton
import com.visionvx.app.ui.VxLogo
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxMuted
import kotlinx.coroutines.delay

/**
 * First-run flow: animated logo, language choice, feature overview, permissions with
 * a plain explanation, device read, then finish. Each step is optional to skip except
 * the final "Get started".
 */
@Composable
fun OnboardingScreen(store: VxStore) {
    var step by rememberSaveable { mutableStateOf(0) }
    var device by remember { mutableStateOf<DeviceInfo?>(null) }
    val context = LocalContext.current
    val notificationAsk = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Optional permission: the app works without it. */ }
    val languageTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val unavailable = stringResource(R.string.device_unavailable)

    LaunchedEffect(step) {
        if (step == 0) {
            delay(1800)
            step = 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        VxLogo(pulse = step == 0)
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = Neon,
        )
        Text(
            stringResource(R.string.onb_tagline),
            color = VxMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))

        when (step) {
            0 -> Unit

            1 -> {
                Text(
                    stringResource(R.string.onb_choose_language),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                val isArabic = languageTag.startsWith("ar")
                if (!isArabic) {
                    NeonButton("English") { setAppLanguage("en") }
                    GhostButton("العربية") { setAppLanguage("ar") }
                } else {
                    GhostButton("English") { setAppLanguage("en") }
                    NeonButton("العربية") { setAppLanguage("ar") }
                }
                NeonButton(stringResource(R.string.onb_continue)) { step = 2 }
            }

            2 -> {
                Text(
                    stringResource(R.string.onb_features_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                GlowCard {
                    Text(
                        stringResource(R.string.onb_features_body),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                NeonButton(stringResource(R.string.onb_continue)) { step = 3 }
            }

            3 -> {
                Text(
                    stringResource(R.string.onb_permissions_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                GlowCard {
                    Text(
                        stringResource(R.string.onb_permissions_body),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                if (Build.VERSION.SDK_INT >= 33) {
                    GhostButton(stringResource(R.string.onb_allow_notifications)) {
                        notificationAsk.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                GhostButton(stringResource(R.string.onb_detect_button)) {
                    device = DeviceProfiler.read(context)
                }
                device?.let { d ->
                    GlowCard {
                        InfoRow(
                            stringResource(R.string.device_manufacturer_model),
                            "${d.manufacturer} ${d.model}",
                        )
                        InfoRow(stringResource(R.string.device_android), d.androidVersion)
                        InfoRow(
                            stringResource(R.string.device_ram),
                            d.ramTotalMb?.let { "$it MB" } ?: unavailable,
                        )
                        InfoRow(
                            stringResource(R.string.device_tier),
                            stringResource(tierNameRes(d.tier)),
                        )
                    }
                }
                NeonButton(stringResource(R.string.onb_continue)) { step = 4 }
            }

            else -> {
                Text(
                    stringResource(R.string.onb_get_started),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                NeonButton(stringResource(R.string.onb_get_started)) { store.completeOnboarding() }
            }
        }
    }
}

private fun setAppLanguage(tag: String) {
    // Changing the per-app locale recreates the activity; the step is kept by rememberSaveable.
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
}
