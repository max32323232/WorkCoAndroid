package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.Receptor;
import cl.workco.app.model.Usuario;
import cl.workco.app.model.Validaciones;
import java.util.Collections;
import java.util.Map;

public class AutenticacionViewModel extends BaseViewModel {
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> autenticado = new MutableLiveData<>(false);
    private final MutableLiveData<Map<String, String>> errores = new MutableLiveData<>(Collections.emptyMap());
    private boolean accesoPreparado;
    public AutenticacionViewModel(AuthRepositorio auth, ConexionRepositorio conexion) { super(auth, conexion); }

    public LiveData<Boolean> getOcupado() { return ocupado; }
    public LiveData<Boolean> getAutenticado() { return autenticado; }
    public LiveData<Map<String, String>> getErrores() { return errores; }

    public void ingresar(String correo, String clave) { autenticar(null, correo, clave, null); }

    public void registrar(String correo, String clave, String confirmacion, String nombre) {
        autenticar(nombre, correo, clave, confirmacion);
    }

    private void autenticar(String nombre, String correo, String clave, String confirmacion) {
        if (Boolean.TRUE.equals(ocupado.getValue())) return;
        String email = correo.trim();
        Map<String, String> validacion = Validaciones.credenciales(nombre, email, clave, confirmacion);
        errores.setValue(validacion);
        if (!validacion.isEmpty()) return;
        if (!conexion.hayInternet()) { avisar("Sin conexión a internet."); return; }
        ocupado.setValue(true);
        Receptor<Usuario> receptor = resultado -> {
            if (cerrado) return;
            ocupado.setValue(false);
            if (resultado.esExitoso()) autenticado.setValue(true);
            else avisar(resultado.getError());
        };
        if (confirmacion == null) auth.ingresar(email, clave, receptor);
        else auth.registrar(email, clave, nombre.trim(), receptor);
    }
    public void prepararAcceso() {
        if (accesoPreparado) return;
        accesoPreparado = true;
        auth.cerrarSesion();
    }
}
