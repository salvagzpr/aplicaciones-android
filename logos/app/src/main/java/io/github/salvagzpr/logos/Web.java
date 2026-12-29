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
        try {
            Bundle datos = getPackageManager().getActivityInfo(
                    new ComponentName(this, getClass()), PackageManager.GET_META_DATA).metaData;
            String url = datos != null ? datos.getString("url") : null;
            int barra = datos != null ? getColor(datos.getInt("barra")) : getIntent().getIntExtra("barra", 0xFF101418);
            if (url == null) url = String.valueOf(getIntent().getData());
            if (!url.startsWith(Catalogo.SITIO)) {
                finish();
                return;
            }
            Catalogo.siToca(this);
            TrustedWebActivityIntentBuilder web = new TrustedWebActivityIntentBuilder(Uri.parse(url))
                    .setDefaultColorSchemeParams(new CustomTabColorSchemeParams.Builder()
                            .setToolbarColor(barra).setNavigationBarColor(barra).build());
            String comparte = datos != null ? datos.getString("comparte") : null;
            if (compartido && comparte != null) {
                ShareData contenido = SharingUtils.retrieveShareDataFromIntent(getIntent());
                if (contenido != null) web.setShareParams(SharingUtils.parseShareTargetJson(comparte), contenido);
            }
            lanzador = new TwaLauncher(this, "com.android.chrome");
            lanzador.launch(web, new QualityEnforcer(), null, () -> abierta = true);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Se vuelve aquí al salir de la aplicación web: no hay nada que enseñar. */
    @Override
    protected void onRestart() {
        super.onRestart();
        if (abierta) finish();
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
