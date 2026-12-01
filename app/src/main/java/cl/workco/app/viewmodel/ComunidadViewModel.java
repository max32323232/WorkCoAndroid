package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ComunidadRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.PerfilRepositorio;
import cl.workco.app.data.Suscripcion;
import cl.workco.app.model.Comunidad;
import cl.workco.app.model.Perfil;
import cl.workco.app.model.Proyecto;
import cl.workco.app.model.Usuario;
import cl.workco.app.model.Validaciones;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class ComunidadViewModel extends BaseViewModel {
    private final ComunidadRepositorio repo;
    private final PerfilRepositorio perfiles;
    private final MutableLiveData<Comunidad> comunidad = new MutableLiveData<>(vacia());
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> requiereInstitucion = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> error = new MutableLiveData<>(false);
    private final MutableLiveData<String> estado = new MutableLiveData<>("");
    private final MutableLiveData<String> institucion = new MutableLiveData<>("");
    private Suscripcion suscripcion;
    private int generacion, consulta;
    private String consultada;

    public ComunidadViewModel(AuthRepositorio auth, ConexionRepositorio conexion,
            ComunidadRepositorio repo, PerfilRepositorio perfiles) {
        super(auth, conexion);
        this.repo = repo;
        this.perfiles = perfiles;
    }

    private static Comunidad vacia() {
        return new Comunidad(Collections.emptyList(), Collections.emptyMap());
    }

    public LiveData<Comunidad> getComunidad() { return comunidad; }
    public LiveData<Boolean> getCargando() { return cargando; }
    public LiveData<Boolean> getRequiereInstitucion() { return requiereInstitucion; }
    public LiveData<Boolean> getError() { return error; }
    public LiveData<String> getEstado() { return estado; }
    public LiveData<String> getInstitucion() { return institucion; }

    public void cargar() {
        detener();
        requiereInstitucion.setValue(false);
        error.setValue(false);
        estado.setValue("");
        Usuario usuario = getUsuario();
        if (usuario == null) return;
        if (!conexion.hayInternet()) {
            fallar("Conéctate a internet para consultar tu comunidad.");
            return;
        }
        String cuenta = usuario.getUid();
        int version = generacion;
        cargando.setValue(true);
        suscripcion = perfiles.escuchar(cuenta, resultado -> {
            if (version != generacion || !sesionValida(cuenta)) return;
            if (!resultado.esExitoso()) { fallar(resultado.getError()); return; }
            Perfil perfil = resultado.getDato();
            String elegida = perfil.getInstitucion();
            boolean cambio = !elegida.equals(institucion.getValue());
            if (cambio) {
                consulta++;
                consultada = null;
                comunidad.setValue(vacia());
                institucion.setValue(elegida);
            }
            if (!perfil.estaConfirmado()) {
                if (cambio || consultada == null) {
                    cargando.setValue(true);
                    estado.setValue("Verificando tu institución…");
                }
                return;
            }
            if (!Validaciones.institucion(elegida)) {
                consulta++;
                consultada = null;
                comunidad.setValue(vacia());
                cargando.setValue(false);
                requiereInstitucion.setValue(true);
                error.setValue(false);
                estado.setValue("Selecciona y guarda tu institución en Perfil para ver la comunidad.");
                return;
            }
            requiereInstitucion.setValue(false);
            if (elegida.equals(consultada)) return;
            consultada = elegida;
            int peticion = ++consulta;
            cargando.setValue(true);
            error.setValue(false);
            estado.setValue("");
            repo.cargar(elegida, respuesta -> {
                if (version != generacion || peticion != consulta || !sesionValida(cuenta)) return;
                if (!respuesta.esExitoso()) { fallar(respuesta.getError()); return; }
                List<Proyecto> otros = new ArrayList<>();
                Comunidad datos = respuesta.getDato();
                for (Proyecto p : datos.getProyectos()) {
                    if (elegida.equals(p.getInstitucion()) && !cuenta.equals(p.getUserId())) otros.add(p);
                }
                Collections.sort(otros, (a, b) -> Objects.toString(a.getTitulo(), "")
                        .compareToIgnoreCase(Objects.toString(b.getTitulo(), "")));
                estado.setValue("Aún no hay proyectos de otros usuarios en tu institución.");
                cargando.setValue(false);
                comunidad.setValue(new Comunidad(otros, datos.getAutores()));
            });
        });
    }

    private void fallar(String mensaje) {
        consulta++;
        consultada = null;
        comunidad.setValue(vacia());
        cargando.setValue(false);
        error.setValue(true);
        estado.setValue(mensaje);
    }

    public void detener() {
        generacion++;
        consulta++;
        consultada = null;
        if (suscripcion != null) { suscripcion.cancelar(); suscripcion = null; }
        comunidad.setValue(vacia());
        institucion.setValue("");
        cargando.setValue(false);
    }

    @Override protected void onCleared() { detener(); super.onCleared(); }
}
