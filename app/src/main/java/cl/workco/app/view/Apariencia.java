package cl.workco.app.view;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public final class Apariencia {
    private static final String PREFERENCIAS = "workco_apariencia";
    private static final String CLAVE_MODO = "modo_tema";

    private Apariencia() { }

    private static boolean valido(int modo) {
        return modo == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                || modo == AppCompatDelegate.MODE_NIGHT_NO
                || modo == AppCompatDelegate.MODE_NIGHT_YES;
    }

    public static int modoGuardado(Context contexto) {
        SharedPreferences preferencias = contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
        int modo = preferencias.getInt(CLAVE_MODO, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        return valido(modo) ? modo : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    }

    public static void aplicar(Context contexto) {
        int modo = modoGuardado(contexto);
        if (AppCompatDelegate.getDefaultNightMode() != modo) {
            AppCompatDelegate.setDefaultNightMode(modo);
        }
    }

    public static void guardar(Context contexto, int modo) {
        if (!valido(modo)) throw new IllegalArgumentException("Modo de apariencia no válido");
        contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
                .edit().putInt(CLAVE_MODO, modo).apply();
        aplicar(contexto);
    }
}
