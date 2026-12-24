#!/usr/bin/env bash
# server.sh <nova-display-jar> <nova-audio-jar>: boots a real Fabric server with both jars, runs the
# /audio commands from the console and fails on errors. Versions come from versions.json.
set -euo pipefail
prop() { python3 -c "import json,sys;d=json.load(open('versions.json'));print(d['versions'][d['active']][sys.argv[1]])" "$1"; }
fetch() { curl -fsSL --retry 3 --retry-all-errors "$@"; }
mc=$(prop minecraft.version); loader=$(prop fabric.loader.version); api=$(prop fabric.api.version)
log="$PWD/boot.log"

mkdir -p server/mods
installer=$(fetch https://meta.fabricmc.net/v2/versions/installer | python3 -c "import json,sys;print([v for v in json.load(sys.stdin) if v['stable']][0]['version'])")
fetch -o server/fabric-server.jar "https://meta.fabricmc.net/v2/versions/loader/$mc/$loader/$installer/server/jar"
fetch -o server/mods/fabric-api.jar "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$api/fabric-api-$api.jar"
cp "$1" "$2" server/mods/
echo "eula=true" > server/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\ngenerate-structures=false\n' > server/server.properties

cd server
mkfifo console
( java -Xmx2G -jar fabric-server.jar nogui < console > "$log" 2>&1; echo "EXIT=$?" >> "$log" ) &
exec 3>console
for _ in $(seq 1 300); do grep -qE 'Done \(|^EXIT=' "$log" && break; sleep 1; done
grep -q 'Done (' "$log" || { tail -n 150 "$log"; echo "::error::The server never finished starting"; exit 1; }
for command in "audio help" "audio list" "audio reload" "audio create left" "audio delete nothing" "display list" stop; do
  echo "$command" >&3; sleep 2
done
for _ in $(seq 1 120); do grep -q '^EXIT=' "$log" && break; sleep 1; done
exec 3>&-

grep -iE 'nova audio|novaaudio|speaker|EXIT=' "$log" || true
fail=0
for expected in 'Nova Audio started with 0 speaker' 'Nova Audio commands:' 'There are no speakers' 'config was reloaded' \
  'can only be used by a player' 'Speaker not found' '^EXIT=0'; do
  grep -qE "$expected" "$log" || { echo "::error::The log never says '$expected'"; fail=1; }
done
if grep -nE 'Unknown or incomplete command|FAILED during APPLY|Exception in server tick loop|at io\.github\.arteltroyard\.novaaudio' "$log"; then
  echo "::error::The log shows a failure"; fail=1
fi
exit $fail
