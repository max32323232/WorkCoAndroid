package cl.workco.app.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Perfil {
    public static final int MAX_DESCRIPCION = 300;
    public static final int MAX_HABILIDADES = 20;
    public static final int MAX_HABILIDAD = 30;
    public static final int MAX_INSTITUCION = 120;
    private final String nombre, descripcion, institucion;
    private final List<String> habilidades;
    private final boolean confirmado;

    public Perfil(String nombre, String descripcion, List<String> habilidades) {
        this(nombre, descripcion, habilidades, "", true);
    }

    public Perfil(String nombre, String descripcion, List<String> habilidades, String institucion) {
        this(nombre, descripcion, habilidades, institucion, true);
    }

    public Perfil(String nombre, String descripcion, List<String> habilidades, String institucion, boolean confirmado) {
        this.nombre = nombre;
        this.descripcion = descripcion == null ? "" : descripcion;
        this.institucion = institucion == null ? "" : institucion;
        this.confirmado = confirmado;
        this.habilidades = Collections.unmodifiableList(new ArrayList<>(habilidades));
    }

    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public List<String> getHabilidades() { return habilidades; }
    public String getInstitucion() { return institucion; }
    public boolean estaConfirmado() { return confirmado; }
}
