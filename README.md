# Minimalist Launcher

A free, minimalist Android launcher inspired by Niagara Launcher — built to get out of the way. 100% free, with no paid tier and no locked features.

The UI is strictly black, white, and gray. The home screen is transparent so your wallpaper shows through; only text, app icons, and media artwork sit on top.

## Features

- **Wallpaper-first home screen** — transparent background with subtle text shadows so the list stays readable on any wallpaper.
- **Vertical alphabetical app list** — inline app rows with optional notification previews.
- **Alphabet slider** — vertical A–Z bar on the right edge; touch and drag up/down to scrub straight to any letter.
- **Swipe-up search** — swipe up anywhere on the home screen to open search (except on the alphabet bar). Spring/slide/fade opening, smooth result crossfades, press feedback, auto-focus, and keyboard ready. Finds apps, contacts, and web results.
- **Monochrome app icons** — colored icons are converted to high-contrast black/white/gray at load time.
- **Music widget** — sits beside the clock widget: small album art on the top left, song title to its right with a smaller artist line underneath, and previous / play-pause / next controls along the bottom. Long titles and artist names slowly auto-scroll horizontally.
- **Custom notification shade + quick settings** — the launcher hides the normal status bar and puts a custom pull handle in its place at the top. Pull down from the handle/top bar or tap the bell to open the launcher's own notification shade with a spring slide, parallax home transition, and interactive drag-to-dismiss; pin and reorder quick tiles with animated toggles. Tiles toggle directly instead of opening Settings, showing a short hint when Android blocks a restricted toggle.
- **Customization** — home screen widgets, compact app list, pinned quick apps, grayscale accent shades, and more in Settings.
- **First-run onboarding** — guided setup for launcher role, permissions, and notification access.

## Rust native core

Heavy lifting is done in a small Rust library loaded through JNI (with Kotlin fallbacks if the library cannot load):

- Monochrome pixel conversion for app icons and album artwork
- Fuzzy search ranking for apps and contacts
- Alphabetical app sorting

Built for `arm64-v8a`, `armeabi-v7a`, and `x86_64` by `scripts/build-rust.sh`. Gradle runs this automatically before `assembleDebug` via the `cargoBuild` task.

The Compose UI, launcher role, notification listener, and media session integration stay in Kotlin because they depend on Android framework APIs.

## Requirements

- Android 8.0 (API 26) or higher on device
- JDK 17
- Android SDK platform 34 and build-tools 34.0.0
- Android NDK 26.x (built and tested with `26.1.10909125`)
- Rust toolchain (stable) with Android targets:

```bash
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
```

## Building

```bash
export ANDROID_HOME=~/Android/Sdk
export ANDROID_NDK_HOME=~/Android/Sdk/ndk/26.1.10909125
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

Install on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Note: `gradlew` downloads Gradle 8.6 on first use if it is not already present under `~/.gradle/wrapper/dists`.

## Permissions

| Permission | Purpose |
|------------|---------|
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Read notifications for inline previews, media sessions, and the custom shade |
| `FOREGROUND_SERVICE` | Media controller background service |
| `READ_CONTACTS` | Contact search integration |
| `CALL_PHONE` | Direct dial from search results |
| `POST_NOTIFICATIONS` | Android 13+ notification permission |
| `WRITE_SETTINGS` | Persist brightness and toggle auto-rotate directly |
| `WRITE_SECURE_SETTINGS` | Optional (ADB grant): direct airplane mode, mobile data, battery saver, location, and best-effort Wi-Fi/Bluetooth toggles |
| `QUERY_ALL_PACKAGES` | List installed apps in the launcher |

### Optional ADB permission for direct quick tiles

Android restricts several system toggles to privileged apps. Grant the optional permission once to let the launcher attempt them directly (restart the app afterward):

```bash
adb shell pm grant com.minimalist.launcher android.permission.WRITE_SECURE_SETTINGS
```

Also grant **Do Not Disturb access** and **Modify system settings** in Settings → Permissions for DND/sound and auto-rotate/brightness toggles. Quick tiles never open Settings automatically on tap; if a toggle is blocked by the OS or OEM, they show a short hint instead. Some OEM builds (including several One UI versions) still restrict Wi-Fi, Bluetooth, airplane mode, or mobile data even with `WRITE_SECURE_SETTINGS`.

### Notification shade note

Samsung's system-wide One UI notification shade and status-bar pull-down gesture are controlled by SystemUI and cannot be disabled or replaced globally by a normal third-party APK. Inside Minimalist Launcher, the status bar is hidden while the launcher is in front and the custom top handle/top-bar pull and bell replace it: pull down from the custom handle/top bar or tap the bell to view notifications, dismiss/clear them, and use quick tiles. Because Android reserves the extreme top-edge system gesture, a swipe starting at the very edge of the display may still briefly reveal the system status bar (or open One UI's shade on some OEM builds). Replacing the system-wide shade everywhere requires a privileged/system app or custom ROM.

## Project structure

```
app/
└── src/main/
    ├── java/com/minimalist/launcher/
    │   ├── data/           # Models, repositories, Room database
    │   ├── media/          # Media widget controller and service
    │   ├── nativecore/     # JNI bridge to the Rust core
    │   ├── notification/   # Notification listener service
    │   ├── settings/       # Persisted launcher settings
    │   ├── system/         # Quick settings helpers
    │   ├── ui/             # Compose UI, theme, widgets, shade, onboarding
    │   └── MinimalistApplication.kt
    ├── res/
    └── AndroidManifest.xml
rust/
└── launcher-core/          # Rust crate: monochrome pixels, search ranking, sorting
scripts/
└── build-rust.sh           # Cross-compiles Rust core for Android ABIs
```

## Tech stack

- Kotlin + Jetpack Compose (Material 3)
- Rust + JNI (`jni` crate)
- Room for local storage
- Coil for image loading
- Coroutines / Flow / LiveData

## Status

Early preview / debug build. It compiles and packages cleanly, including all three native ABIs. Runtime device testing is still in progress.

## AI disclosure

This project was developed with the help of AI coding assistants for implementation, refactoring, and build fixes. The architecture, feature direction, and review decisions were directed by the project author.

## Credits

Inspired by Niagara Launcher's minimalist, one-handed design philosophy. Not affiliated with or endorsed by Niagara Launcher.

## License

MIT License — free for personal and commercial use.
