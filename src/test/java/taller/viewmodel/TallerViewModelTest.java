package taller.viewmodel;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import taller.model.Configuracion;
import taller.model.Estado;
import taller.model.TipoActor;
import taller.viewmodel.TallerViewModel.Fase;

/** Pruebas del ViewModel sin interfaz gráfica: un hilo propio hace de "hilo de JavaFX". */
class TallerViewModelTest {
    private static final Configuracion RAPIDA = new Configuracion(10, 3, 1, 2, 3, 4, 1, 80, 200, 150);

    private final ExecutorService hiloUi = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "hilo-ui-prueba");
        t.setDaemon(true);
        return t;
    });
    private final TallerViewModel vm = new TallerViewModel(hiloUi);

    private <T> T enUi(Supplier<T> lectura) throws Exception {
        return hiloUi.submit(lectura::get).get();
    }

    private boolean esperarFase(Fase esperada, long timeoutMs) throws Exception {
        long limite = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < limite) {
            if (enUi(() -> vm.faseProperty().get()) == esperada) return true;
            Thread.sleep(20);
        }
        return false;
    }

    @Test
    void unaConfiguracionInvalidaNoArrancaYExplicaElMotivo() throws Exception {
        assertFalse(vm.iniciar(new Configuracion(0, 4, 1, 2, 4, 6, 3, 1500, 3000, 4000)));
        assertTrue(enUi(() -> vm.errorProperty().get()).contains("Clientes"));
        assertEquals(Fase.CONFIGURANDO, enUi(() -> vm.faseProperty().get()));
    }

    @Test
    void laSimulacionTerminaYElViewModelReflejaElResultado() throws Exception {
        vm.setVelocidad(8);
        assertTrue(vm.iniciar(RAPIDA));
        assertTrue(esperarFase(Fase.TERMINADA, 30_000), "debe llegar a TERMINADA");
        assertEquals(RAPIDA.clientes() + RAPIDA.mecanicos() + RAPIDA.proveedores(), (int) enUi(() -> vm.actores().size()));
        assertEquals(RAPIDA.clientes(), (int) enUi(() -> vm.atendidosProperty().get() + vm.perdidosProperty().get()));
        assertEquals(0, (int) enUi(() -> vm.elevadoresOcupadosProperty().get()));
        assertTrue(enUi(() -> vm.actores().stream()
                .filter(a -> a.tipo() == TipoActor.CLIENTE)
                .allMatch(a -> a.estadoProperty().get() == Estado.TERMINADO || a.estadoProperty().get() == Estado.SE_VA)));
    }

    @Test
    void pausarReanudarYDetenerCambianLaFase() throws Exception {
        assertTrue(vm.iniciar(Configuracion.porDefecto()));
        assertTrue(esperarFase(Fase.EJECUTANDO, 2000));
        vm.pausar();
        assertTrue(esperarFase(Fase.PAUSADA, 2000));
        vm.reanudar();
        assertTrue(esperarFase(Fase.EJECUTANDO, 2000));
        vm.detener();
        assertTrue(esperarFase(Fase.TERMINADA, 10_000), "al detener debe terminar ordenadamente");
    }

    @Test
    void nuevaSimulacionLimpiaLaEscenaYVuelveAConfigurar() throws Exception {
        vm.setVelocidad(8);
        assertTrue(vm.iniciar(RAPIDA));
        assertTrue(esperarFase(Fase.TERMINADA, 30_000));
        vm.nuevaSimulacion();
        assertTrue(esperarFase(Fase.CONFIGURANDO, 2000));
        assertEquals(0, (int) enUi(() -> vm.actores().size()));
        assertEquals(0, (int) enUi(() -> vm.atendidosProperty().get()));
    }

    @Test
    void rechazaVelocidadesFueraDeRango() {
        assertThrows(IllegalArgumentException.class, () -> vm.setVelocidad(0));
        assertThrows(IllegalArgumentException.class, () -> vm.setVelocidad(50));
    }
}
