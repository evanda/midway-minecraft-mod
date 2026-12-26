#!/usr/bin/env bash
# Puts the latest Midway Misc Mods release in the mods folder, with the Fabric API and Polymer versions it needs.
# Run by start.sh before each start (set AUTO_UPDATE=no in server.env to skip). Safe to run by hand any time the
# server is stopped. If GitHub can't be reached, the mods already here stay as they are.
set -euo pipefail
cd "$(dirname "$0")"
list_url="https://github.com/evanda/midway-minecraft-mod/releases/latest/download/server-mods.txt"
sums_url="https://github.com/evanda/midway-minecraft-mod/releases/latest/download/server-mods.sha256"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
if ! curl -fsSL -o "$tmp/list" "$list_url"; then
  echo "Couldn't get the latest release list from GitHub. Keeping the mods already here."
  exit 0
fi
# every line must be a plain jar file name and an https address; anything else means the list is damaged
while read -r name url; do
  [ -z "${name:-}" ] && continue
  if ! [[ "$name" =~ ^[A-Za-z0-9][A-Za-z0-9._+-]*\.jar$ ]] || [[ "$url" != https://* ]]; then
    echo "The release list has a line this script doesn't understand. Keeping the mods already here."
    exit 0
  fi
done < "$tmp/list"
# server-mods.sha256 (sha256sum format) holds the hash of every jar the release was built and tested with.
# Releases before it existed (2.2.0 and earlier) have none: their jars are used unchecked, with a warning.
code="$(curl -sSL -o "$tmp/sums" -w '%{http_code}' "$sums_url" || true)"
if [ "$code" = 200 ]; then
  have_sums=1
elif [ "$code" = 404 ]; then
  have_sums=0
  echo "Warning: this release has no checksum file (server-mods.sha256), so downloads can't be checked."
else
  echo "Couldn't get the release's checksum file from GitHub. Keeping the mods already here."
  exit 0
fi
sha256() {
  if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | awk '{ print $1 }'
  else shasum -a 256 "$1" | awk '{ print $1 }'; fi
}
mkdir -p mods
changed=0
while read -r name url; do
  [ -z "${name:-}" ] && continue
  if [ ! -f "mods/$name" ]; then
    curl -fsSL -o "$tmp/$name" "$url" || { echo "Couldn't download $name. Keeping the mods already here."; exit 0; }
    if [ "$have_sums" = 1 ]; then
      want="$(awk -v n="$name" '{ f = $2; sub(/^\*/, "", f) } f == n { print tolower($1); exit }' "$tmp/sums")"
      got="$(sha256 "$tmp/$name")"
      if [ -z "$want" ] || [ "$got" != "$want" ]; then
        echo "$name doesn't match the release's checksum. Keeping the mods already here."
        exit 0
      fi
    fi
    changed=1
  fi
done < "$tmp/list"
if [ "$changed" = 1 ]; then
  # move the new jars in first, so a failed move stops the script before any old jar is gone
  while read -r name url; do
    [ -z "${name:-}" ] && continue
    if [ -f "$tmp/$name" ]; then mv "$tmp/$name" "mods/$name"; fi
  done < "$tmp/list"
  # then remove older copies of the same mods (anything the list doesn't name); anything else in mods/ is left alone
  for f in mods/*.jar; do
    [ -e "$f" ] || continue
    n="$(basename "$f")"
    case "$n" in
      midway-misc-mods-*|ligand-lab-*|heat-treat-*|fabric-api-*|polymer-*)
        awk -v n="$n" '$1 == n { found = 1 } END { exit !found }' "$tmp/list" || rm -f -- "$f" ;;
    esac
  done
  echo "Mods updated to the latest release."
else
  echo "Mods are already the latest release."
fi
