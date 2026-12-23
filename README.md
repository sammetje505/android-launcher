# Minimalist Launcher

A free, minimalist Android launcher inspired by Niagara Launcher — built to get out of the way. 100% free, with no paid tier and no locked features.

The UI is strictly black, white, and gray. The home screen is transparent so your wallpaper shows through; only text, app icons, and media artwork sit on top.

## Features

- **Wallpaper-first home screen** — transparent background with subtle text shadows so the list stays readable on any wallpaper.
- **Vertical alphabetical app list** — inline app rows with optional notification previews.
- **Alphabet slider** — vertical A–Z bar on the right edge; touch and drag up/down to scrub straight to any letter.
- **Swipe-up search** — swipe up anywhere on the home screen to open search (except on the alphabet bar). Finds apps, contacts, and web results, with auto-focus and the keyboard ready.
- **Monochrome app icons** — colored icons are converted to high-contrast black/white/gray at load time.
- **Music widget** — sits beside the clock widget: small album art on the top left, song title to its right with a smaller artist line underneath, and previous / play-pause / next controls along the bottom. Long titles and artist names slowly auto-scroll horizontally.
- **Notification shade + quick settings** — swipe down from the top strip or tap the bell; pin and reorder quick tiles.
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
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Read notifications for inline previews and media sessions |
| `FOREGROUND_SERVICE` | Media controller background service |
| `READ_CONTACTS` | Contact search integration |
| `CALL_PHONE` | Direct dial from search results |
| `POST_NOTIFICATIONS` | Android 13+ notification permission |
| `WRITE_SETTINGS` / `WRITE_SECURE_SETTINGS` | Quick settings tiles (if granted) |
| `QUERY_ALL_PACKAGES` | List installed apps in the launcher |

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
