package cl.workco.app;

import android.app.Application;
import cl.workco.app.data.AuthRepositorio;

public class WorkCoApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        new AuthRepositorio().cerrarSesion();
    }
}