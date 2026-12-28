#!/usr/bin/env bash
# Starts a throwaway Fabric + Polymer server with the three mods in plain-client-test/build/testsrv, then runs
# plain-client-test (a stock game with no mods) against it and stops the server. Screenshots land in
# plain-client-test/build/run/clientGameTest/screenshots. Pass scene names to run only some: racing lab forge items guide kit ride.
# Needs a screen: on Linux without one, run it under xvfb-run. Extra Gradle flags go in GRADLE_FLAGS, like --offline.
set -euo pipefail
cd "$(dirname "$0")/.."
root="$PWD"
loader="$(sed -n 's/^loader_version=//p' gradle.properties)"
mc="$(sed -n 's/^minecraft_version=//p' gradle.properties)"
installer=2.0.1
flags=(${GRADLE_FLAGS:-})
srv="$root/plain-client-test/build/testsrv"

./gradlew :plain-client-test:prepareTestServer "${flags[@]}" -q --console=plain 2>&1 | grep -v '^Note:' || true
mkdir -p "$srv"
[ -f "$srv/fabric-server.jar" ] || curl -fsSL -o "$srv/fabric-server.jar" \
  "https://meta.fabricmc.net/v2/versions/loader/$mc/$loader/$installer/server/jar"
# Accepting the Minecraft EULA here covers these automated test runs only.
echo "eula=true" > "$srv/eula.txt"
cp plain-client-test/testsrv/server.properties plain-client-test/testsrv/ops.json "$srv/"
rm -rf "$srv/world"

# A stand-in for GitHub's release downloads on port 8765. The server is pointed at it, and once it has built its pack,
# a copy goes there the way a release carries one, so the game should download the pack from the stand-in.
version="$(sed -n 's/^mod_version=//p' gradle.properties)"
stub="$root/plain-client-test/build/packhost"
rm -rf "$stub" && mkdir -p "$stub/files/v$version" "$srv/config"
printf '{"packBaseUrl": "http://127.0.0.1:8765/releases/download", "evandaAutoSpawn": false}\n' > "$srv/config/midway_misc.json"
python3 -I plain-client-test/testsrv/pack_host_stub.py "$stub/files" 8765 > "$stub/requests.log" 2>&1 &
stub_pid=$!

cd "$srv"
rm -f srv.in && mkfifo srv.in
rm -f srv.pid
(tail -f srv.in | bash -c 'echo $$ > srv.pid; exec java -Xmx3G -jar fabric-server.jar nogui' > srv.log 2>&1) &
cleanup() {
  cd "$srv"
  pid="$(cat srv.pid 2>/dev/null || true)"
  echo stop > srv.in || true
  for _ in $(seq 1 60); do [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null || break; sleep 1; done
  [ -n "$pid" ] && kill "$pid" 2>/dev/null || true
  pkill -f "tail -f srv.in" || true
  kill "$stub_pid" 2>/dev/null || true
}
trap cleanup EXIT
for _ in $(seq 1 180); do grep -q "Resource pack created" srv.log 2>/dev/null && break; sleep 1; done
grep -q "Resource pack created" srv.log || { echo "server did not start:"; tail -40 srv.log; exit 1; }
cp polymer/resource_pack.zip "$stub/files/v$version/midway-misc-resource-pack.zip"
(cd "$stub/files/v$version" && sha1sum midway-misc-resource-pack.zip > midway-misc-resource-pack.zip.sha1)
echo "midwaymisc reload" > srv.in
for _ in $(seq 1 20); do grep -q "players will download it from" srv.log && break; sleep 1; done
grep "players will download it from" srv.log || { echo "the server did not find the stand-in release's pack:"; grep -i "pack" srv.log | tail; exit 1; }

cd "$root"
scenes="all"
[ "$#" -gt 0 ] && scenes="$(IFS=,; echo "$*")"
rm -rf plain-client-test/build/run/clientGameTest/screenshots
# forget packs downloaded by earlier runs, so this run has to fetch it
rm -rf plain-client-test/build/run/clientGameTest/downloads
./gradlew :plain-client-test:runClientGameTest "${flags[@]}" -Dplaintest.console="$srv/srv.in" -Dplaintest.scenes="$scenes" --console=plain
# the game should have followed the redirect and downloaded the pack from the stand-in, not from the server
grep -q "GET /releases/download/v$version/midway-misc-resource-pack.zip HTTP/1.1\" 302" "$stub/requests.log" \
  && grep -q "GET /files/v$version/midway-misc-resource-pack.zip HTTP/1.1\" 200" "$stub/requests.log" \
  || { echo "the game did not download the pack from the stand-in release:"; cat "$stub/requests.log"; exit 1; }
echo "the game downloaded the resource pack from the stand-in release, through a redirect like GitHub's"
