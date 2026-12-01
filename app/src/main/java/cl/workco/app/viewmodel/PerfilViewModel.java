package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.PerfilRepositorio;
import cl.workco.app.data.Suscripcion;
import cl.workco.app.model.Perfil;
import cl.workco.app.model.Usuario;
import cl.workco.app.model.Validaciones;
import java.util.Collections;
import java.util.List;

public class PerfilViewModel extends BaseViewModel {
    private final PerfilRepositorio repo;
    private final Temporizador temporizador;
    private final Runnable tareaGuardado =
            this::guardarDescripcion;
    private final MutableLiveData<String> nombre =
            new MutableLiveData<>("Usuario");
    private final MutableLiveData<Boolean> cambiandoNombre =
            new MutableLiveData<>(false);
    private final MutableLiveData<String> institucion =
            new MutableLiveData<>("");
    private final MutableLiveData<Boolean> cambiandoInstitucion =
            new MutableLiveData<>(false);
    private final MutableLiveData<String> descripcion =
            new MutableLiveData<>("");
    private final MutableLiveData<List<String>> habilidades =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<String> estadoGuardado =
            new MutableLiveData<>("");
    private final MutableLiveData<String> errorHabilidad =
            new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> habilidadAgregada =
            new MutableLiveData<>();
    private final MutableLiveData<Boolean> cambiandoHabilidad =
            new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> cargado =
            new MutableLiveData<>(false);
    private Suscripcion suscripcion;
    private int generacion, versionGuardado;
    private String uid, ultimaGuardada = "", ultimaEnviada = "";
    private boolean modificada, guardando;

    public PerfilViewModel(AuthRepositorio auth, ConexionRepositorio conexion, PerfilRepositorio repo, Temporizador temporizador) {
        super(auth, conexion);
        this.repo = repo;
        this.temporizador = temporizador;
    }

    public LiveData<String> getNombre() {
        return nombre;
    }
    public LiveData<String> getInstitucion() {
        return institucion;
    }

    public LiveData<Boolean> getCambiandoInstitucion() {
        return cambiandoInstitucion;
    }
    public LiveData<String> getDescripcion() {
        return descripcion;
    }
    public LiveData<Boolean> getCambiandoNombre() {
        return cambiandoNombre;
    }
    public LiveData<List<String>> getHabilidades() {
        return habilidades;
    }
    public LiveData<String> getEstadoGuardado() {
        return estadoGuardado;
    }
    public LiveData<String> getErrorHabilidad() {
        return errorHabilidad;
    }
    public LiveData<Evento<Boolean>> getHabilidadAgregada() {
        return habilidadAgregada;
    }
    public LiveData<Boolean> getCambiandoHabilidad() {
        return cambiandoHabilidad;
    }
    public LiveData<Boolean> getCargado() {
        return cargado;
    }

    public void iniciar() {
        detenerEscucha();
        Usuario usuario = getUsuario();
        if (usuario == null) return;
        if (!usuario.getUid().equals(uid)) {

            temporizador.cancelar(tareaGuardado);

            descripcion.setValue(""); habilidades.setValue(Collections.emptyList());

            institucion.setValue("");

            cambiandoInstitucion.setValue(false);

            ultimaGuardada = ""; ultimaEnviada = ""; modificada = false; guardando = false;

            versionGuardado++; estadoGuardado.setValue(""); cambiandoHabilidad.setValue(false);

            cargado.setValue(false);
        }

        uid = usuario.getUid();

        nombre.setValue(usuario.nombreParaMostrar(null));

        String cuenta = uid;

        int version = generacion;

        suscripcion = repo.escuchar(cuenta, resultado -> {

            if (version != generacion || !sesionValida(cuenta)) return;

            if (!resultado.esExitoso()) { estadoGuardado.setValue(resultado.getError()); return; }
            Perfil perfil = resultado.getDato();
            String recibida = perfil.getInstitucion();

            if (!recibida.equals(institucion.getValue())) {
                institucion.setValue(recibida);
            }

            nombre.setValue(usuario.nombreParaMostrar(perfil.getNombre()));

            if (!modificada && !guardando) {
                ultimaGuardada = perfil.getDescripcion();
                descripcion.setValue(ultimaGuardada);
            }

            habilidades.setValue(perfil.getHabilidades());

            cargado.setValue(true);

        });
    }

    public void guardarInstitucion(String entrada) {
        if (!sesionValida(uid)) {
            avisar("Vuelve a iniciar sesión.");
            return;
        }

        if (!Boolean.TRUE.equals(cargado.getValue())) {
            avisar("Espera a que cargue tu perfil.");
            return;
        }

        if (Boolean.TRUE.equals(cambiandoInstitucion.getValue())) return;

        String nueva = entrada == null ? "" : entrada.trim();

        if (nueva.isEmpty() || nueva.length() > Perfil.MAX_INSTITUCION) {
            avisar("Selecciona una institución válida.");
            return;
        }

        if (!conexion.hayInternet()) {
            avisar("Necesitas internet para guardar la institución.");
            return;
        }

        String cuenta = uid;
        cambiandoInstitucion.setValue(true);

        repo.guardarInstitucion(cuenta, nueva, resultado -> {
            if (cerrado || !cuenta.equals(uid)) return;

            cambiandoInstitucion.setValue(false);

            if (!sesionValida(cuenta)) return;

            if (resultado.esExitoso()) {
                institucion.setValue(nueva);
                avisar("Institución actualizada.");
            } else {
                avisar(resultado.getError());
            }
        });
    }

    public void guardarNombre(String entrada) {
        if (!sesionValida(uid)) {
            avisar("Vuelve a iniciar sesión.");
            return;
        }

        if (!Boolean.TRUE.equals(cargado.getValue())) {
            avisar("Espera a que cargue tu perfil.");
            return;
        }

        if (Boolean.TRUE.equals(cambiandoNombre.getValue())) return;

        String nuevoNombre = entrada == null ? "" : entrada.trim();

        if (nuevoNombre.isEmpty() || nuevoNombre.length() > 80) {
            avisar("El nombre debe tener entre 1 y 80 caracteres.");
            return;
        }

        if (!conexion.hayInternet()) {
            avisar("Necesitas conexión a internet para guardar el nombre.");
            return;
        }

        String cuenta = uid;
        cambiandoNombre.setValue(true);

        repo.guardarNombre(cuenta, nuevoNombre, resultado -> {
            if (cerrado || !cuenta.equals(uid)) return;

            cambiandoNombre.setValue(false);

            if (!sesionValida(cuenta)) return;

            if (resultado.esExitoso()) {
                nombre.setValue(nuevoNombre);
                avisar("Nombre actualizado.");
            } else {
                avisar(resultado.getError());
            }
        });
    }

    public void cambiarDescripcion(String texto) {
        if (texto.equals(descripcion.getValue())) return;
        descripcion.setValue(texto);
        modificada = true;
        temporizador.cancelar(tareaGuardado);
        temporizador.programar(tareaGuardado, 800);
    }

    public void guardarDescripcion() {
        temporizador.cancelar(tareaGuardado);
        if (!modificada || !Boolean.TRUE.equals(cargado.getValue()) || !sesionValida(uid)) return;
        String texto = descripcion.getValue() == null ? "" : descripcion.getValue().trim();
        if (texto.length() > Perfil.MAX_DESCRIPCION) { estadoGuardado.setValue("Máximo 300 caracteres"); return; }
        if (guardando && texto.equals(ultimaEnviada)) return;
        if (!guardando && texto.equals(ultimaGuardada)) { modificada = false; return; }
        String cuenta = uid;
        int version = ++versionGuardado;
        ultimaEnviada = texto;
        guardando = true;
        estadoGuardado.setValue("Guardando…");
        repo.guardarDescripcion(cuenta, texto, resultado -> {
            if (version != versionGuardado || cerrado || !cuenta.equals(uid) || !sesionValida(cuenta)) return;
            guardando = false;
            if (resultado.esExitoso()) {
                ultimaGuardada = texto;
                String actual = descripcion.getValue() == null ? "" : descripcion.getValue().trim();
                modificada = !texto.equals(actual);
                estadoGuardado.setValue(modificada ? "Cambios pendientes…" : "Guardado");
                if (modificada) guardarDescripcion();
            } else {
                modificada = true;
                estadoGuardado.setValue(resultado.getError());
            }
        });
    }

    public void agregarHabilidad(String entrada) {
        if (!sesionValida(uid) || !Boolean.TRUE.equals(cargado.getValue()) || Boolean.TRUE.equals(cambiandoHabilidad.getValue())) return;
        String habilidad = entrada.trim();
        String error = Validaciones.habilidad(habilidad, habilidades.getValue());
        errorHabilidad.setValue(error);
        if (error != null) return;
        String cuenta = uid;
        cambiandoHabilidad.setValue(true);
        repo.agregarHabilidad(cuenta, habilidad, resultado -> {
            if (cerrado || !cuenta.equals(uid)) return;
            cambiandoHabilidad.setValue(false);
            if (!sesionValida(cuenta)) return;
            if (!resultado.esExitoso()) avisar(resultado.getError());
            else habilidadAgregada.setValue(new Evento<>(true));
        });
    }

    public void quitarHabilidad(String habilidad) {
        if (!sesionValida(uid) || Boolean.TRUE.equals(cambiandoHabilidad.getValue())) return;
        String cuenta = uid;
        cambiandoHabilidad.setValue(true);
        repo.quitarHabilidad(cuenta, habilidad, resultado -> {
            if (cerrado || !cuenta.equals(uid)) return;
            cambiandoHabilidad.setValue(false);
            if (sesionValida(cuenta) && !resultado.esExitoso()) avisar(resultado.getError());
        });
    }

    private void detenerEscucha() {
        generacion++;
        if (suscripcion != null) { suscripcion.cancelar(); suscripcion = null; }
    }

    public void detener() { guardarDescripcion(); detenerEscucha(); }

    @Override protected void onCleared() {
        temporizador.cancelar(tareaGuardado);
        detenerEscucha();
        super.onCleared();
    }
}
