package io.github.salvagzpr.logos;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Drawable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import android.net.Uri;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Las aplicaciones que trae esta versión y la forma de saber si hay otra más nueva. */
final class Catalogo {
    static final String SITIO = "https://salvagzpr.github.io/";
    private static final String DESCARGAS =
            "https://github.com/salvagzpr/aplicaciones-android/releases/download/logos/";

    static final class App {
        String nombre, actividad, url;
        int barra;
        Drawable logo;
    }

    static List<App> todas(Context c) {
        List<App> r = new ArrayList<>();
        PackageManager pm = c.getPackageManager();
        try {
            for (ActivityInfo a : pm.getPackageInfo(c.getPackageName(),
                    PackageManager.GET_ACTIVITIES | PackageManager.GET_META_DATA).activities) {
                if (a.metaData == null || !a.metaData.containsKey("url")) continue;
                App x = new App();
                x.nombre = a.loadLabel(pm).toString();
                x.actividad = a.name;
                x.url = a.metaData.getString("url");
                x.barra = c.getColor(a.metaData.getInt("barra"));
                x.logo = a.loadIcon(pm);
                r.add(x);
            }
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
        return r;
    }

    /** La misma orden que da la pantalla de inicio: si la aplicación ya está abierta, solo se trae delante. */
    static Intent abre(Context c, String actividad) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(c, actividad))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }

    /** Iconos de la primera versión, a los que Android ponía una marca en la esquina. */
    static int conMarca(Context c) {
        return c.getSystemService(ShortcutManager.class).getShortcuts(ShortcutManager.FLAG_MATCH_PINNED).size();
    }

    /** Copias de estas mismas aplicaciones instaladas aparte desde Chrome: paquete y nombre. */
    static Map<String, String> repetidas(Context c) {
        Map<String, String> r = new LinkedHashMap<>();
        for (App a : todas(c)) {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(a.url)).addCategory(Intent.CATEGORY_BROWSABLE);
            for (ResolveInfo x : c.getPackageManager().queryIntentActivities(i, PackageManager.MATCH_ALL)) {
                String paquete = x.activityInfo.packageName;
                if (paquete.startsWith("org.chromium.webapk.")) r.put(paquete, a.nombre);
            }
        }
        return r;
    }

    static long instalada(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * La descarga de la versión nueva, o null si ya está puesta. Cada versión tiene su propio nombre de archivo:
     * con uno fijo, Chrome preguntaba si repetir la descarga y era fácil abrir la antigua, que no cambia nada.
     */
    static String nueva(Context c) throws Exception {
        HttpURLConnection red = (HttpURLConnection)
                new URL(DESCARGAS + "version.json?t=" + System.currentTimeMillis()).openConnection();
        red.setConnectTimeout(15000);
        red.setReadTimeout(20000);
        red.setUseCaches(false);
        try {
            if (red.getResponseCode() != 200) throw new IOException("respuesta " + red.getResponseCode());
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            try (InputStream e = red.getInputStream()) {
                for (int n; (n = e.read(b)) > 0 && s.size() < 100_000; ) s.write(b, 0, n);
            }
            JSONObject v = new JSONObject(new String(s.toByteArray(), StandardCharsets.UTF_8));
            if (v.getLong("numero") <= instalada(c)) return null;
            String archivo = v.optString("archivo", "logos.apk");
            if (!archivo.matches("logos[-0-9]*\\.apk")) throw new IOException("archivo desconocido");
            return DESCARGAS + archivo;
        } finally {
            red.disconnect();
        }
    }

    private Catalogo() {}
}
