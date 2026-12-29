package io.github.salvagzpr.logos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

/** Android cuenta aquí cómo ha ido la instalación. */
public class Resultado extends BroadcastReceiver {
    static Logos pantalla;

    @Override
    public void onReceive(Context c, Intent i) {
        int estado = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        String cual = i.getStringExtra("cual");
        if (estado == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            // solo la primera vez: Android pide el sí. De noche, sin la pantalla abierta, no se molesta.
            Intent pregunta = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (pantalla != null && pregunta != null) pantalla.startActivity(pregunta);
        } else if (pantalla != null) {
            pantalla.resultado(cual, estado, i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        }
    }
}
