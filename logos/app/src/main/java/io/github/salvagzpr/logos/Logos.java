package io.github.salvagzpr.logos;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ShortcutManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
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

/** Todos los logos a la vista y un botón para ponerlos al día. */
public class Logos extends Activity {
    private static final String ACTUALIZAR = "io.github.salvagzpr.logos.ACTUALIZAR";
    private static final String COLOCADO = "io.github.salvagzpr.logos.COLOCADO";
    private final List<View> logos = new ArrayList<>();
    private Luces luces;
    private Boton boton;
    private TextView estado;
    private TextView poner;
    private GridLayout rejilla;
    private boolean ocupado;
    private boolean poniendo;

    /** La pantalla de inicio avisa de que ha colocado uno: se sigue con el siguiente. */
    private final BroadcastReceiver colocado = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            poniendo = true;
            if (hasWindowFocus()) boton.postDelayed(Logos.this::sigue, 300);
        }
    };

    @Override
    protected void onCreate(Bundle guardado) {
        super.onCreate(guardado);
        getWindow().setDecorFitsSystemWindows(false);
        registerReceiver(colocado, new IntentFilter(COLOCADO), RECEIVER_NOT_EXPORTED);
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

        rejilla = new GridLayout(this);
        rejilla.setColumnCount(3);
        for (Catalogo.App a : pinta()) colores.add(a.barra);
        columna.addView(rejilla);

        poner = texto("", 17, true);
        poner.setGravity(Gravity.CENTER);
        poner.setPadding(dp(12), dp(28), dp(12), dp(16));
        poner.setOnClickListener(v -> pon());
        columna.addView(poner);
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

    @Override
    protected void onResume() {
        super.onResume();
        if (!ocupado) reposo();
    }

    @Override
    public void onWindowFocusChanged(boolean conFoco) {
        super.onWindowFocusChanged(conFoco);
        if (conFoco) boton.postDelayed(this::sigue, 300);
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(colocado);
        super.onDestroy();
    }

    private void reposo() {
        ocupado = false;
        boton.pon("Actualizar logos", -1);
        int faltan = faltan().size();
        poner.setText(faltan == 0 ? "Todos están en la pantalla de inicio"
                : "Poner en la pantalla de inicio (" + faltan + ")");
        poner.setClickable(faltan > 0);
        if (estado.length() == 0) di("Los logos que ponga desde aquí cambian con el botón, sin instalar nada.");
    }

    private void di(String t) { estado.setText(t); }

    private void actualiza() {
        if (ocupado) return;
        ocupado = true;
        boton.pon("Actualizando…", 60);
        gira();
        new Thread(() -> {
            String dice;
            try {
                List<String> cambiadas = Catalogo.actualiza(this);
                dice = cambiadas.isEmpty() ? "Ya estaban todos al día." : "Al día: " + String.join(", ", cambiadas) + ".";
            } catch (java.net.UnknownHostException e) {
                dice = "No hay conexión a internet. No ha cambiado nada.";
            } catch (Exception e) {
                dice = "No se ha podido actualizar (" + e.getMessage() + "). No ha cambiado nada.";
            }
            String fin = dice;
            runOnUiThread(() -> {
                di(fin);
                pinta();
                reposo();
            });
        }).start();
    }

    private List<Catalogo.App> faltan() {
        List<Catalogo.App> r = Catalogo.todas(this);
        List<String> puestas = Catalogo.puestas(this);
        r.removeIf(a -> puestas.contains(a.id));
        return r;
    }

    private void sigue() {
        if (poniendo) pon();
    }

    /** De uno en uno, porque Android pide confirmar cada acceso. */
    private void pon() {
        poniendo = false;
        reposo();
        ShortcutManager inicio = getSystemService(ShortcutManager.class);
        List<Catalogo.App> faltan = faltan();
        if (faltan.isEmpty()) {
            di("Todos están en la pantalla de inicio.");
            return;
        }
        if (!inicio.isRequestPinShortcutSupported()) {
            di("Esta pantalla de inicio no admite accesos puestos por una aplicación.");
            return;
        }
        PendingIntent aviso = PendingIntent.getBroadcast(this, 1, new Intent(COLOCADO).setPackage(getPackageName()),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        inicio.requestPinShortcut(Catalogo.acceso(this, faltan.get(0)), aviso.getIntentSender());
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
        l.setOnClickListener(v -> startActivity(Catalogo.abre(this, a.actividad, a.url, a.barra)));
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
