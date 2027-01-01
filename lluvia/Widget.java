package io.github.salvagzpr.lluvia;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** El mismo widget quieto y con tres movimientos pensados para gastar poco. */
public class Widget extends AppWidgetProvider {
    static final int QUIETA = 0, RAFAGAS = 1, GOTAS = 2, LUZ = 3;
    static final String[] NOMBRES = {"Quieta", "Ráfagas", "Pocas gotas", "Cambio de luz"};
    private static final int[] DISENOS = {R.layout.quieta, R.layout.rafagas, R.layout.gotas, R.layout.luz};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        pinta(c, c.getSharedPreferences("prueba", 0).getInt("forma", RAFAGAS), null);
    }

    static boolean puesto(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, Widget.class)).length > 0;
    }

    static void pinta(Context c, int modo, String aviso) {
        RemoteViews v = new RemoteViews(c.getPackageName(), DISENOS[modo]);
        v.setTextViewText(R.id.modo, aviso != null ? aviso : NOMBRES[modo]);
        v.setOnClickPendingIntent(R.id.todo, PendingIntent.getActivity(c, 0, new Intent(c, Pantalla.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Widget.class), v);
    }
}
