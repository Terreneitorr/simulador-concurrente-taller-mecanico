package taller.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ConfiguracionTest {

    @Test
    void laConfiguracionPorDefectoEsValida() {
        assertTrue(Configuracion.porDefecto().errores().isEmpty());
    }

    @Test
    void detectaValoresFueraDeRango() {
        Configuracion mala = new Configuracion(0, 4, 1, 9, 4, 6, 7, 10, 3000, 4000);
        assertEquals(4, mala.errores().size(), mala.errores().toString());
        assertThrows(IllegalArgumentException.class, mala::validar);
    }

    @Test
    void elStockInicialNoPuedeSuperarLaCapacidad() {
        Configuracion c = new Configuracion(8, 4, 1, 2, 4, 3, 5, 1500, 3000, 4000);
        assertFalse(c.errores().isEmpty());
    }
}
