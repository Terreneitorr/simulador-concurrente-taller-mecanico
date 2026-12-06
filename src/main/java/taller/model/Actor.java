package taller.model;

import java.util.concurrent.ThreadLocalRandom;

/** Base de los actores: cada instancia corre en su propio hilo y publica sus cambios de estado. */
public abstract class Actor implements Runnable {
    private final String id;
    private final TipoActor tipo;
    protected final Contexto ctx;
    private volatile Estado estado;

    protected Actor(String id, TipoActor tipo, Contexto ctx, Estado inicial) {
        this.id = id;
        this.tipo = tipo;
        this.ctx = ctx;
        this.estado = inicial;
    }

    public String id() { return id; }
    public TipoActor tipo() { return tipo; }
    public Estado estado() { return estado; }

    /** Publica un estado sin pasar por el punto seguro (para uso dentro de monitores). */
    public void publicarEstado(Estado nuevo, int ranura) {
        estado = nuevo;
        ctx.publicador().publicar(EventoSimulacion.actor(tipo, id, nuevo, ranura));
    }

    /** Cambia de estado en un punto seguro: respeta la pausa y la detención. */
    protected void cambiar(Estado nuevo, int ranura) throws InterruptedException {
        ctx.control().puntoSeguro();
        publicarEstado(nuevo, ranura);
    }

    /** Duración con ±20 % de variación para que no todo ocurra en lockstep. */
    protected static long variar(long ms) {
        return Math.round(ms * (0.8 + 0.4 * ThreadLocalRandom.current().nextDouble()));
    }
}
