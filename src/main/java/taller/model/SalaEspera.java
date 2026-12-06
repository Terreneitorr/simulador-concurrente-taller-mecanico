package taller.model;

import java.util.ArrayDeque;

/**
 * Sala de espera: monitor con synchronized + wait()/notifyAll() (problema del barbero dormilón).
 * Los clientes entran si hay lugar (si no, se van); los mecánicos duermen mientras la sala está vacía.
 */
public final class SalaEspera {
    private final int capacidad;
    private final ArrayDeque<Cliente> cola = new ArrayDeque<>();
    private final ControlSimulacion control;
    private final Publicador publicador;

    public SalaEspera(int capacidad, ControlSimulacion control, Publicador publicador) {
        this.capacidad = capacidad;
        this.control = control;
        this.publicador = publicador;
    }

    /** @return false si la sala está llena (el cliente se va sin ser atendido). */
    public synchronized boolean entrar(Cliente cliente) {
        if (cola.size() >= capacidad) return false;
        cliente.marcarEntrada(control.tiempoActivoMs());
        cliente.publicarEstado(Estado.EN_SALA, -1); // dentro del monitor: ningún mecánico puede adelantarse
        cola.addLast(cliente);
        publicador.publicar(EventoSimulacion.sala(cola.size(), capacidad));
        notifyAll();
        return true;
    }

    /** Bloquea mientras no haya clientes. {@code alDormir} se ejecuta una vez si el mecánico tiene que dormirse. */
    public synchronized Cliente tomar(Runnable alDormir) throws InterruptedException {
        boolean avisado = false;
        while (cola.isEmpty()) {          // while, no if: protege de despertares espurios
            if (!avisado) { alDormir.run(); avisado = true; }
            wait();
        }
        Cliente c = cola.pollFirst();
        publicador.publicar(EventoSimulacion.sala(cola.size(), capacidad));
        return c;
    }

    public synchronized int ocupados() { return cola.size(); }

    public int capacidad() { return capacidad; }
}
