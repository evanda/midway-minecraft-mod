#!/usr/bin/env bash
# Puts the latest Midway Misc Mods release in the mods folder, with the Fabric API and Polymer versions it needs.
# Run by start.sh before each start (set AUTO_UPDATE=no in server.env to skip). Safe to run by hand any time the
# server is stopped. If GitHub can't be reached, the mods already here stay as they are.
set -euo pipefail
cd "$(dirname "$0")"
list_url="https://github.com/evanda/midway-minecraft-mod/releases/latest/download/server-mods.txt"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
if ! curl -fsSL -o "$tmp/list" "$list_url"; then
  echo "Couldn't get the latest release list from GitHub. Keeping the mods already here."
  exit 0
fi
mkdir -p mods
changed=0
while read -r name url; do
  [ -z "${name:-}" ] && continue
  if [ ! -f "mods/$name" ]; then
    curl -fsSL -o "$tmp/$name" "$url" || { echo "Couldn't download $name. Keeping the mods already here."; exit 0; }
    changed=1
  fi
done < "$tmp/list"
if [ "$changed" = 1 ]; then
  # remove older copies of the same mods (anything the list doesn't name); anything else in mods/ is left alone
  for f in mods/*.jar; do
    [ -e "$f" ] || continue
    n="$(basename "$f")"
    case "$n" in
      midway-misc-mods-*|ligand-lab-*|heat-treat-*|fabric-api-*|polymer-*)
        grep -q "^$n " "$tmp/list" || rm -f "$f" ;;
    esac
  done
  while read -r name url; do
    [ -z "${name:-}" ] && continue
    [ -f "$tmp/$name" ] && mv "$tmp/$name" "mods/$name"
  done < "$tmp/list"
  echo "Mods updated to the latest release."
else
  echo "Mods are already the latest release."
fi
