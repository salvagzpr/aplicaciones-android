#!/bin/bash
# Alinea y firma un APK: firma.sh entrada.apk salida.apk
set -euo pipefail
aqui=$(cd "$(dirname "$0")" && pwd); T=$(ls -d "$ANDROID_HOME"/build-tools/3[5-9]* | sort -V | tail -1); K=$(mktemp -d)
trap 'rm -rf "$K"' EXIT
python3 "$aqui/firma.py" "$K/llave.p12"
"$T/zipalign" -P 16 -f 4 "$1" "$K/a.apk"
"$T/apksigner" sign --ks "$K/llave.p12" --ks-type PKCS12 --ks-key-alias app --ks-pass "file:$K/llave.txt" --out "$2" "$K/a.apk"
"$T/apksigner" verify --verbose "$2" | head -6
rm -f "$2.idsig"
