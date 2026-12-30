package io.github.salvagzpr.logos;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.trusted.TrustedWebActivityIntentBuilder;
import androidx.browser.trusted.sharing.ShareData;
import com.google.androidbrowserhelper.trusted.QualityEnforcer;
import com.google.androidbrowserhelper.trusted.SharedPreferencesTokenStore;
import com.google.androidbrowserhelper.trusted.SharingUtils;
import com.google.androidbrowserhelper.trusted.TwaLauncher;

/**
 * Abre una de las aplicaciones web a pantalla completa, siempre con Chrome: es donde están guardados los
 * datos, así que se ve exactamente lo mismo que en la aplicación instalada desde el navegador.
 */
public abstract class Web extends Activity {
    private static final String ABIERTA = "abierta";
    private TwaLauncher lanzador;
    private boolean abierta;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        if (estado != null && estado.getBoolean(ABIERTA)) {
            finish();
            return;
        }
        boolean compartido = SharingUtils.isShareIntent(getIntent());
        if (compartido && !isTaskRoot() && (getIntent().getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) == 0) {
            // viene de otra aplicación: se pasa a la tarea propia para no quedarse dentro de ella
            startActivity(new Intent(getIntent()).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION));
            finish();
            return;
        }
        abreWeb();
    }

    /** Conectar con Chrome tarda un momento, y la web se abre al terminar. */
    private void abreWeb() {
        boolean compartido = SharingUtils.isShareIntent(getIntent());
        try {
            Bundle datos = getPackageManager().getActivityInfo(
                    new ComponentName(this, getClass()), PackageManager.GET_META_DATA).metaData;
            String url = datos.getString("url");
            int barra = getColor(datos.getInt("barra"));
            TrustedWebActivityIntentBuilder web = new TrustedWebActivityIntentBuilder(Uri.parse(url))
                    .setDefaultColorSchemeParams(new CustomTabColorSchemeParams.Builder()
                            .setToolbarColor(barra).setNavigationBarColor(barra).build());
            String comparte = datos.getString("comparte");
            if (compartido && comparte != null) {
                ShareData contenido = SharingUtils.retrieveShareDataFromIntent(getIntent());
                if (contenido != null) web.setShareParams(SharingUtils.parseShareTargetJson(comparte), contenido);
            }
            // Un número de sesión por aplicación. Con el que trae la biblioteca, igual para todas, Chrome creía
            // que la petición era para la última abierta y la traía delante en lugar de abrir la pedida.
            int sesion = getClass().getName().hashCode() & 0x7fffffff;
            lanzador = new TwaLauncher(this, "com.android.chrome", sesion, new SharedPreferencesTokenStore(this));
            lanzador.launch(web, new QualityEnforcer(), null, () -> {
                abierta = true;
                overridePendingTransition(0, 0);  // sin una segunda animación al pasar del logo a la web
            });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Si se ha pasado a otra cosa antes de abrir la web, se deja para la vuelta: abrirla ahora la pondría encima. */
    @Override
    protected void onStop() {
        super.onStop();
        if (!abierta && lanzador != null) {
            lanzador.destroy();
            lanzador = null;
        }
    }

    /** Se vuelve aquí al salir de la aplicación web, y entonces no hay nada que enseñar, o porque quedó a medio abrir. */
    @Override
    protected void onRestart() {
        super.onRestart();
        if (abierta) finish();
        else if (lanzador == null && !isFinishing()) abreWeb();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean(ABIERTA, abierta);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (lanzador != null) lanzador.destroy();
    }
}
