package cl.workco.app.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Perfil {
    public static final int MAX_DESCRIPCION = 300;
    public static final int MAX_HABILIDADES = 20;
    public static final int MAX_HABILIDAD = 30;
    private final String nombre, descripcion;
    private final List<String> habilidades;

    public Perfil(String nombre, String descripcion, List<String> habilidades) {
        this.nombre = nombre;
        this.descripcion = descripcion == null ? "" : descripcion;
        this.habilidades = Collections.unmodifiableList(new ArrayList<>(habilidades));
    }

    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public List<String> getHabilidades() { return habilidades; }
}
