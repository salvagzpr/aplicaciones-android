package io.github.salvagzpr.logos;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Settings;
import android.os.Bundle;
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
import java.util.Map;

/** Todos los logos a la vista y un botón para ponerlos al día. */
public class Logos extends Activity {
    private static final String ACTUALIZAR = "io.github.salvagzpr.logos.ACTUALIZAR";
    private final List<View> logos = new ArrayList<>();
    private Luces luces;
    private Boton boton;
    private TextView estado;
    private TextView ayuda;
    private GridLayout rejilla;
    private LinearLayout copias;
    private boolean ocupado, abrir;
    private String descarga;

    @Override
    protected void onCreate(Bundle guardado) {
        super.onCreate(guardado);
        getWindow().setDecorFitsSystemWindows(false);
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

        copias = new LinearLayout(this);
        copias.setOrientation(LinearLayout.VERTICAL);
        columna.addView(copias);

        rejilla = new GridLayout(this);
        rejilla.setColumnCount(3);
        for (Catalogo.App a : pinta()) colores.add(a.barra);
        columna.addView(rejilla);

        ayuda = texto("", 16, false);
        ayuda.setPadding(dp(4), dp(28), dp(4), dp(16));
        columna.addView(ayuda);
        rueda.addView(columna);
        luces = new Luces(this, colores);
        raiz.addView(luces);
        raiz.addView(rueda);
        boton = new Boton(this);
        boton.setOnClickListener(v -> actualiza());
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
            actualiza();
        }
    }

    /** Al entrar, o al volver de instalar, se mira solo si hay algo nuevo: el botón ya dice qué hará. */
    @Override
    protected void onResume() {
        super.onResume();
        pintaCopias();
        if (!ocupado) busca(false);
    }

    private void reposo() {
        ocupado = false;
        boton.pon(descarga != null ? "Instalar logos nuevos" : "Actualizar logos", -1);
        int viejos = Catalogo.conMarca(this);
        ayuda.setText("Todas son una sola aplicación: si desinstala una, se van las " + logos.size()
                + ". Para quitar un icono, quítelo solo de la pantalla de inicio.\n\nSi un día faltan, se recuperan en "
                + "salvagzpr.github.io/logos\n\n" + (viejos > 0 ? "Quite de la pantalla de inicio los iconos con la marca en la esquina (" + viejos + "). " : "")
                + "Para poner un icono: abra el cajón de aplicaciones, manténgalo pulsado y arrástrelo a la pantalla.");
    }

    private void di(String t) { estado.setText(t); }

    private void actualiza() {
        if (descarga != null) abreDescarga();
        else if (ocupado) abrir = true;  // ya se está mirando: en cuanto acabe, se abre
        else busca(true);
    }

    private void abreDescarga() {
        di("En Chrome: acepte la descarga, pulse «Abrir» y «Actualizar». Los iconos cambian en su sitio.");
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(descarga)).setPackage("com.android.chrome"));
    }

    /** pedida: lo ha pulsado Salvador. Entonces se ve el giro y, si hay versión nueva, se abre la descarga. */
    private void busca(boolean pedida) {
        ocupado = true;
        abrir = pedida;
        if (pedida) {
            boton.pon("Buscando…", 60);
            gira();
        }
        new Thread(() -> {
            String dice, hallada = null;
            try {
                hallada = Catalogo.nueva(this);
                dice = hallada != null ? "Hay logos nuevos. Se instalan encima: no se borra nada."
                        : "Todos al día (versión " + Catalogo.instalada(this) + ").";
            } catch (java.net.UnknownHostException e) {
                dice = "No hay conexión a internet. No ha cambiado nada.";
            } catch (Exception e) {
                dice = "No se ha podido comprobar (" + e.getMessage() + "). No ha cambiado nada.";
            }
            String fin = dice, enlace = hallada;
            runOnUiThread(() -> {
                descarga = enlace;
                di(fin);
                reposo();
                if (abrir && descarga != null && !isFinishing()) abreDescarga();
                abrir = false;
            });
        }).start();
    }

    private List<Catalogo.App> pinta() {
        rejilla.removeAllViews();
        logos.clear();
        List<Catalogo.App> todas = Catalogo.todas(this);
        for (Catalogo.App a : todas) {
            View logo = logo(a);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            p.width = 0;
            p.topMargin = dp(18);
            rejilla.addView(logo, p);
            logos.add(logo);
        }
        return todas;
    }

    /** Un aviso por cada copia instalada aparte; lleva a su ficha, donde desinstalar quita solo esa. */
    private void pintaCopias() {
        copias.removeAllViews();
        Map<String, String> r = Catalogo.repetidas(this);
        if (r.isEmpty()) return;
        TextView t = texto("Estos iconos están repetidos: los instaló Chrome y su logo no se actualiza desde aquí. Toque uno y pulse "
                + "«Desinstalar»: solo se quita esa copia. Si Android ofrece borrar también los datos, no lo acepte.", 16, false);
        t.setPadding(0, dp(12), 0, dp(4));
        copias.addView(t);
        for (Map.Entry<String, String> e : r.entrySet()) {
            TextView b = texto("Quitar la copia de " + e.getValue() + "  →", 18, true);
            b.setTextColor(0xFFFFC857);
            b.setMinHeight(dp(52));
            b.setGravity(Gravity.CENTER_VERTICAL);
            b.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", e.getKey(), null))));
            copias.addView(b);
        }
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

    private View logo(Catalogo.App a) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView i = new ImageView(this);
        i.setImageDrawable(a.logo);
        l.addView(i, new LinearLayout.LayoutParams(dp(76), dp(76)));
        TextView t = texto(a.nombre, 14, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        l.addView(t);
        l.setOnClickListener(v -> startActivity(Catalogo.abre(this, a.actividad)));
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

    /** El botón se llena a medias mientras busca. */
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
