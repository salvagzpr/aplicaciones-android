#!/bin/bash
# Instala un APK en el móvil virtual (con reintentos) y lo recorre: prueba.sh logos|auriculares archivo.apk
r=/tmp/pruebas/$1-recorrido.txt; mkdir -p /tmp/pruebas; : > "$r"
for i in 1 2 3 4 5; do
  [ -n "${2:-}" ] || { adb wait-for-device; break; }
  adb wait-for-device; adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done; pm path android' >> "$r" 2>&1
  adb install -r "$2" >> "$r" 2>&1 && touch /tmp/instalada && break
  echo "instalación $i fallida" >> "$r"; sleep 10
done
python3 "$(dirname "$0")/pantallas.py" "$1" /tmp/pruebas >> "$r" 2>&1
grep -q "salvagzpr" "/tmp/pruebas/$1-errores.txt" 2>/dev/null && rm -f /tmp/instalada  # se cerró sola: tampoco vale
exit 0
