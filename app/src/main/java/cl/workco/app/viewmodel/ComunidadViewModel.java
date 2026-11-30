package cl.workco.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ComunidadRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.model.Comunidad;
import cl.workco.app.model.Proyecto;
import cl.workco.app.model.Usuario;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class ComunidadViewModel extends BaseViewModel {
    private final ComunidadRepositorio repo;
    private final MutableLiveData<Comunidad> comunidad = new MutableLiveData<>(new Comunidad(Collections.emptyList(), Collections.emptyMap()));
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private int generacion;

    public ComunidadViewModel(AuthRepositorio auth, ConexionRepositorio conexion, ComunidadRepositorio repo) {
        super(auth, conexion);
        this.repo = repo;
    }

    public LiveData<Comunidad> getComunidad() { return comunidad; }
    public LiveData<Boolean> getCargando() { return cargando; }

    public void cargar() {
        detener();

        Usuario usuario = getUsuario();

        comunidad.setValue(new Comunidad(
                Collections.emptyList(),
                Collections.emptyMap()));

        cargando.setValue(false);

        if (usuario == null) return;

        String cuenta = usuario.getUid();
        int version = generacion;

        cargando.setValue(true);

        repo.cargar(resultado -> {
            if (version != generacion) return;
            if (!sesionValida(cuenta)) return;

            cargando.setValue(false);

            if (!resultado.esExitoso()) {
                avisar(resultado.getError());
                return;
            }

            Comunidad datos = resultado.getDato();
            List<Proyecto> otros = new ArrayList<>();

            for (Proyecto p : datos.getProyectos()) {
                if (!cuenta.equals(p.getUserId())) {
                    otros.add(p);
                }
            }

            Collections.sort(otros, (a, b) ->
                    Objects.toString(a.getTitulo(), "")
                            .compareToIgnoreCase(
                                    Objects.toString(b.getTitulo(), "")));

            comunidad.setValue(new Comunidad(
                    otros,
                    datos.getAutores()));
        });
    }

    public void detener() { generacion++; }
    @Override protected void onCleared() { detener(); super.onCleared(); }
}
