package taller.model;

import java.util.concurrent.CountDownLatch;

/** Todo lo que un actor necesita: recursos compartidos, control y estadísticas. */
public record Contexto(Configuracion config, ControlSimulacion control, Publicador publicador,
                       Estadisticas estadisticas, SalaEspera sala, Elevadores elevadores, Almacen almacen,
                       CountDownLatch clientesPendientes) { }
