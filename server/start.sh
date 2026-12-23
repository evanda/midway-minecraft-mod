#!/usr/bin/env bash
# Midway Misc Mods server: bring the mods up to the latest release, then start Minecraft.
# Settings come from server.env next to this script (see server.env.example).
set -euo pipefail
cd "$(dirname "$0")"
[ -f server.env ] && . ./server.env

AUTO_UPDATE="${AUTO_UPDATE:-yes}"
MEMORY="${MEMORY:-4G}"
SERVER_JAR="${SERVER_JAR:-$(ls fabric-server*.jar 2>/dev/null | head -n 1 || true)}"

if [ -z "$SERVER_JAR" ] || [ ! -f "$SERVER_JAR" ]; then
  echo "No Fabric server jar here. Follow step 2 in docs/SERVER.md to download it into this folder."
  exit 1
fi

if [ "$AUTO_UPDATE" = yes ]; then
  ./update-mods.sh
fi

if [ ! -f eula.txt ] || ! grep -q '^eula=true' eula.txt; then
  echo "Minecraft's EULA hasn't been accepted on this server."
  echo "Read https://aka.ms/MinecraftEULA and, if you agree, put eula=true in eula.txt. Then run this again."
  exit 1
fi

exec java -Xms1G -Xmx"$MEMORY" -jar "$SERVER_JAR" nogui
