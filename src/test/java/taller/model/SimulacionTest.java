package taller.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class SimulacionTest {
    private static final Configuracion RAPIDA = new Configuracion(12, 4, 1, 2, 3, 4, 1, 80, 200, 150);

    private static void comprobarInvariantes(Simulacion s, Configuracion c) {
        Estadisticas.Resumen r = s.resumen();
        assertEquals(c.clientes(), r.atendidos() + r.perdidos(), "cada cliente se atiende o se pierde, ninguno desaparece");
        assertEquals(c.elevadores(), s.elevadores().permisosDisponibles(), "todos los permisos de elevador regresaron");
        assertEquals(0, s.sala().ocupados(), "la sala quedó vacía");
        assertTrue(s.almacen().stock() >= 0 && s.almacen().stock() <= c.capacidadAlmacen());
        assertTrue(s.hilosTerminados(), "no deben quedar hilos activos");
    }

    @Test
    void terminaConsistenteYSinHilosActivos() throws Exception {
        Simulacion s = new Simulacion(RAPIDA);
        s.setVelocidad(8);
        s.iniciar();
        assertTrue(s.esperarFin(30_000), "la simulación debe terminar");
        comprobarInvariantes(s, RAPIDA);
    }

    @Test
    void variasEjecucionesConContencionNoFallan() throws Exception {
        Configuracion estres = new Configuracion(25, 6, 2, 1, 2, 2, 0, 50, 100, 60);
        for (int i = 0; i < 5; i++) {
            Simulacion s = new Simulacion(estres);
            s.setVelocidad(8);
            s.iniciar();
            assertTrue(s.esperarFin(30_000), "interbloqueo en la ejecución " + i);
            comprobarInvariantes(s, estres);
        }
    }

    @Test
    void detenerCierraTodosLosHilosAunEnPausa() throws Exception {
        Simulacion s = new Simulacion(Configuracion.porDefecto());
        s.iniciar();
        Escenario.dormir(400);
        s.pausar();
        Escenario.dormir(100);
        s.detener();
        assertTrue(s.esperarFin(5000));
        assertTrue(s.hilosTerminados());
        assertEquals(Configuracion.porDefecto().elevadores(), s.elevadores().permisosDisponibles(),
                "al detener también se liberan los elevadores");
    }

    @Test
    void notificaEventosYElResumenFinalALosObservadores() throws Exception {
        Simulacion s = new Simulacion(RAPIDA);
        AtomicInteger eventos = new AtomicInteger();
        AtomicReference<Estadisticas.Resumen> fin = new AtomicReference<>();
        s.agregarObservador(e -> {
            eventos.incrementAndGet();
            if (e.tipo() == EventoSimulacion.Tipo.TERMINADA) fin.set(e.resumen());
        });
        s.setVelocidad(8);
        s.iniciar();
        assertTrue(s.esperarFin(30_000));
        assertTrue(eventos.get() > RAPIDA.clientes());
        assertNotNull(fin.get());
        assertEquals(RAPIDA.clientes(), fin.get().atendidos() + fin.get().perdidos());
    }

    @Test
    void noSePuedeIniciarDosVecesNiConConfiguracionInvalida() {
        Simulacion s = new Simulacion(RAPIDA);
        s.iniciar();
        assertThrows(IllegalStateException.class, s::iniciar);
        s.detener();
        assertThrows(IllegalArgumentException.class, () -> new Simulacion(new Configuracion(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)));
    }
}
