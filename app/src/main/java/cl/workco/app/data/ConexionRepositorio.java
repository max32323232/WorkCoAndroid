package cl.workco.app.data;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

public class ConexionRepositorio {
    private final Context contexto;

    protected ConexionRepositorio() { this.contexto = null; }

    public ConexionRepositorio(Context contexto) { this.contexto = contexto.getApplicationContext(); }

    public boolean hayInternet() {
        if (contexto == null) return false;
        ConnectivityManager cm = (ConnectivityManager) contexto.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
}
