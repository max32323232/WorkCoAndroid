package cl.workco.app.model;

public final class Usuario {
    private final String uid, correo, nombre;

    public Usuario(String uid, String correo, String nombre) {
        this.uid = uid;
        this.correo = correo;
        this.nombre = nombre;
    }

    public String getUid() { return uid; }
    public String getCorreo() { return correo == null ? "" : correo; }
    public String nombreParaMostrar(String guardado) {
        if (guardado != null && !guardado.trim().isEmpty()) return guardado.trim();
        if (nombre != null && !nombre.trim().isEmpty()) return nombre.trim();
        int arroba = getCorreo().indexOf('@');
        return arroba > 0 ? correo.substring(0, arroba) : "Usuario";
    }
}
