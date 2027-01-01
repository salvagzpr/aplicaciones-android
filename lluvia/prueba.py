"""Instala la prueba en un móvil virtual, pone el widget, graba la lluvia y hace una medición. Uso: prueba.py archivo.apk carpeta"""
import io, re, subprocess, sys, time, xml.etree.ElementTree as E
from PIL import Image, ImageChops
apk, d = sys.argv[1:]; P = "io.github.salvagzpr.lluvia"
def adb(*a, t=120):
    try: return subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: print("SIN RESPUESTA", a[:3]); return subprocess.CompletedProcess(a, 1, b"", b"")
def sh(o, t=120): return adb("shell", o, t=t).stdout.decode(errors="replace")
def foto(n): open(f"{d}/{n}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout); print("foto", n)
def toca(*textos):
    for _ in range(14):
        sh("uiautomator dump /sdcard/v.xml"); t = sh("cat /sdcard/v.xml")
        nodos = list(E.fromstring(t[t.index("<hierarchy"):]).iter("node")) if "<hierarchy" in t else []
        if any("isn't responding" in (n.get("text") or "") for n in nodos):   # se atasca el móvil virtual, no el widget
            for n in nodos:
                if n.get("text") == "Wait": a = list(map(int, re.findall(r"\d+", n.get("bounds")))); sh(f"input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}")
            print("móvil virtual atascado: se espera"); time.sleep(10); continue
        for n in nodos:
            if any(x.lower() == (n.get("text") or "").lower() for x in textos):
                a = list(map(int, re.findall(r"\d+", n.get("bounds")))); sh(f"input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}"); return True
        time.sleep(2)
    print("NO ENCONTRADO", textos, [n.get("text") for n in nodos if n.get("text")]); return False
adb("wait-for-device"); sh('while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done')
for _ in range(4):
    r = adb("install", "-r", apk, t=200); print(r.stdout, r.stderr)
    if b"Success" in r.stdout: break
    time.sleep(10)
[sh(f"settings put global {e} 1") for e in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale")]; sh("settings put global hide_error_dialogs 1"); sh("settings put system screen_off_timeout 600000"); adb("logcat", "-c")
def abre(): sh(f"am start -W -n {P}/.Pantalla"); time.sleep(4)
time.sleep(30)   # el móvil virtual recién arrancado va muy lento
abre(); foto("1-aplicacion")
toca("Añadir a la pantalla de inicio"); time.sleep(5); foto("2-poner"); toca("Add to home screen", "Add automatically", "Add"); time.sleep(5)
bien = []
for boton, n in (("Ráfagas", "rafagas"), ("Pocas gotas", "gotas"), ("Cambio de luz", "luz"), ("Quieta", "quieta")):
    abre(); toca(boton); sh("input keyevent 3"); time.sleep(4); foto(f"3-{n}")
    # ¿sigue moviéndose al cabo de un rato? Catorce capturas a lo largo de unos 20 segundos
    caras = []; roto = "load widget" in (sh("uiautomator dump /sdcard/v.xml") + sh("cat /sdcard/v.xml"))
    for i in range(14):
        im = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p").stdout)).convert("L").crop((120, 560, 960, 700)); im.save(f"{d}/serie-{n}-{i}.png"); caras.append(im); time.sleep(1.3)
    cambios = [sum(ImageChops.difference(caras[0], b).point(lambda v: v > 6 and 1).histogram()[1:]) for b in caras[1:]]   # contra la primera: un fundido lento no se nota entre dos seguidas
    print(n, "puntos distintos de la primera captura:", cambios, "NO CARGA" if roto else "")
    bien.append(not roto and (n == "quieta" or max(cambios) > 200))
if len(bien) == 4 and all(bien): open("/tmp/instalada", "w").close()   # solo así se publica
print(sh("dumpsys appwidget | grep -A3 lluvia | head -20"))
sh("dumpsys battery unplug"); abre(); toca("Medir ahora"); time.sleep(30); foto("4-midiendo"); time.sleep(290); foto("5-terminado"); abre(); sh("input swipe 540 1700 540 500 400"); time.sleep(2); foto("6-resultado")
sh("dumpsys battery reset")
err = sh("logcat -d *:E | grep -iE 'salvagzpr|lluvia|RemoteViews|AppWidgetHostView' | tail -40"); open(f"{d}/errores.txt", "w").write(err); print(err)
