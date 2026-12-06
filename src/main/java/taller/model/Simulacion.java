package taller.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Fachada del modelo: construye los recursos y los actores, arranca un hilo por actor y los termina en orden. */
public final class Simulacion {
    private final Configuracion config;
    private final Publicador publicador = new Publicador();
    private final ControlSimulacion control = new ControlSimulacion();
    private final Estadisticas estadisticas;
    private final Contexto ctx;
    private final List<Actor> actores = new ArrayList<>();
    private final ExecutorService ejecutor;
    private final CountDownLatch fin = new CountDownLatch(1);
    private boolean iniciada; // protegido por this

    public Simulacion(Configuracion config) {
        config.validar();
        this.config = config;
        this.estadisticas = new Estadisticas(config.elevadores(), control, publicador);
        this.ctx = new Contexto(config, control, publicador, estadisticas,
                new SalaEspera(config.capacidadSala(), control, publicador),
                new Elevadores(config.elevadores(), control, estadisticas, publicador),
                new Almacen(config.capacidadAlmacen(), config.stockInicial(), publicador),
                new CountDownLatch(config.clientes()));
        int[] n = {0};
        this.ejecutor = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "actor-" + (++n[0]));   // la fábrica se invoca desde el hilo que llama a submit
            t.setDaemon(true);
            return t;
        });
        for (int i = 1; i <= config.clientes(); i++) actores.add(new Cliente(i, ctx));
        for (int i = 1; i <= config.mecanicos(); i++) actores.add(new Mecanico(i, ctx));
        for (int i = 1; i <= config.proveedores(); i++) actores.add(new Proveedor(i, ctx));
    }

    public void agregarObservador(SimulacionListener l) { publicador.agregar(l); }

    public Configuracion configuracion() { return config; }

    public List<Actor> actores() { return List.copyOf(actores); }

    public Estadisticas.Resumen resumen() { return estadisticas.resumen(); }

    /** Arranca un hilo por actor. */
    public synchronized void iniciar() {
        if (iniciada) throw new IllegalStateException("La simulación ya fue iniciada");
        iniciada = true;
        control.iniciarReloj();
        publicador.publicar(EventoSimulacion.sala(0, ctx.sala().capacidad()));
        publicador.publicar(EventoSimulacion.almacen(ctx.almacen().stock(), ctx.almacen().capacidad()));
        for (Actor a : actores) publicador.publicar(EventoSimulacion.actor(a.tipo(), a.id(), a.estado(), -1));
        for (Actor a : actores) ejecutor.execute(a);
        Thread coordinador = new Thread(this::esperarYCerrar, "coordinador");
        coordinador.setDaemon(true);
        coordinador.start();
    }

    /** Termina cuando todos los clientes salieron, o cuando se detiene; en ambos casos interrumpe a los demás. */
    private void esperarYCerrar() {
        try {
            ctx.clientesPendientes().await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        ejecutor.shutdownNow();                       // interrumpe a mecánicos y proveedores
        try {
            ejecutor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        publicador.publicar(EventoSimulacion.terminada(estadisticas.resumen()));
        fin.countDown();
    }

    public void pausar() { control.pausar(); }
    public void reanudar() { control.reanudar(); }
    public void setVelocidad(double v) { control.setVelocidad(v); }
    public boolean estaPausada() { return control.estaPausada(); }

    /** Detención ordenada: despierta a los pausados e interrumpe a todos; cada hilo libera lo que tenga en finally. */
    public void detener() {
        control.detener();
        ejecutor.shutdownNow();
    }

    /** Espera a que la simulación haya terminado por completo (para pruebas y para cerrar la app). */
    public boolean esperarFin(long timeoutMs) throws InterruptedException {
        return fin.await(timeoutMs, TimeUnit.MILLISECONDS);
    }

    public boolean hilosTerminados() { return ejecutor.isTerminated(); }

    public Almacen almacen() { return ctx.almacen(); }
    public Elevadores elevadores() { return ctx.elevadores(); }
    public SalaEspera sala() { return ctx.sala(); }
}
