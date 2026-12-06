package taller.model;

import java.util.concurrent.Semaphore;

/**
 * Elevadores del taller: N unidades idénticas protegidas por un semáforo contador justo (FIFO, sin inanición).
 * Además de los permisos se lleva el control de qué ranura física ocupa cada auto, para dibujarla.
 */
public final class Elevadores {
    private final Semaphore permisos;
    private final boolean[] ocupado;
    private final long[] inicio;
    private final Object cerrojo = new Object();
    private final ControlSimulacion control;
    private final Estadisticas estadisticas;
    private final Publicador publicador;

    public Elevadores(int cantidad, ControlSimulacion control, Estadisticas estadisticas, Publicador publicador) {
        this.permisos = new Semaphore(cantidad, true);
        this.ocupado = new boolean[cantidad];
        this.inicio = new long[cantidad];
        this.control = control;
        this.estadisticas = estadisticas;
        this.publicador = publicador;
    }

    /** Bloquea hasta que haya un elevador libre y devuelve su ranura (0..N-1). */
    public int adquirir() throws InterruptedException {
        permisos.acquire();
        int ranura;
        synchronized (cerrojo) {
            ranura = primeraLibre();
            ocupado[ranura] = true;
            inicio[ranura] = control.tiempoActivoMs();
        }
        publicador.publicar(EventoSimulacion.elevador(ranura, true));
        return ranura;
    }

    /** Libera la ranura. Se marca libre y se notifica ANTES de devolver el permiso, así nadie la reclama antes. */
    public void liberar(int ranura) {
        synchronized (cerrojo) {
            ocupado[ranura] = false;
            estadisticas.usoElevador(control.tiempoActivoMs() - inicio[ranura]);
        }
        publicador.publicar(EventoSimulacion.elevador(ranura, false));
        permisos.release();
    }

    public int capacidad() { return ocupado.length; }

    public int ocupados() { return ocupado.length - permisos.availablePermits(); }

    public int permisosDisponibles() { return permisos.availablePermits(); }

    private int primeraLibre() {
        for (int i = 0; i < ocupado.length; i++) if (!ocupado[i]) return i;
        throw new IllegalStateException("Invariante rota: hay permiso pero no hay ranura libre");
    }
}
