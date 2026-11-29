package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.model.Usuario;

public abstract class BaseViewModel extends ViewModel {
    protected final AuthRepositorio auth;
    protected final ConexionRepositorio conexion;
    protected boolean cerrado;
    private final MutableLiveData<Evento<String>> mensajes = new MutableLiveData<>();

    protected BaseViewModel(AuthRepositorio auth, ConexionRepositorio conexion) {
        this.auth = auth;
        this.conexion = conexion;
    }

    public LiveData<Evento<String>> getMensajes() { return mensajes; }
    public Usuario getUsuario() { return auth.usuarioActual(); }

    protected boolean sesionValida(String uid) {
        Usuario actual = getUsuario();
        return !cerrado && actual != null && actual.getUid().equals(uid);
    }

    protected void avisar(String mensaje) {
        if (!cerrado) mensajes.setValue(new Evento<>(mensaje));
    }

    @Override protected void onCleared() { cerrado = true; }
}
