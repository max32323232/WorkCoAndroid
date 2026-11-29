package cl.workco.app.viewmodel;

public interface Temporizador {
    void programar(Runnable tarea, long retardoMs);
    void cancelar(Runnable tarea);
}
