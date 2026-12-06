package taller.model;

/**
 * Mecánico. Orden fijo de adquisición: sala -> elevador -> almacén. El proveedor nunca toma elevadores,
 * así que no existe espera circular y no hay interbloqueo.
 */
public final class Mecanico extends Actor {

    public Mecanico(int numero, Contexto ctx) {
        super("M" + numero, TipoActor.MECANICO, ctx, Estado.DORMIDO);
    }

    @Override
    public void run() {
        try {
            while (true) {
                Cliente cliente = ctx.sala().tomar(() -> publicarEstado(Estado.DORMIDO, -1));
                ctx.estadisticas().esperaSala(ctx.control().tiempoActivoMs() - cliente.entradaMs());
                cambiar(Estado.TOMANDO_CLIENTE, -1);
                ctx.control().dormir(400);

                cliente.publicarEstado(Estado.ESPERANDO_ELEVADOR, -1);
                cambiar(Estado.ESPERANDO_ELEVADOR, -1);
                long t0 = ctx.control().tiempoActivoMs();
                int ranura = ctx.elevadores().adquirir();
                try {
                    ctx.estadisticas().esperaElevador(ctx.control().tiempoActivoMs() - t0);
                    cliente.publicarEstado(Estado.EN_REPARACION, ranura);
                    cambiar(Estado.ESPERANDO_REFACCION, ranura);
                    long t1 = ctx.control().tiempoActivoMs();
                    ctx.almacen().retirar();
                    ctx.estadisticas().esperaRefaccion(ctx.control().tiempoActivoMs() - t1);
                    cambiar(Estado.REPARANDO, ranura);
                    ctx.control().dormir(variar(ctx.config().reparacionMs()));
                    cambiar(Estado.ENTREGANDO, ranura);
                    cliente.terminar();
                    ctx.estadisticas().clienteAtendido();
                    ctx.control().dormir(500);
                } finally {
                    ctx.elevadores().liberar(ranura);          // siempre se devuelve el permiso
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
