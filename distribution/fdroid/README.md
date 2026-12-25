# F-Droid Deployment Guide for HapticTile

This directory contains everything needed for both:
1. Submitting **HapticTile** to the **official F-Droid repository** (`fdroiddata`), and
2. Hosting your **own automated F-Droid repository** (on GitHub Pages or your own server).

---

## 1. Official F-Droid Repo Submission (`fdroiddata`)

Already prepared in this repository:
- **100 % FOSS dependencies only** (AndroidX, Kotlin Coroutines, Shizuku API/Provider under MIT — zero Google Play Services / proprietary blobs).
- **No proprietary APK metadata blocks**: `dependenciesInfo { includeInApk = false; includeInBundle = false }` and `vcsInfo { include = false }` are configured in `app/build.gradle.kts`.
- **Fastlane metadata** (title, short & full descriptions, changelogs, 512x512 icon) in `fastlane/metadata/android/{en-US,de-DE}/`.
- **Ready-to-submit recipe**: `distribution/fdroid/org.twinkspace.vibrationtile.yml`.

### Steps to submit to official F-Droid
1. Make sure `https://git.twinkspace.org/Leo/vibration-quicktile` is **public** and tag your first release (`git tag v0.1.0 && git push origin v0.1.0`).
2. *(Optional but recommended)* Add 1–2 screenshots of the app + Quick Settings tile into `fastlane/metadata/android/en-US/images/phoneScreenshots/`.
3. Fork https://gitlab.com/fdroid/fdroiddata on GitLab.
4. Copy `distribution/fdroid/org.twinkspace.vibrationtile.yml` to `metadata/org.twinkspace.vibrationtile.yml` in your `fdroiddata` fork.
   - If you want **F-Droid Reproducible Builds** (signed with your own release key!), uncomment `Binaries:` and set `AllowedAPKSigningKeys:` to your release certificate's lowercase SHA-256 fingerprint (no colons).
5. Open a Merge Request on `fdroid/fdroiddata` (F-Droid's GitLab CI runs `fdroid lint`, `fdroid build`, and `checkapk` automatically!).

---

## 2. Own F-Droid Repository (Automated via GitHub Pages or Local/VPS)

### Option A: Automated on GitHub Pages (zero server maintenance)
1. Generate your keystores with `./scripts/generate-keystores.sh` (outside the git repo!).
2. Add the 4 `ANDROID_KEYSTORE_*` secrets + 4 `FDROID_KEYSTORE_*` secrets in GitHub Repository Settings → Secrets and variables → Actions.
3. In GitHub Repository Settings → **Pages**, set Source to **Deploy from a branch** → `gh-pages` / `/ (root)` (created automatically on your first release or manual run of the **F-Droid Repo** workflow).
4. Once published, add this URL to your F-Droid client (F-Droid / Droid-ify / Neo Store):
   ```
   https://schlosserleo.github.io/vibration-quicktile/fdroid/repo
   ```

### Option B: Build & host locally or on `twinkspace.org`
```bash
nix shell nixpkgs#fdroidserver -c ./scripts/build-fdroid-repo.sh \
  /path/to/output-dir \
  /path/to/fdroid-repo.p12 \
  app/build/outputs/apk/release/HapticTile-v0.1.0.apk
```
Then serve `/path/to/output-dir/repo` via HTTPS (e.g. Caddy/Nginx on `twinkspace.org`).
