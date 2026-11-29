package cl.workco.app.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Comunidad {
    private final List<Proyecto> proyectos;
    private final Map<String, String> autores;

    public Comunidad(List<Proyecto> proyectos, Map<String, String> autores) {
        this.proyectos = Collections.unmodifiableList(new ArrayList<>(proyectos));
        this.autores = Collections.unmodifiableMap(new HashMap<>(autores));
    }

    public List<Proyecto> getProyectos() { return proyectos; }
    public Map<String, String> getAutores() { return autores; }
}
