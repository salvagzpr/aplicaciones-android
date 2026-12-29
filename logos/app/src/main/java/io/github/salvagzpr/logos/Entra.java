package io.github.salvagzpr.logos;

import android.app.Activity;
import android.os.Bundle;

/** Mantiene en marcha los iconos que puso la primera versión, mientras sigan en la pantalla de inicio. */
public class Entra extends Activity {
    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        String actividad = getIntent().getStringExtra("actividad");
        for (Catalogo.App a : Catalogo.todas(this)) {
            if (a.actividad.equals(actividad)) startActivity(Catalogo.abre(this, actividad));
        }
        finish();
    }
}
