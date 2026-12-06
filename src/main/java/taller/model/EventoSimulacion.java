package taller.model;

/**
 * Evento que el modelo notifica a sus observadores. Es un registro inmutable, seguro de pasar entre hilos.
 * Significado de {@code a} y {@code b} según el tipo:
 * ACTOR_ESTADO: a = elevador asignado (o -1); ELEVADOR: a = ranura, b = 1 ocupado / 0 libre;
 * SALA y ALMACEN: a = ocupación actual, b = capacidad.
 */
public record EventoSimulacion(Tipo tipo, TipoActor tipoActor, String actorId, Estado estado,
                               int a, int b, Estadisticas.Resumen resumen) {

    public enum Tipo { ACTOR_ESTADO, ELEVADOR, SALA, ALMACEN, ESTADISTICAS, TERMINADA }

    public static EventoSimulacion actor(TipoActor t, String id, Estado estado, int ranura) {
        return new EventoSimulacion(Tipo.ACTOR_ESTADO, t, id, estado, ranura, 0, null);
    }
    public static EventoSimulacion elevador(int ranura, boolean ocupado) {
        return new EventoSimulacion(Tipo.ELEVADOR, null, null, null, ranura, ocupado ? 1 : 0, null);
    }
    public static EventoSimulacion sala(int ocupados, int capacidad) {
        return new EventoSimulacion(Tipo.SALA, null, null, null, ocupados, capacidad, null);
    }
    public static EventoSimulacion almacen(int stock, int capacidad) {
        return new EventoSimulacion(Tipo.ALMACEN, null, null, null, stock, capacidad, null);
    }
    public static EventoSimulacion estadisticas(Estadisticas.Resumen r) {
        return new EventoSimulacion(Tipo.ESTADISTICAS, null, null, null, 0, 0, r);
    }
    public static EventoSimulacion terminada(Estadisticas.Resumen r) {
        return new EventoSimulacion(Tipo.TERMINADA, null, null, null, 0, 0, r);
    }
}
