package io.github.salvagzpr.lluvia;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** El mismo widget de tres maneras: sin movimiento, con la lluvia a fotogramas y con la lluvia deslizándose. */
public class Widget extends AppWidgetProvider {
    static final int QUIETA = 0, FOTOGRAMAS = 1, FLUIDA = 2;
    static final String[] NOMBRES = {"Quieta", "A fotogramas", "Fluida"};
    private static final int[] DISENOS = {R.layout.quieta, R.layout.fotogramas, R.layout.fluida};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        pinta(c, c.getSharedPreferences("prueba", 0).getInt("modo", FLUIDA), null);
    }

    static boolean puesto(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, Widget.class)).length > 0;
    }

    static void pinta(Context c, int modo, String aviso) {
        RemoteViews v = new RemoteViews(c.getPackageName(), DISENOS[modo]);
        v.setTextViewText(R.id.modo, aviso != null ? aviso : "Lluvia " + NOMBRES[modo].toLowerCase());
        v.setOnClickPendingIntent(R.id.todo, PendingIntent.getActivity(c, 0, new Intent(c, Pantalla.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Widget.class), v);
    }
}
