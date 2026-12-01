package cl.workco.app.viewmodel;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.SavedStateHandleSupport;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.CreationExtras;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ComunidadRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.PerfilRepositorio;
import cl.workco.app.data.ProyectoRepositorio;

public final class FactoriaViewModel implements ViewModelProvider.Factory {
    private final Application aplicacion;

    public FactoriaViewModel(Application aplicacion) { this.aplicacion = aplicacion; }

    @NonNull @Override public <T extends ViewModel> T create(@NonNull Class<T> tipo, @NonNull CreationExtras extras) {
        AuthRepositorio auth = new AuthRepositorio();
        ConexionRepositorio conexion = new ConexionRepositorio(aplicacion);
        ViewModel modelo;
        if (tipo == SesionViewModel.class) modelo = new SesionViewModel(auth);
        else if (tipo == AutenticacionViewModel.class) modelo = new AutenticacionViewModel(auth, conexion);
        else if (tipo == ProyectosViewModel.class) modelo = new ProyectosViewModel(auth, conexion, new ProyectoRepositorio());
        else if (tipo == ComunidadViewModel.class) modelo = new ComunidadViewModel(auth, conexion, new ComunidadRepositorio(), new PerfilRepositorio());
        else if (tipo == ProyectoFormViewModel.class) modelo = new ProyectoFormViewModel(auth, conexion,
                new ProyectoRepositorio(), new PerfilRepositorio(), SavedStateHandleSupport.createSavedStateHandle(extras));
        else if (tipo == PerfilViewModel.class) {
            Handler handler = new Handler(Looper.getMainLooper());
            Temporizador temporizador = new Temporizador() {
                @Override public void programar(Runnable tarea, long retardoMs) { handler.postDelayed(tarea, retardoMs); }
                @Override public void cancelar(Runnable tarea) { handler.removeCallbacks(tarea); }
            };
            modelo = new PerfilViewModel(auth, conexion, new PerfilRepositorio(), temporizador);
        } else throw new IllegalArgumentException("ViewModel desconocido: " + tipo.getName());
        return tipo.cast(modelo);
    }
}
