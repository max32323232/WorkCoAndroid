package cl.workco.app.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ListaProyectos {
    private final List<Proyecto> proyectos;
    private final boolean desdeCache, cambiosPendientes;

    public ListaProyectos(List<Proyecto> proyectos, boolean desdeCache, boolean cambiosPendientes) {
        this.proyectos = Collections.unmodifiableList(new ArrayList<>(proyectos));
        this.desdeCache = desdeCache;
        this.cambiosPendientes = cambiosPendientes;
    }

    public List<Proyecto> getProyectos() { return proyectos; }
    public boolean esDesdeCache() { return desdeCache; }
    public boolean tieneCambiosPendientes() { return cambiosPendientes; }
}
