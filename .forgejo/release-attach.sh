#!/usr/bin/env bash
# Creates a Forgejo release for $TAG (if missing) with changelog notes and attaches files idempotently.
# Requires SERVER, REPOSITORY, TAG, and TOKEN environment variables.
set -euo pipefail

if [ "$#" -lt 1 ]; then
  echo "Usage: $0 <file> [<file> ...]" >&2
  exit 1
fi

releases="$SERVER/api/v1/repos/$REPOSITORY/releases"

call() {
  curl --silent --show-error --fail --header "Authorization: token $TOKEN" "$@"
}

find_release() {
  call "$releases/tags/$TAG" 2>/dev/null
}

release_body=""
if [ -n "${CHANGELOG_FILE:-}" ] && [ -f "$CHANGELOG_FILE" ]; then
  release_body="$(cat "$CHANGELOG_FILE")"
fi

payload="$(python3 -c 'import json, sys
print(json.dumps({
    "tag_name": sys.argv[1],
    "name": f"HapticTile {sys.argv[1]}",
    "body": sys.argv[2],
}))' "$TAG" "$release_body")"

release="$(find_release)" ||
  release="$(call --header "Content-Type: application/json" --data "$payload" "$releases")" ||
  release="$(find_release)"

for file in "$@"; do
  name="$(basename "$file")"
  id="$(python3 -c 'import json, sys
release = json.load(sys.stdin)
assets = release.get("assets") or []
if all(asset["name"] != sys.argv[1] for asset in assets):
    print(release["id"])' "$name" <<< "$release")"

  if [ -z "$id" ]; then
    echo "$name is already attached to release $TAG."
    continue
  fi

  call --form "attachment=@$file" "$releases/$id/assets?name=$name" >/dev/null
  echo "Attached $name to Forgejo release $TAG."
  release="$(find_release)"
done
