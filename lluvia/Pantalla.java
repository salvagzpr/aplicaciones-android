package io.github.salvagzpr.lluvia;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/** Poner el widget, elegir cómo llueve y medir lo que gasta. */
public class Pantalla extends Activity {
    private static final double LIMITE = 1.0;   // % de batería al día que se acepta con una hora de pantalla de inicio a la vista

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.pantalla);
        findViewById(R.id.poner).setOnClickListener(v -> {
            AppWidgetManager m = getSystemService(AppWidgetManager.class);
            if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, Widget.class), null, null))
                avisa("Añádalo a mano: mantenga pulsada la pantalla de inicio y busque «Prueba de lluvia» en Widgets.");
        });
        int[] botones = {R.id.quieta, R.id.rafagas, R.id.gotas, R.id.luz};
        for (int k = 0; k < 4; k++) { final int modo = k; findViewById(botones[k]).setOnClickListener(v -> { getSharedPreferences("prueba", 0).edit().putInt("forma", modo).apply(); Widget.pinta(this, modo, null); muestra(); }); }
        findViewById(R.id.medir).setOnClickListener(v -> {
            if (Medida.midiendo) { aInicio(); return; }
            if (!Widget.puesto(this)) { avisa("Primero ponga el widget en la pantalla de inicio."); return; }
            if (Medida.enchufado(this)) { avisa("Desenchufe el móvil: cargando no se puede medir."); return; }
            startForegroundService(new Intent(this, Medida.class));
            aInicio();
        });
    }

    @Override protected void onResume() { super.onResume(); muestra(); }

    private void aInicio() { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    private void avisa(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    private void muestra() {
        SharedPreferences p = getSharedPreferences("prueba", 0);
        int modo = p.getInt("forma", Widget.RAFAGAS);
        int[] botones = {R.id.quieta, R.id.rafagas, R.id.gotas, R.id.luz};
        for (int k = 0; k < 4; k++) { TextView t = findViewById(botones[k]); t.setSelected(k == modo); t.setAlpha(k == modo ? 1f : .6f); }
        TextView r = findViewById(R.id.resultado);
        r.setVisibility(View.VISIBLE);
        if (Medida.midiendo) { r.setText("Midiendo. Vuelva a la pantalla de inicio y deje el widget a la vista."); return; }
        if (p.contains("error")) { r.setText(p.getString("error", "")); return; }
        if (!p.contains("medido4")) { r.setText("Sin medir todavía."); return; }
        float base = p.getFloat("ma0", 0), cap = p.getFloat("capacidad", 0); boolean supuesta = cap == 0; if (supuesta) cap = 4000;
        StringBuilder s = new StringBuilder(String.format(Locale.forLanguageTag("es-ES"), "Quieta: %.0f mA\n", base));
        for (int k = 1; k < 4; k++) {
            double mas = p.getFloat("ma" + k, 0) - base, ruido = 2 * Math.hypot(p.getFloat("ruido0", 0), p.getFloat("ruido" + k, 0)), dia = mas / cap * 100;
            s.append(String.format(Locale.forLanguageTag("es-ES"), "\n%s: %+.0f mA (margen ±%.0f)\n%.2f %% de batería por hora a la vista. ", Widget.NOMBRES[k], mas, ruido, Math.max(0, dia)));
            s.append(mas + ruido <= LIMITE * cap / 100 ? "Gasta poco.\n" : mas - ruido > LIMITE * cap / 100 ? "Gasta demasiado.\n" : "Dudoso: conviene repetir.\n");
        }
        s.append(String.format(Locale.forLanguageTag("es-ES"), "\nLímite: %.0f %% por cada hora mirando la pantalla de inicio. Batería %s: %.0f mAh.", LIMITE, supuesta ? "supuesta" : "calculada", cap));
        r.setText(s);
    }
}
