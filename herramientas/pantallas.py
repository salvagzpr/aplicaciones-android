"""Recorre una aplicación en un móvil virtual y guarda capturas. Uso: pantallas.py logos|auriculares carpeta"""
import re, subprocess, sys, time, xml.etree.ElementTree as E
cual, destino = sys.argv[1:]
def adb(*a, **k):
    try: return subprocess.run(["adb", *a], capture_output=True, timeout=90, **k)
    except subprocess.TimeoutExpired:  # el móvil virtual a veces se atasca: se sigue con lo demás
        print("SIN RESPUESTA:", a[1:]); return subprocess.CompletedProcess(a, 1, b"", b"")
def sh(o): return adb("shell", o).stdout.decode(errors="replace")
def foto(n):
    time.sleep(1.5); open(f"{destino}/{cual}-{n}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout); print("foto", n)
def arbol():
    for _ in range(6):
        sh("uiautomator dump /sdcard/v.xml")
        t = sh("cat /sdcard/v.xml")
        if "<hierarchy" in t: return list(E.fromstring(t[t.index("<hierarchy"):]).iter("node"))
        time.sleep(2)
    return []
def toca(t, veces=8, exacto=True):
    for _ in range(veces):
        nodos = arbol()
        if any("isn't responding" in (n.get("text") or "") for n in nodos):  # se atasca el móvil virtual, no la aplicación
            for n in nodos:
                if n.get("text") == "Wait": a = list(map(int, re.findall(r"\d+", n.get("bounds")))); sh(f"input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}")
            time.sleep(4); nodos = arbol()
        for n in nodos:
            v = (n.get("text"), n.get("content-desc"))
            if t in v or (not exacto and any(t in x for x in v if x)):
                a = list(map(int, re.findall(r"\d+", n.get("bounds")))); sh(f"input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}"); time.sleep(2); return True
        time.sleep(2)
    print("NO ENCONTRADO:", t, [n.get("text") or n.get("content-desc") for n in arbol() if n.get("text") or n.get("content-desc")]); foto("fallo-" + re.sub(r"\W", "", t)); return False
def abre(c): return sh(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n {c}")  # como lo hace la pantalla de inicio
def baja(n=1):
    for _ in range(n): sh("input swipe 540 1700 540 600 500"); time.sleep(1)
for e in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"): sh(f"settings put global {e} 0")
sh("settings put global hide_error_dialogs 1")  # avisos del propio móvil virtual
adb("logcat", "-c")
if cual == "auriculares":
    sh("cmd locale set-app-locales io.github.salvagzpr.auriculares --locales es-ES")
    for permiso in ("BLUETOOTH_CONNECT", "BLUETOOTH_SCAN", "POST_NOTIFICATIONS"): sh(f"pm grant io.github.salvagzpr.auriculares android.permission.{permiso}")
    print(sh("pm list packages | grep salvagzpr")); print(abre("io.github.salvagzpr.auriculares/com.oppzippy.openscq30.MainActivity")); time.sleep(8); foto("00-inicio")
    toca("Agregar"); toca("Buscar", 2, False) or sh("input tap 540 400"); sh("input text P31i"); time.sleep(3)
    toca("SoundcoreD1202"); toca("Modo demostración"); toca("Soundcore P31i", exacto=True); time.sleep(3); foto("01-lista")
    toca("Toque para conectar"); time.sleep(6); foto("02-portada")
    toca("Cancelar ruido"); foto("03-cancelar"); toca("Oír entorno"); foto("04-entorno"); baja(); foto("05-abajo"); baja(2); foto("06-final")
    sh("input swipe 540 600 540 1900 300"); sh("input swipe 540 600 540 1900 300"); time.sleep(1); toca("Ecualizador", exacto=False); foto("07-ecualizador")
    toca("Personalizado"); foto("08-ecualizador-propio"); baja(); foto("09-ecualizador-abajo"); sh("input keyevent BACK"); time.sleep(2); baja()
    toca("Controles táctiles"); foto("10-controles"); sh("input keyevent BACK"); time.sleep(2)
    sh("cmd uimode night yes"); time.sleep(4); toca("Toque para conectar", 2); time.sleep(4); foto("11-oscuro"); baja(); foto("12-oscuro-abajo")
elif cual == "instalacion":
    # el mismo camino que en un móvil de verdad: abrir el enlace en Chrome, descargar e instalar
    sh("echo 'chrome --disable-fre --no-default-browser-check --no-first-run' > /data/local/tmp/chrome-command-line"); sh("am set-debug-app --persistent com.android.chrome")
    sh("pm grant com.android.chrome android.permission.POST_NOTIFICATIONS"); sh("appops set --uid com.android.chrome REQUEST_INSTALL_PACKAGES allow"); sh("appops set com.android.chrome REQUEST_INSTALL_PACKAGES allow"); time.sleep(20)
    for app in ("logos", "auriculares"):
        sh(f"am start -a android.intent.action.VIEW -d https://github.com/salvagzpr/aplicaciones-android/releases/download/{app}/{app}.apk com.android.chrome"); time.sleep(12); foto(f"{app}-1-enlace")
        toca("Download anyway", 3)
        time.sleep(15); foto(f"{app}-2-descargado"); sh("cmd statusbar expand-notifications"); time.sleep(2); foto(f"{app}-2b-avisos"); toca(f"{app}.apk", 4, False); time.sleep(5); foto(f"{app}-3-abrir")
        if toca("Settings", 1):  # al dar el permiso Android cierra Chrome: se vuelve a abrir la descarga
            toca("Allow from this source", 3); sh("input keyevent HOME"); time.sleep(3); sh("cmd statusbar expand-notifications"); time.sleep(2); toca(f"{app}.apk", 3, False); time.sleep(4)
        toca("Install", 3); time.sleep(5); foto(f"{app}-4-instalar"); toca("Scan app", 2); time.sleep(12); foto(f"{app}-5-analizada"); toca("Install", 2); time.sleep(15); foto(f"{app}-6-final"); toca("Got it", 1); sh("input keyevent HOME"); sh("am force-stop com.android.chrome"); time.sleep(3)
    print(sh("pm list packages | grep salvagzpr"))
else:
    # Chrome recién instalado enseña su bienvenida: se salta para ver la aplicación
    sh("echo 'chrome --disable-fre --no-default-browser-check --no-first-run' > /data/local/tmp/chrome-command-line"); sh("am set-debug-app --persistent com.android.chrome")
    def lleva(nombre, x, y):  # del cajón a la pantalla de inicio, arrastrando
        sh("input keyevent HOME"); time.sleep(2); sh("input swipe 540 2000 540 500 300"); time.sleep(3)
        for n in arbol():
            if n.get("text") == nombre:
                a = list(map(int, re.findall(r"\d+", n.get("bounds")))); sh(f"input draganddrop {(a[0]+a[2])//2} {(a[1]+a[3])//2} {x} {y} 2500"); time.sleep(2); return
        print("no está en el cajón:", nombre)
    APPS = {"MisAplicaciones": "Mis aplicaciones", "InspiracionApp": "Inspiración", "Garaje": "Garaje", "Piano": "Piano", "Idiomas": "Idiomas", "CosasSueltas": "Notas y tareas"}
    def delante():  # la dirección no se ve: manda la tarea que está delante y el título de su página
        t = re.search(r"topResumedActivity=.*?(\S+) t(\d+)", sh("dumpsys activity activities")); titulo = [n.get("text") for n in arbol() if "WebView" in (n.get("class") or "")]
        tarea = re.search(r"Task\{[^}]*#%s [^}]*?A=\d+:(\S+)" % (t and t[2]), sh("dumpsys activity activities"))
        return (tarea[1].split(".")[-1].rstrip("}") if tarea else "?", titulo[:1])
    def cruza(version):
        """Abre cada aplicación con otra recién abierta, sin pausa y pasando por el inicio, y mira cuál sale."""
        print("== cruces,", version); orden = ["MisAplicaciones", "InspiracionApp", "Garaje", "MisAplicaciones", "InspiracionApp", "Piano", "Idiomas", "CosasSueltas", "InspiracionApp", "MisAplicaciones"]
        for modo in ("seguidas", "por el inicio"):
            sh("am force-stop com.android.chrome"); sh("am force-stop io.github.salvagzpr.logos")
            for k, c in enumerate(orden):
                if modo != "seguidas": sh("input keyevent HOME")
                abre(f"io.github.salvagzpr.logos/.apps.{c}"); time.sleep(9 if k else 20)
                print(modo, k, "pedida:", APPS[c], "| sale:", *delante())
                if k in (1, 4): foto(f"cruce-{version}-{modo[:3]}-{k}")
    if __import__("os").path.exists("/tmp/publicada.apk"):
        adb("install", "-r", "/tmp/publicada.apk"); cruza("publicada"); adb("uninstall", "io.github.salvagzpr.logos"); adb("install", "/tmp/logos-prueba.apk")
    cruza("nueva"); sh("am force-stop com.android.chrome")
    abre("io.github.salvagzpr.logos/.Logos"); time.sleep(8); foto("01-portada"); baja(); foto("01b-abajo")
    sh("input keyevent HOME"); time.sleep(2); sh("input swipe 540 2000 540 500 300"); time.sleep(3); foto("02-cajon")
    for k, n in enumerate(("Garaje", "Francés", "Idiomas")): lleva(n, 200 + 300 * k, 1000)
    sh("input keyevent HOME"); time.sleep(3); foto("03-inicio-antes")
    abre("io.github.salvagzpr.logos/.Logos"); toca("Actualizar logos"); time.sleep(12); foto("04-actualizar")
    print("encima:", adb("install", "-r", "/tmp/logos.apk").stdout.decode()); time.sleep(6)
    sh("input keyevent HOME"); time.sleep(4); foto("05-inicio-despues")
    toca("Garaje"); time.sleep(12); foto("06-garaje"); baja(); sh("input keyevent HOME"); time.sleep(2); toca("Garaje"); time.sleep(5); foto("07-garaje-otra-vez")
open(f"{destino}/{cual}-registro.txt", "w").write("\n".join(l for l in adb("logcat", "-d").stdout.decode(errors="replace").split("\n") if "salvagzpr" in l or "AndroidRuntime" in l or "openscq30" in l)[-60000:])
errores = adb("logcat", "-d", "-b", "crash").stdout.decode(errors="replace"); open(f"{destino}/{cual}-errores.txt", "w").write(errores); print(errores[:3000])
