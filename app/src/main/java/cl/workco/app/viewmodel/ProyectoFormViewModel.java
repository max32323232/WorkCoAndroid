package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.PerfilRepositorio;
import cl.workco.app.data.ProyectoRepositorio;
import cl.workco.app.model.Proyecto;
import cl.workco.app.model.Usuario;
import cl.workco.app.model.Validaciones;
import java.util.Collections;
import java.util.Map;

public class ProyectoFormViewModel extends BaseViewModel {
    private final ProyectoRepositorio repo;
    private final PerfilRepositorio perfiles;
    private final SavedStateHandle estado;
    private final MutableLiveData<Boolean> cargado;
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> guardando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> puedePublicar = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> requiereInstitucion = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> errorCarga = new MutableLiveData<>(false);
    private final MutableLiveData<String> mensaje = new MutableLiveData<>("");
    private final MutableLiveData<Map<String, String>> errores = new MutableLiveData<>(Collections.emptyMap());
    private final MutableLiveData<Evento<Boolean>> finalizar = new MutableLiveData<>();
    private int generacion;

    public ProyectoFormViewModel(AuthRepositorio auth, ConexionRepositorio conexion,
            ProyectoRepositorio repo, PerfilRepositorio perfiles, SavedStateHandle estado) {
        super(auth, conexion);
        this.repo = repo;
        this.perfiles = perfiles;
        this.estado = estado;
        cargado = new MutableLiveData<>(Boolean.TRUE.equals(estado.get("cargado")));
    }

    public LiveData<Boolean> getCargado() { return cargado; }
    public LiveData<Boolean> getCargando() { return cargando; }
    public LiveData<Boolean> getGuardando() { return guardando; }
    public LiveData<Boolean> getPuedePublicar() { return puedePublicar; }
    public LiveData<Boolean> getRequiereInstitucion() { return requiereInstitucion; }
    public LiveData<Boolean> getErrorCarga() { return errorCarga; }
    public LiveData<String> getMensaje() { return mensaje; }
    public LiveData<Map<String, String>> getErrores() { return errores; }
    public LiveData<Evento<Boolean>> getFinalizar() { return finalizar; }
    public boolean esEdicion() { return Boolean.TRUE.equals(estado.get("editar")); }
    public String getCampo(String campo) {
        String valor = estado.get(campo);
        return valor == null ? (campo.equals("status") ? "Activo" : "") : valor;
    }

    public void inicializar(String recibido) {
        if (estado.contains("id")) return;
        estado.set("id", recibido == null ? repo.nuevoId() : recibido);
        estado.set("editar", recibido != null);
        estado.set("cargado", recibido == null);
        cargado.setValue(recibido == null);
    }

    public void cambiarCampo(String campo, String valor) { estado.set(campo, valor); }

    public void cargar() {
        if (Boolean.TRUE.equals(cargando.getValue()) || Boolean.TRUE.equals(guardando.getValue())) return;
        Usuario usuario = getUsuario();
        if (usuario == null) return;
        String cuenta = usuario.getUid();
        int version = ++generacion;
        puedePublicar.setValue(false);
        requiereInstitucion.setValue(false);
        errorCarga.setValue(false);
        cargando.setValue(true);
        mensaje.setValue("Comprobando tu institución…");
        perfiles.obtener(cuenta, resultado -> {
            if (version != generacion || !sesionValida(cuenta)) return;
            if (!resultado.esExitoso()) {
                cargando.setValue(false);
                errorCarga.setValue(true);
                mensaje.setValue(resultado.getError());
                return;
            }
            String propia = resultado.getDato().getInstitucion();
            boolean valida = Validaciones.institucion(propia);
            puedePublicar.setValue(valida);
            requiereInstitucion.setValue(!valida);
            if (!esEdicion() && !estado.contains("institution") && valida) estado.set("institution", propia);
            if (!Boolean.TRUE.equals(cargado.getValue())) cargarProyecto(cuenta, version);
            else terminarCarga();
        });
    }

    private void cargarProyecto(String cuenta, int version) {
        repo.obtener(estado.get("id"), resultado -> {
            if (version != generacion || !sesionValida(cuenta)) return;
            if (!resultado.esExitoso()) {
                cargando.setValue(false);
                avisar(resultado.getError());
                finalizar.setValue(new Evento<>(true));
                return;
            }
            Proyecto p = resultado.getDato();
            if (p == null || !cuenta.equals(p.getUserId())) {
                cargando.setValue(false);
                avisar("Proyecto inexistente o sin permiso.");
                finalizar.setValue(new Evento<>(true));
                return;
            }
            cambiarCampo("title", p.getTitulo());
            cambiarCampo("description", p.getDescripcion());
            cambiarCampo("category", p.getCategoria());
            cambiarCampo("status", p.getEstado());
            cambiarCampo("institution", p.getInstitucion());
            estado.set("favorito", p.isFavorito());
            estado.set("cargado", true);
            terminarCarga();
        });
    }

    private void terminarCarga() {
        cargando.setValue(false);
        cargado.setValue(true);
        if (Boolean.TRUE.equals(requiereInstitucion.getValue())) {
            mensaje.setValue("Selecciona y guarda tu institución en Perfil antes de publicar.");
        } else if (esEdicion() && !Validaciones.institucion(getCampo("institution"))) {
            mensaje.setValue("Este proyecto aún no tiene institución. Elige dónde publicarlo y guarda.");
        } else mensaje.setValue("");
    }

    public void guardar() {
        if (Boolean.TRUE.equals(guardando.getValue()) || !Boolean.TRUE.equals(cargado.getValue())) return;
        Usuario usuario = getUsuario();
        if (usuario == null) { avisar("Inicia sesión nuevamente."); return; }
        if (!Boolean.TRUE.equals(puedePublicar.getValue())) {
            avisar("Selecciona y guarda tu institución en Perfil antes de publicar.");
            return;
        }
        String t = getCampo("title").trim(), d = getCampo("description").trim();
        String c = getCampo("category").trim(), e = getCampo("status");
        String institucion = getCampo("institution").trim();
        Map<String, String> validacion = Validaciones.proyecto(t, d, c, e);
        if (!Validaciones.institucion(institucion)) validacion.put("institution", "Selecciona la institución del proyecto.");
        errores.setValue(validacion);
        if (!validacion.isEmpty()) return;
        if (!conexion.hayInternet()) { avisar("Sin conexión. Conecta a internet para guardar."); return; }
        String cuenta = usuario.getUid();
        Proyecto p = new Proyecto(estado.get("id"), cuenta, t, d, c, e);
        p.setFavorito(getFavorito());
        p.setInstitucion(institucion);
        guardando.setValue(true);
        mensaje.setValue("Guardando proyecto…");
        repo.guardar(p, esEdicion(), resultado -> {
            if (cerrado) return;
            guardando.setValue(false);
            if (!sesionValida(cuenta)) return;
            if (resultado.esExitoso()) {
                avisar("Proyecto guardado en el servidor.");
                finalizar.setValue(new Evento<>(true));
            } else mensaje.setValue(resultado.getError());
        });
    }

    public boolean getFavorito() { return Boolean.TRUE.equals(estado.get("favorito")); }
    public void cambiarFavorito(boolean valor) { estado.set("favorito", valor); }
}
