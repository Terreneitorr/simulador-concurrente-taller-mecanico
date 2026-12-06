package taller.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ElevadoresTest {

    @Test
    void nuncaHayMasAutosQueElevadores() throws Exception {
        Escenario esc = new Escenario(2, 4, 6, 3);
        AtomicInteger dentro = new AtomicInteger(), maximo = new AtomicInteger();
        List<Thread> hilos = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            hilos.add(new Thread(() -> {
                try {
                    int r = esc.elevadores.adquirir();
                    try {
                        maximo.accumulateAndGet(dentro.incrementAndGet(), Math::max);
                        Escenario.dormir(20);
                        dentro.decrementAndGet();
                    } finally {
                        esc.elevadores.liberar(r);
                    }
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }));
        }
        hilos.forEach(Thread::start);
        for (Thread t : hilos) t.join(5000);
        assertTrue(maximo.get() <= 2, "más de 2 autos a la vez: " + maximo.get());
        assertEquals(2, esc.elevadores.permisosDisponibles(), "todos los permisos deben regresar");
        assertEquals(0, esc.elevadores.ocupados());
    }

    @Test
    void dosAutosNuncaComparteLaMismaRanura() throws Exception {
        Escenario esc = new Escenario(3, 4, 6, 3);
        Set<Integer> enUso = Collections.synchronizedSet(new HashSet<>());
        AtomicInteger repetidas = new AtomicInteger();
        List<Thread> hilos = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            hilos.add(new Thread(() -> {
                try {
                    for (int k = 0; k < 20; k++) {
                        int r = esc.elevadores.adquirir();
                        try {
                            if (!enUso.add(r)) repetidas.incrementAndGet();
                            Thread.yield();
                            enUso.remove(r);
                        } finally {
                            esc.elevadores.liberar(r);
                        }
                    }
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }));
        }
        hilos.forEach(Thread::start);
        for (Thread t : hilos) t.join(10_000);
        assertEquals(0, repetidas.get());
    }

    @Test
    void unHiloEsperaCuandoNoHayElevadorLibre() throws Exception {
        Escenario esc = new Escenario(1, 4, 6, 3);
        int r = esc.elevadores.adquirir();
        Thread otro = new Thread(() -> {
            try { esc.elevadores.liberar(esc.elevadores.adquirir()); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        otro.start();
        Escenario.dormir(150);
        assertTrue(otro.isAlive(), "debe esperar al elevador ocupado");
        esc.elevadores.liberar(r);
        otro.join(2000);
        assertFalse(otro.isAlive());
    }
}
