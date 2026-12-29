#!/bin/bash
# Deja capturas y registros de la última prueba en la rama «pruebas-<nombre>» (se sustituye cada vez).
set -euo pipefail
cd /tmp/pruebas
rm -rf .git; git init -q -b "pruebas-$1"; git add -A
git -c user.name=pruebas -c user.email=pruebas@users.noreply.github.com commit -qm "Pruebas de $1"
git -c "http.extraheader=AUTHORIZATION: basic $(printf 'x-access-token:%s' "$TOKEN" | base64 -w0)" push -qf "https://github.com/$GITHUB_REPOSITORY" "pruebas-$1"
