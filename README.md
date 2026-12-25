# HapticTile (`vibration-quicktile`)

A lightweight Android Quick Settings Tile app to toggle system **Vibration & Haptics** on or off directly from the Quick Settings shade — just like Wi-Fi or Bluetooth.

## Features

- **Quick Settings Tile** (`TileService`) with live state synchronization (`ContentObserver`), distinct On/Off icons, lock-screen support, localized German & English labels, and subtle confirmation haptics when re-enabled.
- **One-tap Tile installation** on Android 13+ (`StatusBarManager.requestAddTileService`), plus long-press support on the tile to open settings.
- **Multi-tier backend** for maximum device compatibility:
  1. **Direct `Settings.System`** — toggles `vibrate_on` directly via standard `WRITE_SETTINGS` on Google Pixel & AOSP Android 13+.
  2. **Shizuku (`UserService` via AIDL)** — uses modern `Shizuku.bindUserService()` (Android 14–17 compatible) for stricter OEM ROMs.
  3. **Root (`su`)** — automatic fallback on rooted devices.
  4. **Touch-Haptics-only mode (`haptic_feedback_enabled`)** — works on standard unrooted Android devices without Shizuku or ADB.
- **Minimal Material 3 (Dynamic Color) companion screen** — zero ads, zero telemetry, zero internet permission.

## Installation

### Obtainium (recommended for automatic updates)

- **One-click import (GitHub Releases):**
  [Install via Obtainium (GitHub)](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fapp%2F%257B%2522id%2522%253A%2522org.twinkspace.vibrationtile%2522%252C%2522url%2522%253A%2522https%253A%252F%252Fgithub.com%252Fschlosserleo%252Fvibration-quicktile%2522%252C%2522author%2522%253A%2522schlosserleo%2522%252C%2522name%2522%253A%2522HapticTile%2522%252C%2522additionalSettings%2522%253A%2522%257B%255C%2522apkFilterRegEx%255C%2522%253A%255C%2522HapticTile-v.%252A%255C%255C%255C%255C.apk%255C%2522%252C%255C%2522includePrereleases%255C%2522%253Afalse%252C%255C%2522fallbackToOlderReleases%255C%2522%253Atrue%252C%255C%2522verifyLatestTag%255C%2522%253Afalse%252C%255C%2522sortMethodChoice%255C%2522%253A%255C%2522date%255C%2522%257D%2522%257D)
- **One-click import (Forgejo Releases):**
  [Install via Obtainium (Forgejo)](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fapp%2F%257B%2522id%2522%253A%2522org.twinkspace.vibrationtile%2522%252C%2522url%2522%253A%2522https%253A%252F%252Fgit.twinkspace.org%252FLeo%252Fvibration-quicktile%2522%252C%2522author%2522%253A%2522Leo%2522%252C%2522name%2522%253A%2522HapticTile%2522%252C%2522overrideSource%2522%253A%2522Forgejo%2522%252C%2522additionalSettings%2522%253A%2522%257B%255C%2522apkFilterRegEx%255C%2522%253A%255C%2522HapticTile-v.%252A%255C%255C%255C%255C.apk%255C%2522%252C%255C%2522includePrereleases%255C%2522%253Afalse%252C%255C%2522fallbackToOlderReleases%255C%2522%253Atrue%252C%255C%2522verifyLatestTag%255C%2522%253Afalse%252C%255C%2522sortMethodChoice%255C%2522%253A%255C%2522date%255C%2522%257D%2522%257D)
- **Manual Obtainium setup:** Add `https://github.com/schlosserleo/vibration-quicktile` (or `https://git.twinkspace.org/Leo/vibration-quicktile` with source **Forgejo**), or import [`distribution/obtainium-github.json`](distribution/obtainium-github.json) / [`distribution/obtainium-forgejo.json`](distribution/obtainium-forgejo.json).

### F-Droid

- **Self-hosted F-Droid repository (GitHub Pages):**
  Open https://schlosserleo.github.io/vibration-quicktile/ for the one-click F-Droid/Droid-ify/Neo Store import link, or add manually:
  - **Repository URL:** `https://schlosserleo.github.io/vibration-quicktile/fdroid/repo`
  - **SHA-256 Fingerprint:** `724C7B4D6F8EED052BD4429141AEECB48B298E2FBEB312D95237FD38CA34B3C9`
- **Official F-Droid repository:**
  Fastlane metadata (`fastlane/metadata/android/`), reproducible build flags (`dependenciesInfo` & `vcsInfo` disabled), and the ready-to-submit Reproducible Builds recipe (`distribution/fdroid/org.twinkspace.vibrationtile.yml`) are prepared — see [`distribution/fdroid/README.md`](distribution/fdroid/README.md).

### Direct APK Download

Download signed `HapticTile-vX.Y.Z.apk` (with `.sha256` checksum) from:
- **Forgejo Releases:** https://git.twinkspace.org/Leo/vibration-quicktile/releases
- **GitHub Releases:** https://github.com/schlosserleo/vibration-quicktile/releases

## Repositories

- **Primary (Forgejo):** https://git.twinkspace.org/Leo/vibration-quicktile
- **Mirror (GitHub):** https://github.com/schlosserleo/vibration-quicktile

## Permissions & Device Compatibility

- **Standard / Pixel & AOSP (no Shizuku, no ADB, no Root required):** On Google Pixel (verified on Pixel 9a / Android 17) and standard AOSP builds, granting Android's built-in **Modify system settings** (`WRITE_SETTINGS`) permission is sufficient to toggle the global `vibrate_on` switch directly!
- **Stricter OEM ROMs (automatic fallback):** If a vendor ROM blocks direct writes to `vibrate_on`, **HapticTile** automatically falls back to:
  1. **Shizuku** (authorize HapticTile inside the app)
  2. **One-time ADB grant:**
     ```bash
     adb shell pm grant org.twinkspace.vibrationtile android.permission.WRITE_SECURE_SETTINGS
     ```
  3. **Root (`su`)**, or switching to **Touch Haptics only** (`haptic_feedback_enabled`).

## Building

### With Nix (Flakes)
```bash
nix develop -c ./gradlew testDebugUnitTest lintDebug assembleDebug
```

### With Android Studio
Open the repository root in Android Studio and let Gradle sync. Ensure Android SDK Platform `37.2` is configured (uses Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00, and JDK 25 Daemon toolchain).

### Install on a connected device
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Cutting a Signed Release (Forgejo + GitHub + F-Droid Repo)

1. Generate your release keystores once (stored outside the git repository):
   ```bash
   nix develop -c ./scripts/generate-keystores.sh
   ```
2. Add the 4 signing secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) in **both** Forgejo and GitHub repository settings.
3. *(Optional, for your own F-Droid repository on GitHub Pages)* Also add the 4 `FDROID_KEYSTORE_*` secrets on GitHub and enable GitHub Pages on the `gh-pages` branch.
4. Bump `versionCode` / `versionName` in `app/build.gradle.kts`, add `fastlane/metadata/android/{en-US,de-DE}/changelogs/<versionCode>.txt`, tag and push:
   ```bash
   git tag v0.1.0 && git push origin v0.1.0
   ```
   Forgejo Actions and GitHub Actions automatically test, lint, sign, publish the APK + SHA-256 checksum, and update the F-Droid repository.

## License

[MIT](LICENSE)
