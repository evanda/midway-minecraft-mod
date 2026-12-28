#!/usr/bin/env bash
# Builds the resource pack exactly as a server running this version's mods builds it, and writes it with its SHA-1
# to the folder given (default build/resource-pack): midway-misc-resource-pack.zip and midway-misc-resource-pack.zip.sha1.
# Releases attach both, and servers send players to that copy when it matches their own (PackRedirect in midway_misc).
# It starts a throwaway Fabric server with the three mods in plain-client-test/build/packsrv, waits for Polymer to
# write the pack, and stops it. Polymer writes zip entries sorted and with a fixed time, so the same mods always give
# the same bytes. Extra Gradle flags go in GRADLE_FLAGS, like --offline.
set -euo pipefail
cd "$(dirname "$0")/.."
root="$PWD"
out="${1:-$root/build/resource-pack}"
loader="$(sed -n 's/^loader_version=//p' gradle.properties)"
mc="$(sed -n 's/^minecraft_version=//p' gradle.properties)"
installer=2.0.1
flags=(${GRADLE_FLAGS:-})
srv="$root/plain-client-test/build/packsrv"

./gradlew :plain-client-test:prepareTestServer "${flags[@]}" -q --console=plain 2>&1 | grep -v '^Note:' || true
mkdir -p "$srv" "$out"
out="$(cd "$out" && pwd)"  # the copy below runs from the server's folder
rm -rf "$srv/mods" "$srv/world" "$srv/polymer" "$srv/config"
cp -r plain-client-test/build/testsrv/mods "$srv/mods"
[ -f "$srv/fabric-server.jar" ] || curl -fsSL -o "$srv/fabric-server.jar" \
  "https://meta.fabricmc.net/v2/versions/loader/$mc/$loader/$installer/server/jar"
# Accepting the Minecraft EULA here covers this automated build only.
echo "eula=true" > "$srv/eula.txt"
sed 's/^server-port=.*/server-port=25599/' plain-client-test/testsrv/server.properties > "$srv/server.properties"
grep -q '^server-port=' "$srv/server.properties" || echo "server-port=25599" >> "$srv/server.properties"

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
  rm -f srv.in
}
trap cleanup EXIT
for _ in $(seq 1 300); do grep -q "Resource pack created" srv.log 2>/dev/null && break; sleep 1; done
grep -q "Resource pack created" srv.log || { echo "the server did not build the pack:"; tail -40 srv.log; exit 1; }
[ -s polymer/resource_pack.zip ] || { echo "no polymer/resource_pack.zip"; exit 1; }

cp polymer/resource_pack.zip "$out/midway-misc-resource-pack.zip"
(cd "$out" && sha1sum midway-misc-resource-pack.zip > midway-misc-resource-pack.zip.sha1 && cat midway-misc-resource-pack.zip.sha1)
