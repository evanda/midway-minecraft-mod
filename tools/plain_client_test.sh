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
}
trap cleanup EXIT
for _ in $(seq 1 180); do grep -q "Resource pack created" srv.log 2>/dev/null && break; sleep 1; done
grep -q "Resource pack created" srv.log || { echo "server did not start:"; tail -40 srv.log; exit 1; }

cd "$root"
scenes="all"
[ "$#" -gt 0 ] && scenes="$(IFS=,; echo "$*")"
rm -rf plain-client-test/build/run/clientGameTest/screenshots
./gradlew :plain-client-test:runClientGameTest "${flags[@]}" -Dplaintest.console="$srv/srv.in" -Dplaintest.scenes="$scenes" --console=plain
