package taller.model;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

/** Métricas del taller. Todos los contadores son atómicos: los actores las actualizan sin bloqueos. */
public final class Estadisticas {

    public record Resumen(int atendidos, int perdidos, double esperaSalaMs, double esperaElevadorMs,
                          double esperaRefaccionMs, double ocupacionElevadoresPct, long duracionMs) { }

    private final AtomicInteger atendidos = new AtomicInteger();
    private final AtomicInteger perdidos = new AtomicInteger();
    private final LongAdder sumaSala = new LongAdder(), nSala = new LongAdder();
    private final LongAdder sumaElev = new LongAdder(), nElev = new LongAdder();
    private final LongAdder sumaRef = new LongAdder(), nRef = new LongAdder();
    private final LongAdder usoElevadoresMs = new LongAdder();
    private final int elevadores;
    private final ControlSimulacion control;
    private final Publicador publicador;

    public Estadisticas(int elevadores, ControlSimulacion control, Publicador publicador) {
        this.elevadores = elevadores;
        this.control = control;
        this.publicador = publicador;
    }

    public void clienteAtendido() { atendidos.incrementAndGet(); notificar(); }
    public void clientePerdido() { perdidos.incrementAndGet(); notificar(); }
    public void esperaSala(long ms) { sumaSala.add(ms); nSala.increment(); }
    public void esperaElevador(long ms) { sumaElev.add(ms); nElev.increment(); }
    public void esperaRefaccion(long ms) { sumaRef.add(ms); nRef.increment(); }
    public void usoElevador(long ms) { usoElevadoresMs.add(Math.max(0, ms)); }

    public Resumen resumen() {
        long dur = control.tiempoActivoMs();
        double ocup = dur <= 0 ? 0 : Math.min(100.0, 100.0 * usoElevadoresMs.sum() / ((double) dur * elevadores));
        return new Resumen(atendidos.get(), perdidos.get(), media(sumaSala, nSala), media(sumaElev, nElev),
                media(sumaRef, nRef), ocup, dur);
    }

    private static double media(LongAdder suma, LongAdder n) {
        long c = n.sum();
        return c == 0 ? 0 : (double) suma.sum() / c;
    }

    private void notificar() { publicador.publicar(EventoSimulacion.estadisticas(resumen())); }
}
