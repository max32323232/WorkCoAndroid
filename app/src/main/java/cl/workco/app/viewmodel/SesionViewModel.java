package cl.workco.app.viewmodel;

import androidx.lifecycle.ViewModel;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.model.Usuario;

public class SesionViewModel extends ViewModel {
    private final AuthRepositorio auth;

    public SesionViewModel(AuthRepositorio auth) { this.auth = auth; }
    public Usuario getUsuario() { return auth.usuarioActual(); }
    public void cerrarSesion() { auth.cerrarSesion(); }
}
