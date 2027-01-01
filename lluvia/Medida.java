package io.github.salvagzpr.lluvia;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mide la corriente de la batería con el widget a la vista. El orden es simétrico (quieta, fotogramas, fluida,
 * fluida, fotogramas, quieta) para que una subida o bajada lenta del consumo se reparta por igual entre los tres.
 * Servicio corto: Android lo limita a unos 3 minutos, por eso son 6 tramos de 26 segundos.
 */
public class Medida extends Service {
    static final int[] ORDEN = {0, 1, 2, 2, 1, 0};
    static final int TRAMO = 26, DESCARTE = 7;   // segundos; al empezar cada tramo el lector aún arrastra el anterior
    static volatile boolean midiendo;
    private final Handler reloj = new Handler(Looper.getMainLooper());
    private final List<List<Double>> datos = new ArrayList<>();
    private int segundo;
    private BatteryManager bateria;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int f, int id) {
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("medida", "Medición", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "medida").setSmallIcon(R.drawable.icono).setContentTitle("Midiendo la batería").build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE);
        if (midiendo) return START_NOT_STICKY;
        midiendo = true; segundo = 0; datos.clear();
        for (int k = 0; k < 3; k++) datos.add(new ArrayList<>());
        bateria = getSystemService(BatteryManager.class);
        reloj.post(this::paso);
        return START_NOT_STICKY;
    }

    private void paso() {
        int tramo = segundo / TRAMO, dentro = segundo % TRAMO;
        if (tramo >= ORDEN.length) { acaba(null); return; }
        if (enchufado(this)) { acaba("El móvil está cargando. Desenchúfelo y repita."); return; }
        if (!getSystemService(PowerManager.class).isInteractive()) { acaba("La pantalla se apagó durante la medición. Repita sin que se apague."); return; }
        if (dentro == 0) Widget.pinta(this, ORDEN[tramo], "Midiendo " + (tramo + 1) + " de " + ORDEN.length);
        else if (dentro >= DESCARTE) {
            long a = bateria.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (a != Long.MIN_VALUE && a != 0) datos.get(ORDEN[tramo]).add(Math.abs((double) a));
        }
        segundo++;
        reloj.postDelayed(this::paso, 1000);
    }

    private void acaba(String error) {
        reloj.removeCallbacksAndMessages(null);
        SharedPreferences.Editor e = getSharedPreferences("prueba", 0).edit();
        if (error == null) for (List<Double> d : datos) if (d.size() < 20) error = "El móvil no ha dado lecturas suficientes de la batería.";
        // Una lectura que no cambia nunca no mide nada: mejor decirlo que dar un «gasta poco» falso.
        if (error == null && dispersion(datos.get(0)) == 0 && dispersion(datos.get(1)) == 0 && dispersion(datos.get(2)) == 0)
            error = "El móvil da siempre la misma lectura de batería: así no se puede medir.";
        if (error != null) e.putString("error", error);
        else {
            // La norma de Android son microamperios, pero algunos Samsung responden en miliamperios.
            double u = media(datos.get(0)) > 10000 ? 1000 : 1;
            e.remove("error");
            for (int k = 0; k < 3; k++) e.putFloat("ma" + k, (float) (media(datos.get(k)) / u)).putFloat("ruido" + k, (float) (dispersion(datos.get(k)) / u));
            e.putFloat("capacidad", (float) capacidad()).putLong("fecha", System.currentTimeMillis());
        }
        e.apply();
        midiendo = false;
        Widget.pinta(this, getSharedPreferences("prueba", 0).getInt("modo", Widget.FLUIDA), "Terminado. Toque para ver");
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf();
    }

    @Override public void onTimeout(int id) { acaba("Android ha cortado la medición por tiempo. Repita."); }
    @Override public void onDestroy() { reloj.removeCallbacksAndMessages(null); midiendo = false; super.onDestroy(); }

    static boolean enchufado(Context c) {
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    /** Capacidad en mAh deducida de la carga que queda y su porcentaje; 0 si el móvil no la da. */
    private double capacidad() {
        double carga = bateria.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) / 1000.0;
        int pct = bateria.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        double c = pct > 0 ? carga * 100 / pct : 0;
        return c > 1500 && c < 9000 ? c : 0;
    }

    /** Media sin el 10 % más alto ni el más bajo: un pico de otra aplicación no decide el resultado. */
    private static double media(List<Double> d) {
        List<Double> o = new ArrayList<>(d); Collections.sort(o);
        int q = o.size() / 10; double s = 0;
        for (double x : o.subList(q, o.size() - q)) s += x;
        return s / (o.size() - 2 * q);
    }

    /** Error típico de la media. */
    private static double dispersion(List<Double> d) {
        double m = media(d), s = 0;
        for (double x : d) s += (x - m) * (x - m);
        return Math.sqrt(s / d.size()) / Math.sqrt(d.size());
    }
}
