package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.ProyectoRepositorio;
import cl.workco.app.data.Suscripcion;
import cl.workco.app.model.ListaProyectos;
import cl.workco.app.model.Proyecto;
import cl.workco.app.model.Usuario;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class ProyectosViewModel extends BaseViewModel {
    private final ProyectoRepositorio repo;
    private final MutableLiveData<List<Proyecto>> proyectos = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> eliminando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> error = new MutableLiveData<>(false);
    private final MutableLiveData<String> sincronizacion = new MutableLiveData<>("");
    private Suscripcion suscripcion;
    private int generacion;
    private String uid;

    public ProyectosViewModel(AuthRepositorio auth, ConexionRepositorio conexion, ProyectoRepositorio repo) {
        super(auth, conexion);
        this.repo = repo;
    }

    public LiveData<List<Proyecto>> getProyectos() { return proyectos; }
    public LiveData<Boolean> getCargando() { return cargando; }
    public LiveData<Boolean> getEliminando() { return eliminando; }
    public LiveData<Boolean> getError() { return error; }
    public LiveData<String> getSincronizacion() { return sincronizacion; }

    public void iniciar() {
        detener();
        Usuario usuario = getUsuario();
        if (usuario == null) { limpiar(); return; }
        if (!usuario.getUid().equals(uid)) proyectos.setValue(Collections.emptyList());
        uid = usuario.getUid();
        final String cuenta = uid;
        int version = generacion;
        cargando.setValue(true);
        error.setValue(false);
        suscripcion = repo.escucharPropios(cuenta, resultado -> {
            if (version != generacion || !sesionValida(cuenta)) return;
            cargando.setValue(false);
            if (!resultado.esExitoso()) {
                proyectos.setValue(Collections.emptyList());
                sincronizacion.setValue(resultado.getError());
                error.setValue(true);
                return;
            }
            error.setValue(false);
            ListaProyectos datos = resultado.getDato();
            List<Proyecto> ordenados = new ArrayList<>(datos.getProyectos());
            Collections.sort(ordenados, (a, b) -> Objects.toString(a.getTitulo(), "")
                    .compareToIgnoreCase(Objects.toString(b.getTitulo(), "")));
            proyectos.setValue(Collections.unmodifiableList(ordenados));
            if (datos.tieneCambiosPendientes())
                sincronizacion.setValue("Cambios pendientes de confirmación del servidor.");
            else if (datos.esDesdeCache())
                sincronizacion.setValue("Vista local. Conecta a internet para confirmar los datos.");
            else sincronizacion.setValue("Sincronizado · " + ordenados.size() + " proyectos");
        });
    }

    public void eliminar(Proyecto proyecto) {
        if (Boolean.TRUE.equals(eliminando.getValue())) return;
        Usuario usuario = getUsuario();
        if (usuario == null || !usuario.getUid().equals(proyecto.getUserId())) {
            avisar("Proyecto inexistente o sin permiso."); return;
        }
        if (!conexion.hayInternet()) { avisar("Sin conexión. Intenta cuando tengas internet."); return; }
        String cuenta = usuario.getUid();
        eliminando.setValue(true);
        repo.eliminar(proyecto.getId(), cuenta, resultado -> {
            if (cerrado) return;
            eliminando.setValue(false);
            if (!sesionValida(cuenta)) return;
            avisar(resultado.esExitoso()
                    ? "Proyecto eliminado en el servidor." : resultado.getError());
        });
    }

    // ✅ ESTE es el método del ViewModel, no "marcarFavorito"
    public void alternarFavorito(Proyecto proyecto) {
        Usuario u = getUsuario();
        if (u == null || !u.getUid().equals(proyecto.getUserId())) return;
        repo.marcarFavorito(proyecto.getId(), u.getUid(), !proyecto.isFavorito(), resultado -> {
            if (cerrado) return;
            if (!resultado.esExitoso()) avisar(resultado.getError());
        });
    }

    public void detener() {
        generacion++;
        if (suscripcion != null) { suscripcion.cancelar(); suscripcion = null; }
    }

    public void limpiar() {
        detener();
        uid = null;
        proyectos.setValue(Collections.emptyList());
        cargando.setValue(false);
        error.setValue(false);
        sincronizacion.setValue("");
    }

    @Override protected void onCleared() { detener(); super.onCleared(); }
}