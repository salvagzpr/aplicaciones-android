"""Escribe los tres diseños del widget, iguales salvo la capa de lluvia. Los datos del tiempo son de muestra."""
IMG = '<ImageView android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="{e}" android:src="@drawable/{s}" android:importantForAccessibility="no" />'
FL = '<ViewFlipper android:layout_width="match_parent" android:layout_height="match_parent" {m} android:autoStart="true" android:flipInterval="{ms}" {a}>{v}</ViewFlipper>'
ANCHO = 'android:layout_marginStart="-60dp" android:layout_marginEnd="-60dp"'
foto = lambda s: IMG.format(e="centerCrop", s=s)
# fondo y capa que se mueve. Lo caro es redibujar la pantalla sin parar: por eso hay pausas o pocos fotogramas.
CAPAS = {"quieta": (foto("paisaje"), ""),
  # una tanda de gotas cruza en 1,7 s y luego hay 3,3 s de calma
  "rafagas": (foto("paisaje"), FL.format(m=ANCHO, ms=5000, a='android:inAnimation="@anim/cruza"', v=IMG.format(e="fitXY", s="rafaga_a") + IMG.format(e="fitXY", s="rafaga_b"))),
  # veinte gotas, ocho fotogramas por segundo
  "gotas": (foto("paisaje"), FL.format(m="", ms=125, a="", v="".join(IMG.format(e="fitXY", s=f"gota_{k:02d}") for k in range(8)))),
  # de soleado a nublado: 2,5 s de fundido y 12,5 s quieto
  "luz": (foto("paisaje_nublado"), FL.format(m="", ms=15000, a='android:inAnimation="@anim/aparece" android:outAnimation="@anim/desaparece"', v=foto("paisaje_sol") + '<TextView android:layout_width="match_parent" android:layout_height="match_parent" />'))}
def texto(t, sp, mas="", fuente="sans-serif-condensed"):
    return f'<TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="{fuente}" android:textColor="#FFFFFF" android:textSize="{sp}dp" android:includeFontPadding="false" android:maxLines="1" android:text="{t}" {mas} />'
def hora(h, i, t):
    return f'<LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:orientation="vertical" android:gravity="center_horizontal">{texto(h, 13)}<ImageView android:layout_width="24dp" android:layout_height="24dp" android:layout_marginTop="4dp" android:layout_marginBottom="4dp" android:src="@drawable/{i}" android:importantForAccessibility="no" />{texto(t, 16)}</LinearLayout>'
HORAS = "".join(hora(*x) for x in (("23 h", "lluvia", "9°"), ("0 h", "lluvia", "9°"), ("1 h", "lluvia", "8°"), ("2 h", "lluvia", "8°"), ("3 h", "nube", "8°"), ("4 h", "nube", "7°"), ("5 h", "nube", "7°")))
# un widget no admite <View>: el hueco es un texto vacío
LLENO = '<TextView android:layout_width="0dp" android:layout_height="0dp" android:layout_weight="1" />'
for nombre, (fondo, capa) in CAPAS.items():
    open(nombre + ".xml", "w").write(f'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@android:id/background" android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/marco" android:clipToOutline="true">
  <FrameLayout android:id="@+id/todo" android:layout_width="match_parent" android:layout_height="match_parent">
    {fondo}
    {capa}
    {IMG.format(e="fitXY", s="velo")}
    <LinearLayout android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="vertical" android:paddingStart="18dp" android:paddingEnd="18dp" android:paddingTop="14dp" android:paddingBottom="14dp">
      <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal">
        {texto("Datos de muestra", 14)}{LLENO}{texto("", 14, 'android:id="@+id/modo"')}
      </LinearLayout>
      <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical">
        <TextClock android:layout_width="wrap_content" android:layout_height="wrap_content" android:format12Hour="h:mm" android:format24Hour="HH:mm" android:fontFamily="sans-serif-condensed-light" android:textColor="#FFFFFF" android:textSize="84dp" android:includeFontPadding="false" android:maxLines="1" />
        {LLENO}
        <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:orientation="vertical" android:gravity="end">{texto("9°", 46, fuente="sans-serif-condensed-light")}{texto("12° / 7°", 14)}{texto("SO 24 km/h", 14)}</LinearLayout>
      </LinearLayout>
      {LLENO}
      <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="bottom" android:layout_marginBottom="10dp">
        {texto("Escampa a las 3 h", 18, 'android:textStyle="bold"')}{LLENO}{texto("Mañana 16° / 5°", 14)}
      </LinearLayout>
      <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:baselineAligned="false">{HORAS}</LinearLayout>
    </LinearLayout>
  </FrameLayout>
</FrameLayout>
''')
CAB = '<?xml version="1.0" encoding="utf-8"?>\n'; NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
# fillAfter: al terminar se queda fuera del widget, no en medio
open("cruza.xml", "w").write(CAB + f'<translate {NS} android:duration="1700" android:fillAfter="true" android:fromXDelta="12.01%" android:toXDelta="-12.01%" android:fromYDelta="-100%" android:toYDelta="100%" android:interpolator="@android:anim/linear_interpolator" />\n')
for n, a, b in (("aparece", 0, 1), ("desaparece", 1, 0)): open(n + ".xml", "w").write(CAB + f'<alpha {NS} android:duration="2500" android:fromAlpha="{a}" android:toAlpha="{b}" />\n')
