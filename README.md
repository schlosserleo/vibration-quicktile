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

## Why Shizuku / ADB for the Global Switch?

Starting with modern Android (13+), the master *"Use vibration & haptics"* switch (`Settings.System.VIBRATE_ON`, key `vibrate_on`) is protected as a private system setting (`PRIVATE_SETTINGS`). Regular apps cannot write to it directly without elevated privileges:

- **With Shizuku (recommended for Pixel / Stock Android 13–16):** Start Shizuku (e.g. via Wireless Debugging) and authorize **HapticTile** in the app.
- **With one-time ADB grant (works on ROMs that allow `WRITE_SECURE_SETTINGS` for `vibrate_on`):**
  ```bash
  adb shell pm grant org.twinkspace.vibrationtile android.permission.WRITE_SECURE_SETTINGS
  ```
- **Without Shizuku or ADB:** Switch the mode in the app to **Touch Haptics only** (`haptic_feedback_enabled`) and grant *Modify system settings*.

## Building

### With Nix (Flakes)
```bash
nix develop -c ./gradlew assembleDebug testDebugUnitTest
```

### With Android Studio
Open the repository root in Android Studio and let Gradle sync. Ensure an Android SDK with API 35 is configured.

### Install on a connected device
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## License

[MIT](LICENSE)
