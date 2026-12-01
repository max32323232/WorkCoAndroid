package cl.workco.app.model;



import com.google.firebase.firestore.Exclude;

public class Proyecto {
    private String id, userId, titulo, descripcion, categoria, estado, institucion;
    private boolean favorito;

    public Proyecto() { }

    public Proyecto(String id, String userId, String titulo, String descripcion,
                    String categoria, String estado) {
        this.id = id;
        this.userId = userId;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.estado = estado;
    }

    public String getInstitucion() {
        return institucion == null ? "" : institucion;
    }
    public void setInstitucion(String institucion) {
        this.institucion = institucion;
    }

    @Exclude
    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }
    public String getUserId() {
        return userId;
    }
    public void setUserId(String userId) {
        this.userId = userId;
    }
    public String getTitulo() {
        return titulo;
    }
    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }
    public String getDescripcion() {
        return descripcion;
    }
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
    public String getCategoria() {
        return categoria;
    }
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }
    public String getEstado() {
        return estado;
    }
    public void setEstado(String estado) {
        this.estado = estado;
    }
    public boolean isFavorito() {
        return favorito;
    }
    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }
}
