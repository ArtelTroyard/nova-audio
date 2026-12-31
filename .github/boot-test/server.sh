#!/usr/bin/env bash
# server.sh <fabric|neoforge|forge|paper> <mc> <nova audio jar>: boots a real server with that jar and Nova
# Display, runs the /audio commands from the console and fails on errors. Versions come from versions.json.
# The log goes to boot-<loader>-<mc>.log.
set -euo pipefail
loader="$1"; mc="$2"; jar="$(realpath "$3")"
display="${NOVA_DISPLAY_BOOT_VERSION:?the Nova Display release to test with}"
prop() { python3 -c "import json,sys;print(json.load(open('versions.json'))['versions'][sys.argv[1]].get(sys.argv[2],''))" "$mc" "$1"; }
fetch() { curl -fsSL --retry 3 --retry-all-errors "$@"; }
log="$PWD/boot-$loader-$mc.log"
java_version=$(prop java.version); java_home="JAVA_HOME_${java_version}_X64"
if [ -n "${!java_home:-}" ]; then export JAVA_HOME="${!java_home}" PATH="${!java_home}/bin:$PATH"; fi

server="$(mktemp -d)"; mods="$server/mods"; name="$loader-$mc"
case "$loader" in
  fabric)
    version=$(prop fabric.loader.version); api=$(prop fabric.api.version)
    installer=$(fetch https://meta.fabricmc.net/v2/versions/installer | python3 -c "import json,sys;print([v for v in json.load(sys.stdin) if v['stable']][0]['version'])")
    fetch -o "$server/server.jar" "https://meta.fabricmc.net/v2/versions/loader/$mc/$version/$installer/server/jar"
    mkdir -p "$mods"
    # Fabric's Maven only has a stub for some versions. The file players install is on Modrinth.
    url=$(fetch "https://api.modrinth.com/v2/project/fabric-api/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22$mc%22%5D" \
      | python3 -c "import json,sys;print(next(f['url'] for v in json.load(sys.stdin) if v['version_number']==sys.argv[1] for f in v['files'] if f['primary']))" "$api")
    fetch -o "$mods/fabric-api.jar" "$url"
    start=(java -Xmx2G -jar server.jar nogui) ;;
  neoforge|forge)
    version=$(prop "$loader.version")
    if [ "$loader" = neoforge ]; then maven=https://maven.neoforged.net/releases/net/neoforged/neoforge
    else maven=https://maven.minecraftforge.net/net/minecraftforge/forge; fi
    fetch -o "$server/installer.jar" "$maven/$version/$loader-$version-installer.jar"
    # The installer gives up on the first download that times out, but keeps what it has.
    for try in 1 2 3; do
      (cd "$server" && java -jar installer.jar --installServer > installer.log 2>&1) && break
      [ "$try" != 3 ] || { tail -n 40 "$server/installer.log"; echo "::error::[$loader $mc] The server didn't install"; exit 1; }
    done
    start=(bash run.sh nogui) ;;
  paper)
    mods="$server/plugins"; name=paper
    # PaperMC turns away downloads that don't say what they are for.
    url=$(fetch -A "nova-audio-ci (github.com/ArtelTroyard/nova-audio)" "https://fill.papermc.io/v3/projects/paper/versions/$mc/builds/latest" \
      | python3 -c "import json,sys;print(json.load(sys.stdin)['downloads']['server:default']['url'])")
    fetch -o "$server/server.jar" "$url"
    start=(java -Xmx2G -jar server.jar nogui) ;;
esac
mkdir -p "$mods"
fetch -o "$mods/novadisplay.jar" "https://github.com/ArtelTroyard/nova-display/releases/download/$display/novadisplay-$name-$display.jar"
cp "$jar" "$mods/"
echo "eula=true" > "$server/eula.txt"
# 1.18.2 only knows the flat world type by its old name.
flat='minecraft\:flat'; [ "$mc" != 1.18.2 ] || flat=flat
printf 'online-mode=false\nlevel-type=%s\ngenerate-structures=false\n' "$flat" > "$server/server.properties"

cd "$server"
mkfifo console
( "${start[@]}" < console > "$log" 2>&1; echo "EXIT=$?" >> "$log" ) &
exec 3>console
for _ in $(seq 1 300); do grep -qE 'Done \(|^EXIT=' "$log" && break; sleep 1; done
grep -q 'Done (' "$log" || { tail -n 150 "$log"; echo "::error::[$loader $mc] The server never finished starting"; exit 1; }
for command in "audio help" "audio list" "audio reload" "audio create left" "audio delete nothing" "display list" stop; do
  echo "$command" >&3; sleep 2
done
for _ in $(seq 1 120); do grep -q '^EXIT=' "$log" && break; sleep 1; done
exec 3>&-

grep -iE 'nova audio|novaaudio|speaker|EXIT=' "$log" || true
fail=0
for expected in 'Nova Audio started with 0 speaker' 'Nova Audio commands:' 'There are no speakers' 'config was reloaded' \
  'can only be used by a player' 'Speaker not found' '^EXIT=0'; do
  grep -qE "$expected" "$log" || { echo "::error::[$loader $mc] The log never says '$expected'"; fail=1; }
done
if grep -nE 'Unknown or incomplete command|Unknown command|FAILED during APPLY|Exception in server tick loop|at io\.github\.arteltroyard\.novaaudio|Could not load|Error occurred while enabling' "$log"; then
  echo "::error::[$loader $mc] The log shows a failure"; fail=1
fi
exit $fail
