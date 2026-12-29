#!/bin/bash
# Publica un APK firmado en su sección de descargas: publica.sh etiqueta archivo.apk número título
set -euo pipefail
d=$(mktemp -d); cp "$2" "$d/$1.apk"
printf '{"numero": %s, "tamano": %s, "sha256": "%s"}\n' "$3" "$(stat -c %s "$2")" "$(sha256sum "$2" | cut -d' ' -f1)" > "$d/version.json"
gh release view "$1" >/dev/null 2>&1 || gh release create "$1" --title "$4" --notes "Versión $3." --latest=false
gh release upload "$1" "$d/$1.apk" --clobber
gh release upload "$1" "$d/version.json" --clobber
gh release edit "$1" --title "$4" --notes "Versión $3."
