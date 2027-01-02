#!/usr/bin/env bash
set -euo pipefail

: "${WEBHOOK_URL:?Missing DISCORD_RELEASE_WEBHOOK_URL}"
workdir=$(mktemp -d)
trap 'rm -rf "$workdir"' EXIT

# Fetch the exact release just published, including its uploaded download URLs.
repo="repos/$GITHUB_REPOSITORY"
gh api "$repo/releases/$RELEASE_ID" > "$workdir/release.json"
tag=$(jq -er '.tag_name' "$workdir/release.json")

# Use the same comparison as the GitHub release notes. Credits are optional.
comparison="$workdir/comparison.json"
: > "$comparison"
if [[ -n "$PREVIOUS_TAG" ]]; then
  if ! gh api --paginate "$repo/compare/$PREVIOUS_TAG...$tag?per_page=100" > "$comparison"; then
    echo "::warning::Could not load contributors for $tag"
    : > "$comparison"
  fi
fi

jq -e -f .github/scripts/discord-release.jq "$workdir/release.json" "$comparison" > "$workdir/message.json"

# Pad the paintstroke logo to fit Discord's square thumbnail.
logo="$workdir/logo.png"
if ! command -v convert >/dev/null; then
  sudo apt-get update && sudo apt-get install -y imagemagick || echo "::warning::ImageMagick unavailable"
fi
if ! curl -fsSL --retry 3 'https://cdn.wynntils.com/wynntils%20logo%20-%20w%20paintstroke.png' |
  convert png:- -thumbnail 256x256 -background none -gravity center -extent 256x256 "$logo"; then
  echo "::warning::Using bundled logo"
  cp common/src/main/resources/assets/wynntils/logo.png "$logo"
fi

separator="?"
if [[ "$WEBHOOK_URL" == *"?"* ]]; then separator="&"; fi
curl --silent --show-error --fail-with-body \
  --form "payload_json=<$workdir/message.json;type=application/json" \
  --form "files[0]=@$logo;type=image/png" \
  "${WEBHOOK_URL}${separator}with_components=true&wait=true" |
  jq -e 'if (.components | length) > 0 then "Release posted" else error(.message // "Missing components") end'
