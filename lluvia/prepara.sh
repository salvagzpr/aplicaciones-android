#!/bin/bash
# Coloca los archivos de esta carpeta como los espera Android: prepara.sh carpeta_destino
set -euo pipefail
o=$(cd "$(dirname "$0")" && pwd); d=$1; m=$d/src/main; r=$m/res
mkdir -p "$m/java/io/github/salvagzpr/lluvia" "$r"/{layout,anim,xml,values,drawable,drawable-nodpi} "$d/gradle/wrapper"
cp "$o/AndroidManifest.xml" "$m/"; cp "$o"/*.java "$m/java/io/github/salvagzpr/lluvia/"
cp "$o"/{quieta,rafagas,gotas,luz,pantalla}.xml "$r/layout/"; cp "$o"/{cruza,aparece,desaparece}.xml "$r/anim/"
cp "$o/widget.xml" "$r/xml/"; cp "$o/estilos.xml" "$r/values/"; cp "$o"/{icono,marco,velo,nube,lluvia}.xml "$r/drawable/"; cp "$o"/{paisaje*,rafaga_*,gota_*}.webp "$r/drawable-nodpi/"
cp "$o/app.gradle" "$d/build.gradle"; cp "$o/../logos/gradlew" "$d/"; cp "$o"/../logos/gradle/wrapper/* "$d/gradle/wrapper/"
echo 'org.gradle.jvmargs=-Xmx2g' > "$d/gradle.properties"
cat > "$d/settings.gradle" <<'F'
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = 'lluvia'
F
