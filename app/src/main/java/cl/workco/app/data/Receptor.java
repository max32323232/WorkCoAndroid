package cl.workco.app.data;

public interface Receptor<T> {
    void recibir(Resultado<T> resultado);
}
