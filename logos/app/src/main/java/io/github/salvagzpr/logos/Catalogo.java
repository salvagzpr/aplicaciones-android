package io.github.salvagzpr.logos;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Las aplicaciones y sus logos. Salen de la propia aplicación y, si ya se han actualizado, de lo último
 * que se leyó en sus webs. Cambiar un logo no instala nada: Android deja a una aplicación cambiar el
 * dibujo de los accesos que ella misma ha puesto en la pantalla de inicio.
 */
final class Catalogo {
    static final String SITIO = "https://salvagzpr.github.io/";
    private static final String LISTA =
            "https://raw.githubusercontent.com/salvagzpr/aplicaciones-android/main/logos/aplicaciones.json";
    private static final int LADO = 432;
    private static final int DIBUJO = 330;

    static final class App {
        String id, nombre, url, actividad;
        int barra, fondo;
        Drawable logo;
        Icon icono;
    }

    static List<App> todas(Context c) {
        Map<String, App> r = new LinkedHashMap<>();
        PackageManager pm = c.getPackageManager();
        try {
            for (ActivityInfo a : pm.getPackageInfo(c.getPackageName(),
                    PackageManager.GET_ACTIVITIES | PackageManager.GET_META_DATA).activities) {
                if (a.metaData == null || !a.metaData.containsKey("url")) continue;
                App x = new App();
                x.url = a.metaData.getString("url");
                x.id = id(x.url);
                x.nombre = a.loadLabel(pm).toString();
                x.actividad = a.name;
                x.barra = c.getColor(a.metaData.getInt("barra"));
                x.fondo = x.barra;
                x.logo = a.loadIcon(pm);
                x.icono = Icon.createWithResource(c, a.getIconResource());
                r.put(x.id, x);
            }
            JSONArray leidas = new JSONArray(datos(c).getString("apps", "[]"));
            for (int i = 0; i < leidas.length(); i++) {
                JSONObject o = leidas.getJSONObject(i);
                Bitmap b = BitmapFactory.decodeFile(archivo(c, o.getString("id")).getPath());
                if (b == null) continue;
                App x = r.get(o.getString("id"));
                if (x == null) {
                    x = new App();
                    x.id = o.getString("id");
                    x.url = SITIO + x.id + "/";
                    x.actividad = Abre.class.getName();
                    r.put(x.id, x);
                }
                x.nombre = o.getString("nombre");
                x.barra = o.getInt("barra");
                x.fondo = o.getInt("fondo");
                x.logo = new AdaptiveIconDrawable(new ColorDrawable(x.fondo), new BitmapDrawable(c.getResources(), b));
                x.icono = Icon.createWithAdaptiveBitmap(b);
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return new ArrayList<>(r.values());
    }

    static ShortcutInfo acceso(Context c, App a) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(a.url), c, Entra.class)
                .putExtra("actividad", a.actividad).putExtra("barra", a.barra);
        return new ShortcutInfo.Builder(c, a.id).setShortLabel(a.nombre).setIcon(a.icono).setIntent(i).build();
    }

    /** Siempre la misma orden: si la aplicación ya está abierta, solo se trae delante. */
    static Intent abre(Context c, String actividad, String url, int barra) {
        boolean otra = actividad.equals(Abre.class.getName());
        Intent i = new Intent(otra ? Intent.ACTION_VIEW : Intent.ACTION_MAIN)
                .setComponent(new ComponentName(c, actividad)).putExtra("barra", barra)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | (otra ? Intent.FLAG_ACTIVITY_NEW_DOCUMENT : 0));
        return otra ? i.setData(Uri.parse(url)) : i;
    }

    static List<String> puestas(Context c) {
        List<String> r = new ArrayList<>();
        for (ShortcutInfo s : c.getSystemService(ShortcutManager.class).getShortcuts(ShortcutManager.FLAG_MATCH_PINNED)) {
            r.add(s.getId());
        }
        return r;
    }

    /** Lee las webs, guarda lo que haya cambiado y repinta los accesos. Devuelve los nombres cambiados. */
    static synchronized List<String> actualiza(Context c) throws Exception {
        JSONArray lista = new JSONObject(texto(LISTA)).getJSONArray("aplicaciones");
        SharedPreferences datos = datos(c);
        JSONArray nuevas = new JSONArray();
        Map<String, JSONObject> antes = new LinkedHashMap<>();
        JSONArray viejas = new JSONArray(datos.getString("apps", "[]"));
        for (int i = 0; i < viejas.length(); i++) {
            antes.put(viejas.getJSONObject(i).getString("id"), viejas.getJSONObject(i));
        }
        List<String> cambiadas = new ArrayList<>();
        int fallos = 0;
        for (int i = 0; i < lista.length(); i++) {
            String id = lista.getJSONObject(i).getString("repo");
            JSONObject vieja = antes.get(id);
            try {
                JSONObject m = manifiesto(id);
                byte[] png = baja(new URL(new URL(SITIO + id + "/"), logo(m)).toString());
                JSONObject o = new JSONObject().put("id", id).put("nombre", m.getString("name"))
                        .put("barra", color(m.optString("theme_color")))
                        .put("fondo", color(m.optString("background_color"))).put("suma", suma(png));
                if (vieja == null || !vieja.toString().equals(o.toString())) {
                    guarda(c, id, png);
                    cambiadas.add(o.getString("nombre"));
                }
                nuevas.put(o);
            } catch (Exception e) {
                // una web que falla no estropea las demás: se queda con el logo que tenía
                fallos++;
                if (vieja != null) nuevas.put(vieja);
            }
        }
        if (fallos == lista.length()) throw new IOException("ninguna web ha respondido");
        datos.edit().putString("apps", nuevas.toString()).putLong("cuando", System.currentTimeMillis()).apply();
        List<ShortcutInfo> accesos = new ArrayList<>();
        List<String> puestas = puestas(c);
        for (App a : todas(c)) if (puestas.contains(a.id)) accesos.add(acceso(c, a));
        if (!accesos.isEmpty()) c.getSystemService(ShortcutManager.class).updateShortcuts(accesos);
        return cambiadas;
    }

    /** Una vez al día, al abrir cualquiera de las aplicaciones: así los logos se ponen al día solos. */
    static void siToca(Context c) {
        Context app = c.getApplicationContext();
        if (System.currentTimeMillis() - datos(app).getLong("cuando", 0) < 20 * 3600_000L) return;
        new Thread(() -> {
            try {
                actualiza(app);
            } catch (Exception e) {
                // sin red: se intentará en la próxima apertura
            }
        }).start();
    }

    private static JSONObject manifiesto(String id) throws Exception {
        try {
            return new JSONObject(texto(SITIO + id + "/manifest.json"));
        } catch (IOException e) {
            return new JSONObject(texto(SITIO + id + "/manifest.webmanifest"));
        }
    }

    private static String logo(JSONObject m) throws Exception {
        JSONArray l = m.getJSONArray("icons");
        String r = null;
        for (int i = 0; i < l.length(); i++) {
            JSONObject o = l.getJSONObject(i);
            if (!o.optString("sizes").contains("512") || !o.getString("src").contains(".png")) continue;
            if (r == null || o.optString("purpose").contains("maskable")) r = o.getString("src");
        }
        if (r == null) throw new IOException("sin logo de 512");
        return r;
    }

    /** El dibujo web en el formato de Android: la zona segura de uno cae en la del otro. */
    private static void guarda(Context c, String id, byte[] png) throws IOException {
        Bitmap web = BitmapFactory.decodeByteArray(png, 0, png.length);
        if (web == null) throw new IOException("logo ilegible");
        Bitmap b = Bitmap.createBitmap(LADO, LADO, Bitmap.Config.ARGB_8888);
        Canvas z = new Canvas(b);
        z.drawColor(web.getPixel(web.getWidth() / 2, 6) | 0xFF000000);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        z.drawBitmap(web, null, new RectF(0, 0, LADO, LADO), p);
        float m = (LADO - DIBUJO) / 2f;
        z.drawBitmap(web, null, new RectF(m, m, LADO - m, LADO - m), p);
        try (FileOutputStream s = new FileOutputStream(archivo(c, id))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, s);
        }
    }

    private static int color(String s) {
        try {
            return Color.parseColor(s.length() == 4
                    ? "#" + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2) + s.charAt(3) + s.charAt(3) : s);
        } catch (Exception e) {
            return 0xFF101418;
        }
    }

    private static String id(String url) { return url.substring(SITIO.length()).replace("/", ""); }

    private static File archivo(Context c, String id) {
        File d = new File(c.getFilesDir(), "logos");
        d.mkdirs();
        return new File(d, id.replaceAll("[^a-zA-Z0-9-]", "") + ".png");
    }

    private static SharedPreferences datos(Context c) { return c.getSharedPreferences("logos", Context.MODE_PRIVATE); }

    private static String suma(byte[] b) throws Exception {
        StringBuilder r = new StringBuilder();
        for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) r.append(String.format("%02x", x));
        return r.toString();
    }

    private static String texto(String url) throws IOException { return new String(baja(url), StandardCharsets.UTF_8); }

    private static byte[] baja(String url) throws IOException {
        String fresca = url + (url.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
        HttpURLConnection red = (HttpURLConnection) new URL(fresca).openConnection();
        red.setConnectTimeout(15000);
        red.setReadTimeout(20000);
        red.setUseCaches(false);
        try {
            if (red.getResponseCode() != 200) throw new IOException("respuesta " + red.getResponseCode());
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            byte[] b = new byte[32768];
            try (InputStream e = red.getInputStream()) {
                for (int n; (n = e.read(b)) > 0; ) {
                    s.write(b, 0, n);
                    if (s.size() > 8_000_000) throw new IOException("demasiado grande");
                }
            }
            return s.toByteArray();
        } finally {
            red.disconnect();
        }
    }

    private Catalogo() {}
}
