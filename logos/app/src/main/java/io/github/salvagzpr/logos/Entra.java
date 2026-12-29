package io.github.salvagzpr.logos;

import android.app.Activity;
import android.os.Bundle;

/**
 * Paso invisible entre el icono de la pantalla de inicio y la aplicación. Android vacía la tarea que abre un
 * acceso; al pasar por aquí se vacía esta y no la de la aplicación, que sigue por donde se dejó.
 */
public class Entra extends Activity {
    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        String actividad = getIntent().getStringExtra("actividad");
        String url = String.valueOf(getIntent().getData());
        if (actividad != null && actividad.startsWith(Entra.class.getPackageName()) && url.startsWith(Catalogo.SITIO)) {
            startActivity(Catalogo.abre(this, actividad, url, getIntent().getIntExtra("barra", 0)));
        }
        finish();
    }
}
