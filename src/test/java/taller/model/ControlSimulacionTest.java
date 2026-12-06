package taller.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ControlSimulacionTest {

    @Test
    void pausarDetieneElTrabajoYReanudarLoContinua() throws Exception {
        ControlSimulacion c = new ControlSimulacion();
        c.iniciarReloj();
        AtomicInteger pasos = new AtomicInteger();
        Thread t = new Thread(() -> {
            try { while (true) { c.dormir(10); pasos.incrementAndGet(); } } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        t.setDaemon(true);
        t.start();
        Escenario.dormir(150);
        c.pausar();
        Escenario.dormir(100);          // deja que termine el paso en curso
        int congelado = pasos.get();
        Escenario.dormir(250);
        assertEquals(congelado, pasos.get(), "en pausa no debe avanzar");
        c.reanudar();
        Escenario.dormir(150);
        assertTrue(pasos.get() > congelado, "al reanudar debe continuar sin perder su estado");
        c.detener();
        t.join(2000);
        assertFalse(t.isAlive());
    }

    @Test
    void detenerLiberaALosPausadosConUnaInterrupcion() throws Exception {
        ControlSimulacion c = new ControlSimulacion();
        c.iniciarReloj();
        c.pausar();
        AtomicBoolean interrumpido = new AtomicBoolean();
        Thread t = new Thread(() -> {
            try { c.puntoSeguro(); } catch (InterruptedException e) { interrumpido.set(true); }
        });
        t.start();
        Escenario.dormir(100);
        assertTrue(t.isAlive());
        c.detener();
        t.join(2000);
        assertFalse(t.isAlive());
        assertTrue(interrumpido.get());
    }

    @Test
    void elTiempoActivoNoCuentaLasPausas() throws Exception {
        ControlSimulacion c = new ControlSimulacion();
        c.iniciarReloj();
        Escenario.dormir(100);
        c.pausar();
        long alPausar = c.tiempoActivoMs();
        Escenario.dormir(300);
        assertTrue(c.tiempoActivoMs() - alPausar < 40, "el reloj debe estar congelado");
        c.reanudar();
        assertTrue(c.tiempoActivoMs() < 250, "los 300 ms de pausa no deben contarse");
    }

    @Test
    void laVelocidadAcortaLosTiempos() throws Exception {
        ControlSimulacion c = new ControlSimulacion();
        c.iniciarReloj();
        c.setVelocidad(4);
        long t0 = System.nanoTime();
        c.dormir(400);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertTrue(ms < 300, "400 ms a 4x deben tardar ~100 ms, tardó " + ms);
    }

    @Test
    void rechazaVelocidadesInvalidas() {
        ControlSimulacion c = new ControlSimulacion();
        assertThrows(IllegalArgumentException.class, () -> c.setVelocidad(0));
        assertThrows(IllegalArgumentException.class, () -> c.setVelocidad(100));
    }
}
