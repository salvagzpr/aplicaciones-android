package io.github.salvagzpr.logos;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/** Todos los logos a la vista y un botón para ponerlos al día. */
public class Logos extends Activity {
    private static final String ACTUALIZAR = "io.github.salvagzpr.logos.ACTUALIZAR";
    private final List<View> logos = new ArrayList<>();
    private Luces luces;
    private Boton boton;
    private TextView estado;
    private TextView auriculares;
    private boolean ocupado;
    private String pendiente;

    @Override
    protected void onCreate(Bundle guardado) {
        super.onCreate(guardado);
        getWindow().setDecorFitsSystemWindows(false);
        Resultado.pantalla = this;
        FrameLayout raiz = new FrameLayout(this);
        List<Integer> colores = new ArrayList<>();
        ScrollView rueda = new ScrollView(this);
        rueda.setClipToPadding(false);
        rueda.setVerticalScrollBarEnabled(false);
        LinearLayout columna = new LinearLayout(this);
        columna.setOrientation(LinearLayout.VERTICAL);
        columna.addView(texto("Logos", 40, true));
        estado = texto("", 16, false);
        estado.setMinLines(2);
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        columna.addView(estado);

        GridLayout rejilla = new GridLayout(this);
        rejilla.setColumnCount(3);
        for (ActivityInfo a : actividades()) {
            colores.add(getColor(a.metaData.getInt("barra")));
            View logo = logo(a);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            p.width = 0;
            p.topMargin = dp(18);
            rejilla.addView(logo, p);
            logos.add(logo);
        }
        columna.addView(rejilla);

        auriculares = texto("", 16, true);
        auriculares.setGravity(Gravity.CENTER);
        auriculares.setPadding(dp(12), dp(28), dp(12), dp(16));
        auriculares.setOnClickListener(v -> comprueba(true));
        columna.addView(auriculares);
        rueda.addView(columna);
        luces = new Luces(this, colores);
        raiz.addView(luces);
        raiz.addView(rueda);
        boton = new Boton(this);
        boton.setOnClickListener(v -> comprueba(false));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, dp(68), Gravity.BOTTOM);
        raiz.addView(boton, p);
        raiz.setOnApplyWindowInsetsListener((v, i) -> {
            android.graphics.Insets b = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            rueda.setPadding(b.left + dp(20), b.top + dp(24), b.right + dp(20), b.bottom + dp(110));
            p.setMargins(b.left + dp(20), 0, b.right + dp(20), b.bottom + dp(18));
            boton.setLayoutParams(p);
            return i;
        });
        setContentView(raiz);
        reposo();
        Nocturno.programa(this);
        if (guardado == null) pedido(getIntent());
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        pedido(i);
    }

    /** Se llega con la orden dada desde la pulsación larga en un logo o desde «Mis aplicaciones». */
    private void pedido(Intent i) {
        if (ACTUALIZAR.equals(i.getAction()) || (i.getData() != null && "logos".equals(i.getData().getScheme()))) {
            comprueba(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Resultado.pantalla = this;
        if (pendiente != null && getPackageManager().canRequestPackageInstalls()) {
            boolean soloAuriculares = pendiente.equals(Actualizador.AURICULARES);
            pendiente = null;
            comprueba(soloAuriculares);
        }
    }

    @Override
    protected void onDestroy() {
        if (Resultado.pantalla == this) Resultado.pantalla = null;
        super.onDestroy();
    }

    private void reposo() {
        ocupado = false;
        boton.pon("Actualizar logos", -1);
        long a = Actualizador.instalada(this, Actualizador.AURICULARES);
        auriculares.setText(a == 0 ? "Instalar también Auriculares" : "Auriculares instalada: se actualiza con este mismo botón");
        auriculares.setClickable(a == 0);
        if (estado.length() == 0) di("Un toque y todos los logos quedan como la última versión publicada.");
    }

    private void di(String t) { estado.setText(t); }

    private void comprueba(boolean soloAuriculares) {
        if (ocupado) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            pendiente = soloAuriculares ? Actualizador.AURICULARES : Actualizador.LOGOS;
            di("Solo esta vez: active «Permitir de esta fuente» y vuelva atrás.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        ocupado = true;
        boton.pon("Buscando…", 0);
        gira();
        new Thread(() -> {
            try {
                JSONObject a = soloAuriculares || Actualizador.instalada(this, Actualizador.AURICULARES) > 0
                        ? Actualizador.nueva(this, Actualizador.AURICULARES) : null;
                if (a != null) baja(Actualizador.AURICULARES, a, "Auriculares");
                JSONObject l = soloAuriculares ? null : Actualizador.nueva(this, Actualizador.LOGOS);
                if (l != null) baja(Actualizador.LOGOS, l, "Logos nuevos");
                if (a == null && l == null) {
                    runOnUiThread(() -> { di("Ya está todo al día."); reposo(); });
                }
            } catch (Exception e) {
                runOnUiThread(() -> {
                    di("No se ha podido actualizar: " + e.getMessage() + ". Compruebe la conexión y vuelva a tocar.");
                    reposo();
                });
            }
        }).start();
    }

    private void baja(String cual, JSONObject v, String nombre) throws Exception {
        Actualizador.instala(this, cual, v, x -> runOnUiThread(() -> boton.pon(nombre + ": " + x + " %", x)));
        runOnUiThread(() -> {
            boton.pon("Instalando…", 100);
            di(cual.equals(Actualizador.LOGOS)
                    ? "Poniendo los logos nuevos. Esta pantalla se cerrará sola al terminar."
                    : "Instalando Auriculares…");
        });
    }

    void resultado(String cual, int codigo, String mensaje) {
        if (codigo == PackageInstaller.STATUS_SUCCESS) di("Hecho.");
        else if (codigo == PackageInstaller.STATUS_FAILURE_ABORTED) di("Instalación cancelada. No ha cambiado nada.");
        else di("Android no ha dejado instalarla (" + mensaje + "). No ha cambiado nada.");
        reposo();
    }

    private void gira() {
        for (int i = 0; i < logos.size(); i++) {
            ObjectAnimator o = ObjectAnimator.ofFloat(logos.get(i), "rotationY", 0f, 360f);
            o.setDuration(900);
            o.setStartDelay(i * 60L);
            o.setInterpolator(new OvershootInterpolator(0.8f));
            o.start();
        }
    }

    private List<ActivityInfo> actividades() {
        List<ActivityInfo> r = new ArrayList<>();
        try {
            for (ActivityInfo a : getPackageManager().getPackageInfo(
                    getPackageName(), PackageManager.GET_ACTIVITIES | PackageManager.GET_META_DATA).activities) {
                if (a.metaData != null && a.metaData.containsKey("url")) r.add(a);
            }
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
        return r;
    }

    private View logo(ActivityInfo a) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView i = new ImageView(this);
        i.setImageDrawable(a.loadIcon(getPackageManager()));
        l.addView(i, new LinearLayout.LayoutParams(dp(76), dp(76)));
        TextView t = texto(a.loadLabel(getPackageManager()).toString(), 14, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        l.addView(t);
        l.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER).setClassName(this, a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
        return l;
    }

    private TextView texto(String s, int tamano, boolean fuerte) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, tamano);
        if (fuerte) t.setTypeface(Typeface.create(Typeface.SANS_SERIF, 700, false));
        return t;
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    /** Fondo: una luz del color de cada aplicación, moviéndose despacio. */
    private static final class Luces extends View {
        private final List<Integer> colores;
        private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);

        Luces(Context c, List<Integer> colores) {
            super(c);
            this.colores = colores;
        }

        @Override
        protected void onDraw(Canvas z) {
            float w = getWidth(), h = getHeight(), t = System.currentTimeMillis() % 3600000 / 1000f;
            for (int i = 0; i < colores.size(); i++) {
                double g = i * 2.4 + t * (0.05 + 0.011 * (i % 4));
                float x = w * (0.5f + 0.5f * (float) Math.cos(g)), y = h * (0.5f + 0.48f * (float) Math.sin(g * 0.8 + i));
                int c = colores.get(i);
                pintura.setShader(new RadialGradient(x, y, w * 0.6f,
                        Color.argb(105, Color.red(c), Color.green(c), Color.blue(c)), Color.TRANSPARENT, Shader.TileMode.CLAMP));
                z.drawCircle(x, y, w * 0.6f, pintura);
            }
            z.drawColor(0x55000000);
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) postInvalidateDelayed(40);
        }
    }

    /** El botón se va llenando mientras descarga. */
    private static final class Boton extends View {
        private final Paint fondo = new Paint(Paint.ANTI_ALIAS_FLAG), letra = new Paint(Paint.ANTI_ALIAS_FLAG);
        private String texto = "";
        private int van = -1;

        Boton(Context c) {
            super(c);
            setClickable(true);
            setFocusable(true);
            letra.setColor(Color.WHITE);
            letra.setTextAlign(Paint.Align.CENTER);
            letra.setTypeface(Typeface.create(Typeface.SANS_SERIF, 700, false));
            letra.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 20, getResources().getDisplayMetrics()));
        }

        void pon(String t, int porCiento) {
            texto = t;
            van = porCiento;
            setContentDescription(t);
            invalidate();
        }

        @Override
        public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }

        @Override
        protected void onDraw(Canvas z) {
            float w = getWidth(), h = getHeight();
            RectF r = new RectF(0, 0, w, h);
            fondo.setShader(null);
            fondo.setColor(0xFF20263E);
            z.drawRoundRect(r, h / 2, h / 2, fondo);
            fondo.setShader(new LinearGradient(0, 0, w, h, new int[] {0xFFE0402F, 0xFFB4307A, 0xFF4A3FD0}, null, Shader.TileMode.CLAMP));
            z.save();
            z.clipRect(0, 0, van < 0 ? w : w * van / 100f, h);
            z.drawRoundRect(r, h / 2, h / 2, fondo);
            z.restore();
            if (isPressed()) {
                fondo.setShader(null);
                fondo.setColor(0x33FFFFFF);
                z.drawRoundRect(r, h / 2, h / 2, fondo);
            }
            z.drawText(texto, w / 2, h / 2 - (letra.ascent() + letra.descent()) / 2, letra);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }
    }
}
