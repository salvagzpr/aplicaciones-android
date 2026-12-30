"""Abre unas aplicaciones con otras a medio cerrar y comprueba cuál sale. Uso: cruces.py carpeta anterior.apk nueva.apk
Compara la versión anterior con la publicada. Cada paso deja una captura: cruces-<versión>-<modo>-<paso>.png"""
import re, subprocess, sys, time, xml.etree.ElementTree as E
destino, *apks = [a for a in sys.argv[1:] if a != "rapida"]
RAPIDA = "rapida" in sys.argv  # solo la versión publicada y los cambios a la carrera, que es donde fallaba
def adb(*a, t=60):
    try: return subprocess.run(["adb", *a], capture_output=True, timeout=t).stdout
    except subprocess.TimeoutExpired: print("SIN RESPUESTA:", a[1:]); return b""
def sh(o): return adb("shell", o).decode(errors="replace")
P = "io.github.salvagzpr.logos"
APPS = {"MisAplicaciones": "Mis aplicaciones", "InspiracionApp": "Inspiración", "Garaje": "Garaje", "Idiomas": "Idiomas", "CosasSueltas": "Notas y tareas"}
def abre(c): sh(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n {P}/.apps.{c}")  # como la pantalla de inicio
def sale():
    for _ in range(3):  # sin borrar el archivo se podría leer el de la aplicación anterior
        sh("rm -f /sdcard/v.xml; uiautomator dump /sdcard/v.xml"); t = sh("cat /sdcard/v.xml")
        if "<hierarchy" in t:
            v = [n.get("text") for n in E.fromstring(t[t.index("<hierarchy"):]).iter("node") if "WebView" in (n.get("class") or "") and n.get("text")]
            if v: return v[0]
            otros = [n.get("text") for n in E.fromstring(t[t.index("<hierarchy"):]).iter("node") if n.get("text")][:4]
        else: otros = "sin lectura"
        time.sleep(3)
    return f"(sin página: {otros})"
def paso(ver, modo, k, c, espera):
    time.sleep(espera); s = sale(); open(f"{destino}/cruces-{ver}-{modo}-{k}.png", "wb").write(adb("exec-out", "screencap", "-p"))
    print("BIEN" if s.startswith(APPS[c]) else "MAL ", ver, modo, k, "| pedida:", APPS[c], "| sale:", s, flush=True)
def cierra(): sh("input keyevent HOME"); sh("am force-stop com.android.chrome"); sh(f"am force-stop {P}"); sh("settings put global always_finish_activities 0"); time.sleep(2)
def calienta():
    for c in APPS: abre(c); time.sleep(8)
    sh("input keyevent HOME"); time.sleep(3)
ORDEN = ["InspiracionApp", "MisAplicaciones", "Garaje", "InspiracionApp"]
for e in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"): sh(f"settings put global {e} 1")
sh("settings put global hide_error_dialogs 1"); sh("echo 'chrome --disable-fre --no-default-browser-check --no-first-run' > /data/local/tmp/chrome-command-line"); sh("am set-debug-app --persistent com.android.chrome")
for ver, apk in list(zip(("anterior", "nueva"), apks))[-1 if RAPIDA else 0:]:
    adb("uninstall", P); print(ver, adb("install", apk, t=180).decode().strip().split("\n")[-1], re.findall(r"versionCode=\d+", sh(f"dumpsys package {P}"))[:1])
    cierra(); abre("Garaje"); time.sleep(25)  # Chrome, recién instalado, tarda
    # 1. una detrás de otra, sin dejar que la primera termine de cargar
    for n, pausa in enumerate((.1, .4, .8, 1.2, 1.5, 2) if RAPIDA else (.4, 1.5, 3)):
        for k, (a, b) in enumerate((("MisAplicaciones", "InspiracionApp"), ("Garaje", "Idiomas"))):
            cierra(); abre(a); time.sleep(pausa); sh("input keyevent HOME"); abre(b); paso(ver, f"rapida{n}", k, b, 10)
    if RAPIDA:  # y la que se quedó a medias tiene que abrirse al volver a ella
        for k, pausa in enumerate((.1, .4, .8)): cierra(); abre("MisAplicaciones"); time.sleep(pausa); sh("input keyevent HOME"); abre("InspiracionApp"); time.sleep(9); abre("MisAplicaciones"); paso(ver, "vuelta", k, "MisAplicaciones", 9)
        continue
    # 2. todas abiertas; Android cierra los procesos en segundo plano
    for modo, orden in (("sinchrome", "am kill com.android.chrome"), ("sinlogos", f"am kill {P}"), ("sinninguna", f"am kill com.android.chrome; am kill {P}")):
        cierra(); calienta()
        for k, c in enumerate(ORDEN): sh("input keyevent HOME"); time.sleep(2); sh(orden); time.sleep(1); abre(c); paso(ver, modo, k, c, 9)
    # 3. con falta de memoria, Android destruye cada pantalla en cuanto deja de verse
    cierra(); sh("settings put global always_finish_activities 1"); calienta()
    for k, c in enumerate(ORDEN): sh("input keyevent HOME"); time.sleep(2); abre(c); paso(ver, "sinmemoria", k, c, 9)
    # 4. al salir con «atrás» no debe quedar otra delante
    cierra(); abre("MisAplicaciones"); time.sleep(8); abre("InspiracionApp"); time.sleep(8); sh("input keyevent BACK"); time.sleep(3)
    print("ATRÁS", ver, re.findall(r"topResumedActivity=.*?([\w.]+/\S+)", sh("dumpsys activity activities"))[:1], flush=True)
    cierra()
open(f"{destino}/cruces-errores.txt", "w").write(adb("logcat", "-d", "-b", "crash").decode(errors="replace"))
