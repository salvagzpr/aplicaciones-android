package io.github.salvagzpr.logos;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.JSONObject;

/** Descarga la última versión publicada en GitHub y se la entrega a Android para que la instale. */
final class Actualizador {
    static final String LOGOS = "logos";
    static final String AURICULARES = "auriculares";
    private static final String BASE = "https://github.com/salvagzpr/aplicaciones-android/releases/download/";

    interface Avance { void va(int porCiento); }

    static String paquete(String cual) { return "io.github.salvagzpr." + cual; }

    static long instalada(Context c, String cual) {
        try {
            return c.getPackageManager().getPackageInfo(paquete(cual), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    /** Lo publicado, o null si ya está al día. */
    static JSONObject nueva(Context c, String cual) throws Exception {
        HttpURLConnection red = abre(BASE + cual + "/version.json?t=" + System.currentTimeMillis());
        try (InputStream e = red.getInputStream()) {
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            copia(e, s, null, 0);
            JSONObject v = new JSONObject(s.toString(StandardCharsets.UTF_8.name()));
            return v.getLong("numero") > instalada(c, cual) ? v : null;
        } finally {
            red.disconnect();
        }
    }

    static void instala(Context c, String cual, JSONObject v, Avance avance) throws Exception {
        File archivo = new File(c.getCacheDir(), cual + ".apk");
        HttpURLConnection red = abre(BASE + cual + "/" + cual + ".apk?n=" + v.getLong("numero"));
        MessageDigest suma = MessageDigest.getInstance("SHA-256");
        try (InputStream e = new java.security.DigestInputStream(red.getInputStream(), suma);
                OutputStream s = new FileOutputStream(archivo)) {
            copia(e, s, avance, v.getLong("tamano"));
        } finally {
            red.disconnect();
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : suma.digest()) hex.append(String.format("%02x", b));
        if (!hex.toString().equals(v.getString("sha256"))) throw new IOException("La descarga ha llegado incompleta");

        PackageInstaller instalador = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        p.setAppPackageName(paquete(cual));
        p.setSize(archivo.length());
        // si ya está instalada, Android la cambia sin preguntar
        p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = instalador.createSession(p);
        try (PackageInstaller.Session sesion = instalador.openSession(id)) {
            try (InputStream e = new FileInputStream(archivo);
                    OutputStream s = sesion.openWrite("apk", 0, archivo.length())) {
                copia(e, s, null, 0);
                sesion.fsync(s);
            }
            Intent aviso = new Intent(c, Resultado.class).putExtra("cual", cual);
            sesion.commit(PendingIntent.getBroadcast(c, id, aviso,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE).getIntentSender());
        }
        archivo.delete();
    }

    private static HttpURLConnection abre(String url) throws IOException {
        HttpURLConnection red = (HttpURLConnection) new URL(url).openConnection();
        red.setConnectTimeout(15000);
        red.setReadTimeout(30000);
        red.setUseCaches(false);
        if (red.getResponseCode() != 200) throw new IOException("GitHub ha respondido " + red.getResponseCode());
        return red;
    }

    private static void copia(InputStream e, OutputStream s, Avance avance, long total) throws IOException {
        byte[] b = new byte[65536];
        long van = 0;
        for (int n; (n = e.read(b)) > 0; ) {
            s.write(b, 0, n);
            van += n;
            if (avance != null && total > 0) avance.va((int) Math.min(100, van * 100 / total));
        }
    }

    private Actualizador() {}
}
