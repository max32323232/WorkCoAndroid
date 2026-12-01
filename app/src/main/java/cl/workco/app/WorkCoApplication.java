package cl.workco.app;

import android.app.Application;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.view.Apariencia;

public class WorkCoApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Apariencia.aplicar(this);
        new AuthRepositorio().cerrarSesion();
    }
}