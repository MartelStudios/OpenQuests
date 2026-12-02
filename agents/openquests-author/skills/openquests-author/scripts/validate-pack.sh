#!/bin/bash
set -eu

usage() {
  echo "Usage: bash validate-pack.sh [--keep-log] <pack-dir> <mods-dir> [game-dir]"
  echo "       bash validate-pack.sh --preflight <pack-dir>"
  exit 2
}

SCRIPT=$(cd "$(dirname "$0")" && pwd)
case "${1:-}" in
  --preflight)
    [ "$#" -eq 2 ] || usage
    exec node "$SCRIPT/preflight.mjs" "$2"
    ;;
  --keep-log)
    KEEP_LOG=1
    shift
    ;;
  *) KEEP_LOG=0 ;;
esac
[ "$#" -ge 2 ] && [ "$#" -le 3 ] || usage
PACK=$(cd "$1" && pwd)
MODS=$(cd "$2" && pwd)
GAME=$(cd "${3:-${APPDATA:-$HOME/.local/share}/Hytale/install/release/package/game/latest}" && pwd)
SERVER="$GAME/Server/HytaleServer.jar"
[ -f "$GAME/Assets.zip" ] && [ -f "$SERVER" ] || { echo "Missing game assets or server jar in $GAME"; exit 2; }

WORK=$(mktemp -d)
cleanup() {
  status=$?
  if [ "$status" -ne 0 ] || [ "$KEEP_LOG" -eq 1 ]; then
    echo "Validation files: $WORK"
    [ ! -f "$WORK/server.log" ] || echo "Server log: $WORK/server.log"
  else
    rm -rf -- "$WORK"
  fi
}
trap cleanup EXIT
node "$SCRIPT/preflight.mjs" "$PACK" "$WORK/expected-assets.tsv" "$WORK/pack-id.txt"
PACK_ID=$(cat "$WORK/pack-id.txt")

mkdir -p "$WORK/mods" "$WORK/probe"
# Use a curated dependency directory. Copy only asset-only unpacked dependencies and archives.
for dependency in "$MODS"/*; do
  [ -e "$dependency" ] || continue
  if [ -d "$dependency" ] && [ -f "$dependency/manifest.json" ]; then
    [ "$(cd "$dependency" && pwd -P)" != "$(cd "$PACK" && pwd -P)" ] || continue
    if node -e 'const m=JSON.parse(require("fs").readFileSync(process.argv[1],"utf8").replace(/^\uFEFF/,"")); process.exit(m.IncludesAssetPack && !m.Main ? 0 : 1)' "$dependency/manifest.json"; then
      cp -R "$dependency" "$WORK/mods/"
    fi
  elif [[ "$dependency" == *.jar || "$dependency" == *.zip ]]; then
    cp "$dependency" "$WORK/mods/"
  fi
done
[ ! -e "$WORK/mods/author-target" ] || { echo "Dependency directory uses reserved staging name author-target"; exit 2; }
cp -R "$PACK" "$WORK/mods/author-target"

javac -cp "$SERVER" -d "$WORK/probe" "$SCRIPT/AuthorPackProbe.java"
node -e 'const fs=require("fs"); const file=process.argv[1]; fs.writeFileSync(file, JSON.stringify({
  Group:"OpenQuestsAuthor", Name:"PackProbe", Version:"1.0.0", Main:"AuthorPackProbe",
  ServerVersion:"*"
}));' "$WORK/probe/manifest.json"
jar --create --file "$WORK/mods/AuthorPackProbe.jar" -C "$WORK/probe" .

status=0
(cd "$WORK" && timeout 300 java -jar "$SERVER" --assets "$GAME/Assets.zip" --disable-sentry \
  --auth-mode offline -b "127.0.0.1:0" --boot-command stop > server.log 2>&1) || status=$?
sed 's/\x1b\[[0-9;]*m//g' "$WORK/server.log" > "$WORK/clean.log"

cut -f2 "$WORK/expected-assets.tsv" | sort -u > "$WORK/asset-ids.txt"
# Print the original timestamps and logger names, including staged warnings with no file path.
awk '/Hytale Server Booted!/ {booted=1} / (WARN|SEVERE|ERROR)\]/ {print (booted ? "[after startup] " : "[during startup] ") $0}' "$WORK/clean.log" |
  grep -aF -f "$WORK/asset-ids.txt" -e 'author-target' -e "$PACK_ID" > "$WORK/diagnostics.log" || true
cat "$WORK/diagnostics.log"

if [ "$status" -ne 0 ] ||
   ! grep -aq 'Hytale Server Booted!' "$WORK/clean.log" ||
   ! grep -aq 'Shutdown completed!' "$WORK/clean.log" ||
   ! grep -aqF "Loaded pack: $PACK_ID from author-target" "$WORK/clean.log" ||
   ! grep -aqF "AUTHOR PACK PROBE PASSED $PACK_ID:" "$WORK/clean.log" ||
   grep -aqE 'ModLoadOrderException|Exception in thread|Exception caught|Failed to (boot|start|setup)|AUTHOR PACK PROBE ERROR' "$WORK/clean.log" ||
   awk '/Hytale Server Booted!/ {exit} /[[:alnum:]_.]+(Exception|Error)(:|$)/ {found=1} END {exit !found}' "$WORK/clean.log" ||
   grep -aqE ' (SEVERE|ERROR)\]' "$WORK/diagnostics.log"; then
  grep -a -A2 'ModLoadOrderException' "$WORK/clean.log" || true
  grep -aE 'Exception|AUTHOR PACK PROBE|Shutting down' "$WORK/clean.log" | tail -25 || true
  # A plugin with a missing dependency makes the boot crash later with an unrelated exception.
  grep -aoE "Failed to load '[^']+' because the dependency '[^']+' could not be found" "$WORK/clean.log" |
    sed 's/^/MISSING DEPENDENCY: /; s/$/. Add its jar to the mods folder./' || true
  echo "INVALID (server exit $status)"
  exit 3
fi

if [ -s "$WORK/diagnostics.log" ]; then
  echo "LOADED WITH WARNINGS"
  exit 1
fi
grep -aF "AUTHOR PACK PROBE PASSED $PACK_ID:" "$WORK/clean.log"
echo "VALID"
