package taller.model;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Sujeto del patrón Observer: registra observadores y les entrega los eventos. */
public final class Publicador {
    private final List<SimulacionListener> oyentes = new CopyOnWriteArrayList<>();

    public void agregar(SimulacionListener l) { oyentes.add(l); }

    public void quitar(SimulacionListener l) { oyentes.remove(l); }

    public void publicar(EventoSimulacion e) {
        for (SimulacionListener l : oyentes) {
            try {
                l.alRecibir(e);
            } catch (RuntimeException ex) {
                // Un observador defectuoso no debe tumbar al hilo del actor.
                System.err.println("Observador falló: " + ex);
            }
        }
    }
}
