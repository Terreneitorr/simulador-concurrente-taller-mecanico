package taller.model;

/** Observador del modelo (patrón Observer). Se invoca desde los hilos de los actores: debe ser rápido y no bloquear. */
@FunctionalInterface
public interface SimulacionListener {
    void alRecibir(EventoSimulacion evento);
}
