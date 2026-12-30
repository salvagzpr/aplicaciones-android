"""Lee los repositorios de las aplicaciones y escribe iconos, colores y manifiesto de Android.

Uso: genera.py carpeta_con_los_repositorios
Cada aplicación tiene su propia actividad: así tiene su logo, su nombre y su hueco en «recientes».
No cambiar nunca el nombre de una actividad ya publicada: el móvil quitaría su logo de la pantalla.
"""
import hashlib, io, json, os, pathlib, shutil, sys
from xml.sax.saxutils import escape, quoteattr
from PIL import Image, ImageFilter, ImageOps

AQUI = pathlib.Path(__file__).parent
MAIN = AQUI / "app/src/main"
RES = MAIN / "res"
JAVA = MAIN / "java/io/github/salvagzpr/logos/apps"
repos = pathlib.Path(sys.argv[1])
datos = json.loads((AQUI / "aplicaciones.json").read_text())
for d in (RES / "mipmap-xxxhdpi", RES / "mipmap-anydpi-v26", RES / "xml", RES / "drawable", JAVA):
    shutil.rmtree(d, ignore_errors=True); d.mkdir(parents=True)
(RES / "values").mkdir(exist_ok=True)

LADO, DIBUJO = 432, 330  # 108 dp y 82,5 dp: la zona segura del logo web coincide con la de Android
actividades, estilos, colores, nombres, huella = [], [], [], [], hashlib.sha256()


def icono(nombre, imagen):
    imagen = imagen.convert("RGBA").resize((512, 512), Image.LANCZOS)
    fondo = Image.new("RGBA", imagen.size, imagen.getpixel((256, 6))[:3] + (255,))
    fondo.alpha_composite(imagen)
    grande = fondo.resize((LADO, LADO), Image.LANCZOS)
    dibujo = fondo.resize((DIBUJO, DIBUJO), Image.LANCZOS)
    # detrás va el mismo dibujo, difuminado: solo asoma si el móvil mueve el icono
    detras = grande.filter(ImageFilter.GaussianBlur(14)).convert("RGB")
    delante = Image.new("RGBA", (LADO, LADO)); m = (LADO - DIBUJO) // 2; delante.paste(dibujo, (m, m))
    for sufijo, im in (("fondo", detras), ("dibujo", delante)):
        b = io.BytesIO(); im.save(b, "PNG", optimize=True)
        (RES / f"mipmap-xxxhdpi/{nombre}_{sufijo}.png").write_bytes(b.getvalue())
    huella.update(imagen.tobytes())
    (RES / f"mipmap-anydpi-v26/{nombre}.xml").write_text(
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">'
        f'<background android:drawable="@mipmap/{nombre}_fondo"/><foreground android:drawable="@mipmap/{nombre}_dibujo"/></adaptive-icon>')


def color(c, defecto):
    c = (c or defecto).strip()
    return "#" + "".join(x * 2 for x in c[1:]) if len(c) == 4 else c


for app in datos["aplicaciones"]:
    repo = app["repo"]; carpeta = repos / repo
    archivo = next(p for p in (carpeta / "manifest.json", carpeta / "manifest.webmanifest") if p.exists())
    m = json.loads(archivo.read_text())
    ident = repo.replace("-", "_"); clase = "".join(x.capitalize() for x in repo.split("-"))
    pngs = [i for i in m["icons"] if "512" in i.get("sizes", "") and ".png" in i["src"]]
    elegido = next((i for i in pngs if "maskable" in (i.get("purpose") or "")), pngs[0])
    logo = Image.open(carpeta / elegido["src"].split("?")[0])
    if os.environ.get("LOGO_VIEJO") == repo:  # solo en la prueba: un logo distinto, para ver cómo cambia
        logo = ImageOps.invert(logo.convert("RGB"))
    icono(ident, logo)
    nombre = app.get("nombre") or m["name"]; nombres.append(nombre)
    url = datos["sitio"] + repo + "/"
    barra, fondo = color(m.get("theme_color"), "#101418"), color(m.get("background_color"), "#101418")
    huella.update(json.dumps([repo, nombre, barra, fondo, m.get("share_target")]).encode())
    colores.append(f'<color name="{ident}">{fondo}</color><color name="{ident}_barra">{barra}</color>')
    estilos.append(f'<style name="{ident}" parent="Web"><item name="android:windowSplashScreenBackground">@color/{ident}</item><item name="android:windowBackground">@drawable/{ident}_arranque</item></style>')
    # mientras Chrome abre la web se sigue viendo el logo, en el mismo sitio que en la pantalla de arranque de Android
    (RES / f"drawable/{ident}_arranque.xml").write_text(
        '<layer-list xmlns:android="http://schemas.android.com/apk/res/android">'
        f'<item android:drawable="@color/{ident}"/><item android:drawable="@mipmap/{ident}" android:width="160dp" android:height="160dp" android:gravity="center"/></layer-list>')
    (JAVA / f"{clase}.java").write_text(
        f"package io.github.salvagzpr.logos.apps;\n\n/** Generado por genera.py. */\npublic class {clase} extends io.github.salvagzpr.logos.Web {{}}\n")
    # al mantener pulsado el icono, junto a «Desinstalar»: avisa de que es parte del conjunto. Cada uno, su propio id
    (RES / f"xml/{ident}_aviso.xml").write_text(
        '<shortcuts xmlns:android="http://schemas.android.com/apk/res/android">'
        f'<shortcut android:shortcutId="aviso_{ident}" android:icon="@mipmap/logos" android:shortcutShortLabel="@string/unida_corta" android:shortcutLongLabel="@string/unida">'
        '<intent android:action="android.intent.action.MAIN" android:targetPackage="io.github.salvagzpr.logos" android:targetClass="io.github.salvagzpr.logos.Logos"/>'
        '</shortcut></shortcuts>')
    comparte, extra = m.get("share_target"), ""
    if comparte:
        comparte = dict(comparte, action=url + comparte["action"].removeprefix("./"))
        # el nombre del archivo va siempre en lista, que es como lo lee la biblioteca de Google
        nombres_xml = quoteattr(json.dumps(comparte))
        extra = f'\n      <meta-data android:name="comparte" android:value={nombres_xml}/>'
        # la web admite extensiones (.gpx); Android solo tipos con barra
        tipos = ["text/plain"] + [t for f in comparte["params"].get("files", []) for t in f["accept"] if "/" in t]
        extra += '\n      <intent-filter><action android:name="android.intent.action.SEND"/><category android:name="android.intent.category.DEFAULT"/>' + "".join(f'<data android:mimeType="{t}"/>' for t in dict.fromkeys(tipos)) + "</intent-filter>"
    actividades.append(f'''    <activity android:name=".apps.{clase}" android:label={quoteattr(nombre)} android:icon="@mipmap/{ident}" android:theme="@style/{ident}" android:taskAffinity="io.github.salvagzpr.logos.{ident}" android:exported="true">
      <meta-data android:name="url" android:value="{url}"/>
      <meta-data android:name="barra" android:resource="@color/{ident}_barra"/>
      <meta-data android:name="android.app.shortcuts" android:resource="@xml/{ident}_aviso"/>
      <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>{extra}
    </activity>''')

icono("logos", Image.open(AQUI / "logo.png"))

(RES / "values/generado.xml").write_text("<resources>\n" + "\n".join(colores + estilos) + "\n</resources>\n")
plantilla = (AQUI / "AndroidManifest.plantilla.xml").read_text()
(MAIN / "AndroidManifest.xml").write_text(plantilla.replace("<!--APLICACIONES-->", "\n".join(actividades)))
for p in sorted([*(MAIN / "java/io/github/salvagzpr/logos").glob("*.java"), AQUI / "AndroidManifest.plantilla.xml", AQUI / "genera.py", RES / "values/textos.xml", AQUI / "app/build.gradle"]):
    huella.update(p.read_bytes())
print(huella.hexdigest())
