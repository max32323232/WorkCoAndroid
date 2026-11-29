package cl.workco.app.viewmodel;

public final class Evento<T> {
    private final T contenido;
    private boolean consumido;

    public Evento(T contenido) { this.contenido = contenido; }

    public T consumir() {
        if (consumido) return null;
        consumido = true;
        return contenido;
    }
}
