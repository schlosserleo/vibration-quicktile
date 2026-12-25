#!/usr/bin/env bash
# Generates (outside the git repo) the release signing keystore for HapticTile
# and optionally a separate F-Droid repo signing keystore.
# Keep both keystores backed up securely (e.g. password manager / encrypted backup)!
set -euo pipefail

OUT_DIR="${1:-$HOME/.local/share/haptictile-keys}"
mkdir -p "$OUT_DIR"
chmod 700 "$OUT_DIR"

APP_KEYSTORE="$OUT_DIR/haptictile-release.jks"
FDROID_KEYSTORE="$OUT_DIR/fdroid-repo.p12"

if ! command -v keytool >/dev/null 2>&1; then
  echo "keytool not found in PATH — run inside: nix develop -c $0 $OUT_DIR" >&2
  exit 1
fi

if [ ! -f "$APP_KEYSTORE" ]; then
  echo "=== Creating Android App Release Keystore ($APP_KEYSTORE) ==="
  keytool -genkeypair \
    -v \
    -keystore "$APP_KEYSTORE" \
    -storetype PKCS12 \
    -keyalg RSA \
    -keysize 4096 \
    -validity 10000 \
    -alias haptictile \
    -dname "CN=Leo Schlosser, O=twinkspace.org, L=DE"
  chmod 600 "$APP_KEYSTORE"
else
  echo "App keystore already exists: $APP_KEYSTORE"
fi

echo ""
echo "=== App Signing Certificate SHA-256 (for F-Droid AllowedAPKSigningKeys) ==="
keytool -list -v -keystore "$APP_KEYSTORE" -alias haptictile | grep -E 'SHA256:'

if [ ! -f "$FDROID_KEYSTORE" ]; then
  echo ""
  read -r -p "Also generate a separate F-Droid repository signing keystore ($FDROID_KEYSTORE)? [y/N] " ans
  if [[ "${ans:-}" =~ ^[Yy]$ ]]; then
    keytool -genkeypair \
      -v \
      -keystore "$FDROID_KEYSTORE" \
      -storetype PKCS12 \
      -keyalg RSA \
      -keysize 4096 \
      -validity 10000 \
      -alias fdroid-repo \
      -dname "CN=HapticTile F-Droid Repo, O=twinkspace.org, L=DE"
    chmod 600 "$FDROID_KEYSTORE"
    echo "=== F-Droid Repo Fingerprint (SHA-256) ==="
    keytool -list -v -keystore "$FDROID_KEYSTORE" -alias fdroid-repo | grep -E 'SHA256:'
  fi
fi

cat <<EOF

Next steps for automated Forgejo & GitHub releases:
  1. Encode the keystore (do NOT paste into git or public logs):
       base64 -w0 "$APP_KEYSTORE" | wl-copy   # or xclip
  2. Add these 4 Repository Secrets on BOTH Forgejo and GitHub:
       ANDROID_KEYSTORE_BASE64
       ANDROID_KEYSTORE_PASSWORD
       ANDROID_KEY_ALIAS           (haptictile)
       ANDROID_KEY_PASSWORD
  3. (Optional for own F-Droid repo on GitHub Pages) Add these 4 Secrets on GitHub:
       FDROID_KEYSTORE_BASE64      (base64 -w0 "$FDROID_KEYSTORE")
       FDROID_KEYSTORE_PASSWORD
       FDROID_KEY_ALIAS            (fdroid-repo)
       FDROID_KEY_PASSWORD
  4. Tag and push a release:
       git tag v0.1.0 && git push origin v0.1.0
EOF
