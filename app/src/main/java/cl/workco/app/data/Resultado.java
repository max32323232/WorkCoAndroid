package cl.workco.app.data;

public final class Resultado<T> {
    private final T dato;
    private final String error;

    private Resultado(T dato, String error) {
        this.dato = dato;
        this.error = error;
    }

    public static <T> Resultado<T> exito(T dato) { return new Resultado<>(dato, null); }
    public static <T> Resultado<T> fallo(String error) { return new Resultado<>(null, error); }
    public boolean esExitoso() { return error == null; }
    public T getDato() { return dato; }
    public String getError() { return error; }
}
