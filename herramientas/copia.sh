#!/bin/bash
# Fabrica, solo para la prueba, una copia de Garaje como las que instala Chrome: copia.sh salida.apk
set -euo pipefail
d=$(mktemp -d); b=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1); p=$(ls -d "$ANDROID_HOME"/platforms/android-* | sort -V | tail -1)
cat > "$d/AndroidManifest.xml" <<'X'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.chromium.webapk.prueba" android:versionCode="1" android:versionName="1">
  <uses-sdk android:minSdkVersion="31" android:targetSdkVersion="35"/>
  <application android:label="Garaje" android:hasCode="false">
    <activity android:name=".Nada" android:exported="true">
      <intent-filter><action android:name="android.intent.action.VIEW"/><category android:name="android.intent.category.DEFAULT"/><category android:name="android.intent.category.BROWSABLE"/><data android:scheme="https" android:host="salvagzpr.github.io" android:pathPrefix="/garaje/"/></intent-filter>
    </activity>
  </application>
</manifest>
X
"$b/aapt2" link -o "$d/sin.apk" -I "$p/android.jar" --manifest "$d/AndroidManifest.xml"
"$b/zipalign" -f 4 "$d/sin.apk" "$d/lista.apk"
keytool -genkeypair -keystore "$d/k.jks" -storepass prueba1 -alias p -keyalg RSA -keysize 2048 -validity 30 -dname CN=prueba
"$b/apksigner" sign --ks "$d/k.jks" --ks-pass pass:prueba1 --out "$1" "$d/lista.apk"
