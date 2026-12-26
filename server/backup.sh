#!/usr/bin/env bash
# Nightly backup: stop the server, pack the world into backups/world-DATE.tar.gz, keep the newest few, start it again.
# The server is down for about a minute. Run it as root (it stops and starts the service), from the timer in this folder.
set -euo pipefail
cd "$(dirname "$0")"
[ -f server.env ] && . ./server.env

BACKUP_DIR="${BACKUP_DIR:-backups}"
KEEP_BACKUPS="${KEEP_BACKUPS:-7}"
# 0 or a typo would delete every backup, the new one included
if ! [[ "$KEEP_BACKUPS" =~ ^[0-9]+$ ]] || [ "$KEEP_BACKUPS" -lt 1 ]; then
  echo "KEEP_BACKUPS in server.env must be a whole number of 1 or more (it is '$KEEP_BACKUPS'); keeping 7."
  KEEP_BACKUPS=7
fi
SERVICE_NAME="${SERVICE_NAME:-}"
WORLD="$(grep -E '^level-name=' server.properties 2>/dev/null | cut -d= -f2- || true)"
WORLD="${WORLD:-world}"

if [ ! -d "$WORLD" ]; then
  echo "No world folder called $WORLD here; nothing to back up."
  exit 1
fi

mkdir -p "$BACKUP_DIR"
stamp="$(date +%Y-%m-%d_%H%M)"
out="$BACKUP_DIR/$WORLD-$stamp.tar.gz"

restart() {
  if [ -n "$SERVICE_NAME" ]; then systemctl start "$SERVICE_NAME"; fi
}
if [ -n "$SERVICE_NAME" ]; then
  systemctl stop "$SERVICE_NAME"
  trap restart EXIT
fi

tar -czf "$out" "$WORLD"
echo "Saved $out ($(du -h "$out" | cut -f1))"

# keep the newest KEEP_BACKUPS backups of this world
ls -1t "$BACKUP_DIR"/"$WORLD"-*.tar.gz 2>/dev/null | tail -n +"$((KEEP_BACKUPS + 1))" | while read -r old; do
  rm -f -- "$old"
  echo "Removed old backup $old"
done
