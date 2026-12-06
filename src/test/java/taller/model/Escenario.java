package taller.model;

import java.util.concurrent.CountDownLatch;

/** Arma los recursos del modelo sin hilos de actores, para probarlos de forma aislada. */
final class Escenario {
    final Publicador publicador = new Publicador();
    final ControlSimulacion control = new ControlSimulacion();
    final Estadisticas estadisticas;
    final SalaEspera sala;
    final Elevadores elevadores;
    final Almacen almacen;
    final Contexto ctx;

    Escenario(int elevadores, int capSala, int capAlmacen, int stock) {
        Configuracion cfg = new Configuracion(5, 2, 1, elevadores, capSala, capAlmacen, stock, 100, 100, 100);
        control.iniciarReloj();
        this.estadisticas = new Estadisticas(elevadores, control, publicador);
        this.sala = new SalaEspera(capSala, control, publicador);
        this.elevadores = new Elevadores(elevadores, control, estadisticas, publicador);
        this.almacen = new Almacen(capAlmacen, stock, publicador);
        this.ctx = new Contexto(cfg, control, publicador, estadisticas, sala, this.elevadores, almacen, new CountDownLatch(5));
    }

    Cliente cliente(int n) { return new Cliente(n, ctx); }

    static void dormir(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
