#!/usr/bin/env bash
# Builds a self-hosted F-Droid repository directory (index-v1 + index-v2 + icons + landing page)
# from one or more signed HapticTile APKs using `fdroidserver`.
#
# Usage:
#   FDROID_KEYSTORE_PASSWORD=... FDROID_KEY_ALIAS=... FDROID_KEY_PASSWORD=... \
#     ./scripts/build-fdroid-repo.sh <output_dir> <keystore_path> <repo_url> <apk1> [apk2 ...]
set -euo pipefail

if [ "$#" -lt 4 ]; then
  echo "Usage: $0 <output_dir> <keystore_path> <repo_url> <apk1> [apk2 ...]" >&2
  exit 1
fi

OUT_DIR="$(realpath -m "$1")"
KEYSTORE_PATH="$(realpath "$2")"
REPO_URL="$3"
shift 3
APKS=("$@")

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"

: "${FDROID_KEYSTORE_PASSWORD:?Set FDROID_KEYSTORE_PASSWORD}"
: "${FDROID_KEY_ALIAS:=fdroid-repo}"
: "${FDROID_KEY_PASSWORD:=$FDROID_KEYSTORE_PASSWORD}"

mkdir -p "$OUT_DIR/repo" "$OUT_DIR/metadata"

# Copy signed APKs into repo/
for apk in "${APKS[@]}"; do
  if [ -f "$apk" ]; then
    cp -f "$apk" "$OUT_DIR/repo/"
  fi
done

# Import Fastlane metadata & icons for fdroid update
mkdir -p "$OUT_DIR/metadata/org.twinkspace.vibrationtile"
cp -r "$REPO_ROOT/fastlane/metadata/android/." "$OUT_DIR/metadata/org.twinkspace.vibrationtile/"

# Base app metadata YAML
cat > "$OUT_DIR/metadata/org.twinkspace.vibrationtile.yml" <<'YAML'
Categories:
  - System
License: MIT
AuthorName: Leo Schlosser
AuthorEmail: leoschlosser@tutamail.com
SourceCode: https://git.twinkspace.org/Leo/vibration-quicktile
IssueTracker: https://github.com/schlosserleo/vibration-quicktile/issues
Changelog: https://github.com/schlosserleo/vibration-quicktile/releases
AutoName: HapticTile
YAML

# Repo icon (fdroidserver looks for repo_icon inside repo/icons/)
if [ -f "$REPO_ROOT/fastlane/metadata/android/en-US/images/icon.png" ]; then
  mkdir -p "$OUT_DIR/repo/icons"
  cp -f "$REPO_ROOT/fastlane/metadata/android/en-US/images/icon.png" "$OUT_DIR/repo/icons/icon.png"
fi

# Generate temporary F-Droid config (never committed!)
cat > "$OUT_DIR/config.yml" <<EOF
repo_url: "${REPO_URL}"
repo_name: "HapticTile F-Droid Repository"
repo_icon: "icon.png"
repo_description: "Official signed F-Droid repository for HapticTile — Android Quick Settings tile for toggling Vibration & Haptics."
archive_older: 0
keystore: "${KEYSTORE_PATH}"
keystorepass: "${FDROID_KEYSTORE_PASSWORD}"
repo_keyalias: "${FDROID_KEY_ALIAS}"
keypass: "${FDROID_KEY_PASSWORD}"
EOF
chmod 600 "$OUT_DIR/config.yml"

(cd "$OUT_DIR" && fdroid update --pretty)

# Compute SHA-256 fingerprint of the F-Droid signing certificate for easy client import
FINGERPRINT="$(keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$FDROID_KEYSTORE_PASSWORD" -alias "$FDROID_KEY_ALIAS" \
  | sed -nE 's/^\s*SHA256:\s*([0-9A-Fa-f:]+).*/\1/p' | head -n1 | tr -d ':' | tr '[:lower:]' '[:upper:]')"

FDROID_LINK="fdroidrepos://${REPO_URL#https://}?fingerprint=${FINGERPRINT}"

cat > "$OUT_DIR/index.html" <<EOF
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>HapticTile F-Droid Repository</title>
  <style>
    body { font-family: system-ui, -apple-system, sans-serif; max-width: 680px; margin: 3rem auto; padding: 0 1.25rem; line-height: 1.6; color: #1a242b; }
    code { background: #eef2f5; padding: 0.2rem 0.4rem; border-radius: 6px; word-break: break-all; }
    a.btn { display: inline-block; background: #1a3b4c; color: #fff; padding: 0.7rem 1.2rem; border-radius: 8px; text-decoration: none; font-weight: 600; margin-top: 0.5rem; }
  </style>
</head>
<body>
  <h1>HapticTile F-Droid Repository</h1>
  <p>Add this repository in <strong>F-Droid</strong>, <strong>Droid-ify</strong>, or <strong>Neo Store</strong> to receive signed HapticTile updates automatically.</p>
  <p><a class="btn" href="${FDROID_LINK}">Add to F-Droid Client</a></p>
  <p><strong>Repository URL:</strong><br /><code>${REPO_URL}</code></p>
  <p><strong>SHA-256 Fingerprint:</strong><br /><code>${FINGERPRINT}</code></p>
  <p><a href="https://git.twinkspace.org/Leo/vibration-quicktile">Forgejo Source</a> &middot; <a href="https://github.com/schlosserleo/vibration-quicktile">GitHub Mirror</a></p>
</body>
</html>
EOF

# Remove temporary config containing secrets from output dir
rm -f "$OUT_DIR/config.yml"
echo "F-Droid repository built at: $OUT_DIR/repo"
echo "Fingerprint: $FINGERPRINT"
