# HapticTile (`vibration-quicktile`)

A lightweight Android Quick Settings Tile app to toggle system **Vibration & Haptics** on or off directly from the Quick Settings shade — just like Wi-Fi or Bluetooth.

## Features

- **Quick Settings Tile** (`TileService`) with live state synchronization (`ContentObserver`), distinct On/Off icons, localized German & English labels, and subtle confirmation haptics when re-enabled.
- **One-tap Tile installation** on Android 13+ (`StatusBarManager.requestAddTileService`), plus long-press support on the tile to open settings.
- **Multi-tier backend** for maximum device compatibility:
  1. **Direct `Settings.System`** — writes `vibrate_on` directly when permitted by the ROM (`WRITE_SETTINGS` / `WRITE_SECURE_SETTINGS`).
  2. **Shizuku (`UserService` via AIDL)** — uses modern `Shizuku.bindUserService()` (Android 14–17 compatible, verified on Google Pixel 9a) to toggle the master `vibrate_on` switch with shell privileges.
  3. **Root (`su`)** — automatic fallback on rooted devices.
  4. **Touch-Haptics-only mode (`haptic_feedback_enabled`)** — works on standard unrooted Android devices without Shizuku or ADB using only Android's *Modify system settings* (`WRITE_SETTINGS`) permission.
- **Minimal Material 3 (Dynamic Color) companion screen** to test the toggle, inspect active backends, and grant permissions.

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
nix develop -c ./gradlew assembleDebug testDebugUnitTest
```

### With Android Studio
Open the repository root in Android Studio and let Gradle sync. Ensure Android SDK Platform `37.2` is configured (uses Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00, and JDK 25 Daemon toolchain).

### Install on a connected device
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## License

[MIT](LICENSE)
