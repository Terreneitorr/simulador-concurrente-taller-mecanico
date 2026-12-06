package taller.model;

/** Proveedor: llega con un lote de refacciones y espera a que quepan en el almacén. */
public final class Proveedor extends Actor {
    public static final int LOTE = 2;

    public Proveedor(int numero, Contexto ctx) {
        super("P" + numero, TipoActor.PROVEEDOR, ctx, Estado.EN_RUTA);
    }

    @Override
    public void run() {
        try {
            int lote = Math.min(LOTE, ctx.almacen().capacidad());
            while (true) {
                cambiar(Estado.EN_RUTA, -1);
                ctx.control().dormir(variar(ctx.config().reposicionMs()));
                cambiar(Estado.ESPERANDO_ESPACIO, -1);
                ctx.almacen().reponer(lote);
                cambiar(Estado.DESCARGANDO, -1);
                ctx.control().dormir(900);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
