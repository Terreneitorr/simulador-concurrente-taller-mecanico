package taller.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AlmacenTest {

    @Test
    void retirarEsperaMientrasEstaVacioYSeDespiertaAlReponer() throws Exception {
        Almacen a = new Almacen(3, 0, new Publicador());
        Thread consumidor = new Thread(() -> {
            try { a.retirar(); } catch (InterruptedException ignorada) { Thread.currentThread().interrupt(); }
        });
        consumidor.start();
        Escenario.dormir(150);
        assertTrue(consumidor.isAlive(), "con el almacén vacío el mecánico debe esperar");
        a.reponer(1);
        consumidor.join(2000);
        assertFalse(consumidor.isAlive());
        assertEquals(0, a.stock());
    }

    @Test
    void reponerEsperaMientrasNoCabeYSeDespiertaAlRetirar() throws Exception {
        Almacen a = new Almacen(2, 2, new Publicador());
        Thread productor = new Thread(() -> {
            try { a.reponer(1); } catch (InterruptedException ignorada) { Thread.currentThread().interrupt(); }
        });
        productor.start();
        Escenario.dormir(150);
        assertTrue(productor.isAlive(), "con el almacén lleno el proveedor debe esperar");
        a.retirar();
        productor.join(2000);
        assertFalse(productor.isAlive());
        assertEquals(2, a.stock());
    }

    @Test
    void variosProductoresYConsumidoresNoPierdenNiDuplicanRefacciones() throws Exception {
        Publicador pub = new Publicador();
        Almacen a = new Almacen(4, 0, pub);
        AtomicInteger fueraDeRango = new AtomicInteger();
        pub.agregar(e -> { if (e.tipo() == EventoSimulacion.Tipo.ALMACEN && (e.a() < 0 || e.a() > e.b())) fueraDeRango.incrementAndGet(); });
        int hilos = 4, porHilo = 100;
        List<Thread> todos = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            todos.add(new Thread(() -> {
                try { for (int k = 0; k < porHilo; k++) a.reponer(1); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }));
            todos.add(new Thread(() -> {
                try { for (int k = 0; k < porHilo; k++) a.retirar(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }));
        }
        todos.forEach(Thread::start);
        for (Thread t : todos) { t.join(10_000); assertFalse(t.isAlive(), "interbloqueo o inanición"); }
        assertEquals(0, a.stock(), "lo producido debe ser igual a lo consumido");
        assertEquals(0, fueraDeRango.get(), "el stock nunca debe salir de [0, capacidad]");
    }

    @Test
    void validaParametros() {
        assertThrows(IllegalArgumentException.class, () -> new Almacen(0, 0, new Publicador()));
        assertThrows(IllegalArgumentException.class, () -> new Almacen(2, 3, new Publicador()));
        Almacen a = new Almacen(2, 0, new Publicador());
        assertThrows(IllegalArgumentException.class, () -> a.reponer(3));
    }
}
