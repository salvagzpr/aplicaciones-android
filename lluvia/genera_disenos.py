"""Escribe los tres diseños del widget, iguales salvo la capa de lluvia."""
IMG = '<ImageView android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="{e}" android:src="@drawable/{s}" android:importantForAccessibility="no" />'
def desliza(img, ms, n):
    v = IMG.format(e="fitXY", s=img)
    return f'''<ViewFlipper android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginStart="-60dp" android:layout_marginEnd="-60dp"
        android:autoStart="true" android:flipInterval="{ms}" android:inAnimation="@anim/entra_{n}" android:outAnimation="@anim/sale_{n}">{v}{v}</ViewFlipper>'''
CAPAS = {"quieta": IMG.format(e="fitXY", s="gotas_00"),
  "fotogramas": '<ViewFlipper android:layout_width="match_parent" android:layout_height="match_parent" android:autoStart="true" android:flipInterval="70">' + "".join(IMG.format(e="fitXY", s=f"gotas_{k:02d}") for k in range(12)) + "</ViewFlipper>",
  "fluida": desliza("lluvia_lejos", 1150, "lejos") + "\n    " + desliza("lluvia_cerca", 720, "cerca")}
for nombre, capa in CAPAS.items():
    open(nombre + ".xml", "w").write(f'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@android:id/background" android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/marco" android:clipToOutline="true">
  <FrameLayout android:id="@+id/todo" android:layout_width="match_parent" android:layout_height="match_parent">
    {IMG.format(e="fitXY", s="paisaje")}
    {capa}
    {IMG.format(e="fitXY", s="arquitectura")}
    <LinearLayout android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="horizontal" android:baselineAligned="false">
      <FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="68">
        <TextClock android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_gravity="center" android:layout_marginBottom="28dp" android:gravity="center" android:format12Hour="h:mm" android:format24Hour="HH:mm"
            android:fontFamily="sans-serif-condensed-light" android:textColor="#FFFFFF" android:textSize="82dp" android:includeFontPadding="false" android:maxLines="1" />
      </FrameLayout>
      <LinearLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="32" android:orientation="vertical" android:gravity="bottom" android:paddingStart="10dp" android:paddingEnd="12dp" android:paddingBottom="14dp">
        <TextView android:id="@+id/modo" android:layout_width="match_parent" android:layout_height="wrap_content" android:fontFamily="sans-serif-condensed" android:textColor="#FFFFFF" android:textSize="15dp" android:maxLines="3" />
      </LinearLayout>
    </LinearLayout>
  </FrameLayout>
</FrameLayout>
''')
for n, ms in (("lejos", 1150), ("cerca", 720)):
    for v, (x0, x1, y0, y1) in {"entra": (8.03, 0, -100, 0), "sale": (0, -8.03, 0, 100)}.items():
        open(f"{v}_{n}.xml", "w").write(f'<?xml version="1.0" encoding="utf-8"?>\n<translate xmlns:android="http://schemas.android.com/apk/res/android" android:duration="{ms}" android:fromXDelta="{x0}%" android:toXDelta="{x1}%" android:fromYDelta="{y0}%" android:toYDelta="{y1}%" android:interpolator="@android:anim/linear_interpolator" />\n')
