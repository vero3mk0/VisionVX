# VISION VX — Android companion for PUBG Mobile

A Kotlin + Jetpack Compose Android app with Arabic (RTL) and English (LTR) support.

## Open and run

1. Open the `VisionVX` folder in **Android Studio (Ladybug or newer)**.
2. Let Gradle sync. Android Studio creates the Gradle wrapper for you if it is missing.
3. Run on an Android phone with API 26 or newer.

Requirements: JDK 17, Android SDK 35, minimum SDK 26.

## Build the APK on GitHub (no computer needed)

The repository includes `.github/workflows/build-apk.yml`. On every push to `main` (or a manual run from the **Actions** tab), GitHub builds `app-debug.apk` and publishes it on the **Releases** page under a tag named `build-<run number>`. Open the newest release on your phone and download `app-debug.apk`. Android will ask you to allow installing from this source the first time.

The debug APK is meant for testing. Signing a release build is a separate step.

## What is in the project

| Area | Files |
|---|---|
| Onboarding, language switch, permission explanations, device read | `ui/screens/OnboardingScreen.kt`, `data/DeviceProfiler.kt` |
| Smart Sensitivity: 9 slots, 3 play styles, saved profiles, one-step restore | `data/SensitivityEngine.kt`, `ui/screens/SensitivityScreen.kt` |
| iPad view guidance and wide-screen previews | `ui/screens/GraphicsScreen.kt` (`IpadScreen`) |
| Graphics and FPS guidance | `ui/screens/GraphicsScreen.kt` |
| Performance Center with confirm-first guidance | `ui/screens/PerformanceScreen.kt` |
| Floating overlay with left/right sliding panels | `overlay/OverlayService.kt`, `ui/screens/OverlayScreen.kt` |
| Crosshair studio (dot, circle, plus, X) | `crosshair/CrosshairRenderer.kt`, `ui/screens/CrosshairScreen.kt` |
| Sound radar training mode | `audio/DemoAudio.kt`, `ui/screens/SoundRadarScreen.kt` |
| Voice, Do Not Disturb, notification settings | `ui/screens/VoiceScreen.kt` |
| Settings, theme, backup, restore, reset | `ui/screens/SettingsScreen.kt`, `data/VxStore.kt` |
| Navigation: 5-tab bottom bar; other screens from feature cards | `ui/AppRoot.kt`, `ui/Routes.kt` |

Arabic strings are in `res/values-ar/strings.xml`. Every key exists in both languages.

## Permissions

- `SYSTEM_ALERT_WINDOW`: only used when the user turns on the floating overlay or crosshair.
- `POST_NOTIFICATIONS`: optional, used for the overlay's status notification.
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`: keeps the overlay running.

The app does **not** request the microphone, storage, accessibility, or screen capture.

## Limits and honest notes

- **Sensitivity values** are starting points on a 0–100 scale, adjusted for screen size. They are not guaranteed to match your game's sliders. Check your game's range.
- **Device tier** is based on total RAM only. Android exposes no reliable public "device class".
- **Processor name** is shown where Android exposes it (API 31+). Otherwise it shows the hardware string.
- **Temperature** is the battery temperature from the system battery broadcast. It is not a CPU/GPU reading.
- **Sound radar** is a training mode only. It plays generated cues and spoken labels. It never listens to the microphone or game audio and never reports detected sounds. The "rear" tone is a training convention, not how the game sounds.
- **Overlay side panels** slide out from the side the floating button sits on (set by dragging the button). Android and some games can hide overlays while PUBG Mobile runs; the in-app tabs are the fallback.
- **Do Not Disturb gaming mode** silences VISION VX cues. It does not block other apps' notifications.
- **Custom notification sounds** are not implemented. Notification sounds follow the system channel settings.
- **Backup** copies settings as JSON to the clipboard. Paste it back to restore.
- **Performance optimization** only opens Android's battery settings after confirmation. It does not stop apps or change system settings.

## Verification status

- The Kotlin, XML, and Gradle files were written and checked for bracket balance and for every `R.string` reference (all resolve in English and Arabic).
- **The project has not been compiled or run on a device.** It was written without an Android SDK in the environment. Expect to fix a few compiler messages on first build.
- Arabic text was written by hand and should be checked by a native speaker.
- No PUBG Mobile files, memory, network traffic, or input are touched. There is no anti-cheat bypass, aim assistance, or gameplay automation.

## Not affiliated

VISION VX is an independent companion app. It is not made by or affiliated with PUBG Corporation.
