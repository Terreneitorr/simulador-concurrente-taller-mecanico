package taller.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class SalaEsperaTest {

    @Test
    void rechazaClientesCuandoEstaLlena() {
        Escenario esc = new Escenario(2, 2, 6, 3);
        assertTrue(esc.sala.entrar(esc.cliente(1)));
        assertTrue(esc.sala.entrar(esc.cliente(2)));
        assertFalse(esc.sala.entrar(esc.cliente(3)), "con la sala llena el cliente se va");
        assertEquals(2, esc.sala.ocupados());
    }

    @Test
    void elMecanicoDuermeSinClientesYLoDespiertaElQueLlega() throws Exception {
        Escenario esc = new Escenario(2, 3, 6, 3);
        AtomicBoolean durmio = new AtomicBoolean();
        AtomicReference<Cliente> atendido = new AtomicReference<>();
        Thread mecanico = new Thread(() -> {
            try { atendido.set(esc.sala.tomar(() -> durmio.set(true))); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        mecanico.start();
        Escenario.dormir(150);
        assertTrue(durmio.get(), "debe avisar que se durmió");
        assertTrue(mecanico.isAlive(), "debe seguir dormido");
        Cliente c = esc.cliente(1);
        assertTrue(esc.sala.entrar(c));
        mecanico.join(2000);
        assertFalse(mecanico.isAlive());
        assertSame(c, atendido.get());
    }

    @Test
    void atiendeEnOrdenDeLlegada() throws Exception {
        Escenario esc = new Escenario(2, 3, 6, 3);
        Cliente a = esc.cliente(1), b = esc.cliente(2);
        esc.sala.entrar(a);
        esc.sala.entrar(b);
        assertSame(a, esc.sala.tomar(() -> { }));
        assertSame(b, esc.sala.tomar(() -> { }));
        assertEquals(0, esc.sala.ocupados());
    }
}
