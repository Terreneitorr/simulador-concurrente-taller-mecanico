package taller.model;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

/** Cliente: llega, espera en la sala, es atendido y se va. Si la sala está llena, se va sin ser atendido. */
public final class Cliente extends Actor {
    private final int numero;
    private final CountDownLatch atendido = new CountDownLatch(1);
    private volatile long entradaMs;

    public Cliente(int numero, Contexto ctx) {
        super("C" + numero, TipoActor.CLIENTE, ctx, Estado.POR_LLEGAR);
        this.numero = numero;
    }

    void marcarEntrada(long ms) { entradaMs = ms; }

    long entradaMs() { return entradaMs; }

    /** Lo invoca el mecánico al terminar la reparación. */
    public void terminar() { atendido.countDown(); }

    @Override
    public void run() {
        try {
            int llegada = ctx.config().llegadaMs();
            ctx.control().dormir((long) (numero - 1) * llegada + ThreadLocalRandom.current().nextInt(llegada / 3 + 1));
            cambiar(Estado.LLEGANDO, -1);
            ctx.control().dormir(variar(700));                // el auto avanza hacia la sala
            if (!ctx.sala().entrar(this)) {
                ctx.estadisticas().clientePerdido();
                cambiar(Estado.SE_VA, -1);
                ctx.control().dormir(900);
                return;
            }
            atendido.await();                                  // espera a que un mecánico termine
            cambiar(Estado.SALIENDO, -1);
            ctx.control().dormir(900);
            cambiar(Estado.TERMINADO, -1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            ctx.clientesPendientes().countDown();
        }
    }
}
