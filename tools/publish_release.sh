#!/usr/bin/env bash
# Publica una versión de GameNight en GitHub Releases (elbuencreativo/gamenight): compila los APK de la TV y
# del celular, calcula sus checksums y sube los dos APK y update.json. Las apps consultan
# https://github.com/elbuencreativo/gamenight/releases/latest/download/update.json
#
# Antes de publicar, sube versionCode y versionName en tv/build.gradle.kts y mobile/build.gradle.kts y haz commit.
# Uso:  tools/publish_release.sh [--notes "texto"]
set -euo pipefail

REPO="elbuencreativo/gamenight"
NOTES=""
while [ $# -gt 0 ]; do
  case "$1" in
    --notes) NOTES="${2:?falta el texto}"; shift 2 ;;
    -h|--help) sed -n '2,7p' "$0"; exit 0 ;;
    *) echo "argumento inesperado: $1" >&2; exit 2 ;;
  esac
done

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"

./gradlew :tv:assembleRelease :mobile:assembleRelease --console=plain -q

code_of() { grep -E 'findProperty\("versionCodeOverride"\)' "$1" | sed -E 's/.*\?: *([0-9]+).*/\1/'; }
name_of() { grep -E '^\s*versionName\s*=' "$1" | head -1 | sed -E 's/.*"([^"]+)".*/\1/'; }
TV_CODE="$(code_of tv/build.gradle.kts)"; TV_NAME="$(name_of tv/build.gradle.kts)"
MO_CODE="$(code_of mobile/build.gradle.kts)"; MO_NAME="$(name_of mobile/build.gradle.kts)"
TAG="v$TV_NAME"

OUT="build/release"
rm -rf "$OUT"; mkdir -p "$OUT"
cp tv/build/outputs/apk/release/tv-release.apk "$OUT/gamenight-tv.apk"
cp mobile/build/outputs/apk/release/mobile-release.apk "$OUT/gamenight-mobile.apk"
TV_SHA="$(shasum -a 256 "$OUT/gamenight-tv.apk" | awk '{print $1}')"
MO_SHA="$(shasum -a 256 "$OUT/gamenight-mobile.apk" | awk '{print $1}')"
BASE="https://github.com/$REPO/releases/download/$TAG"
# Las notas van escapadas como texto JSON (comillas, barras, saltos): sin esto, unas comillas en
# --notes rompen update.json y las apps muestran "no se pudo conectar" al buscar la actualización.
NOTES_JSON=$(NOTES="$NOTES" python3 -c 'import json, os; print(json.dumps(os.environ["NOTES"], ensure_ascii=False))')
cat > "$OUT/update.json" <<JSON
{
  "tv": {"versionCode": $TV_CODE, "versionName": "$TV_NAME", "apkUrl": "$BASE/gamenight-tv.apk", "sha256": "$TV_SHA", "notes": $NOTES_JSON},
  "mobile": {"versionCode": $MO_CODE, "versionName": "$MO_NAME", "apkUrl": "$BASE/gamenight-mobile.apk", "sha256": "$MO_SHA", "notes": $NOTES_JSON}
}
JSON
python3 -c 'import json, sys; json.load(open(sys.argv[1]))' "$OUT/update.json" || { echo "update.json no es JSON válido; no se publica" >&2; exit 1; }
gh release create "$TAG" "$OUT/gamenight-tv.apk" "$OUT/gamenight-mobile.apk" "$OUT/update.json" \
  --repo "$REPO" --title "GameNight $TV_NAME" --notes "${NOTES:-GameNight $TV_NAME}"
echo "Publicado $TAG: https://github.com/$REPO/releases/tag/$TAG"
