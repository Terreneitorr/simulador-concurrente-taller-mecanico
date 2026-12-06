package taller.model;

import java.util.ArrayList;
import java.util.List;

/** Parámetros de una simulación. Los tiempos están en milisegundos "de simulación" (se escalan con la velocidad). */
public record Configuracion(int clientes, int mecanicos, int proveedores, int elevadores,
                            int capacidadSala, int capacidadAlmacen, int stockInicial,
                            int llegadaMs, int reparacionMs, int reposicionMs) {

    public static final int MAX_ELEVADORES = 3;

    public static Configuracion porDefecto() {
        return new Configuracion(8, 4, 1, 2, 4, 6, 3, 1500, 3000, 4000);
    }

    /** Lista de problemas de validación; vacía si todo es correcto. */
    public List<String> errores() {
        List<String> e = new ArrayList<>();
        rango(e, "Clientes", clientes, 1, 30);
        rango(e, "Mecánicos", mecanicos, 1, 8);
        rango(e, "Proveedores", proveedores, 1, 3);
        rango(e, "Elevadores", elevadores, 1, MAX_ELEVADORES);
        rango(e, "Capacidad de la sala", capacidadSala, 1, 8);
        rango(e, "Capacidad del almacén", capacidadAlmacen, 1, 12);
        rango(e, "Stock inicial", stockInicial, 0, capacidadAlmacen);
        rango(e, "Llegada de clientes (ms)", llegadaMs, 50, 10_000);
        rango(e, "Reparación (ms)", reparacionMs, 50, 20_000);
        rango(e, "Reposición (ms)", reposicionMs, 50, 20_000);
        return e;
    }

    public void validar() {
        List<String> e = errores();
        if (!e.isEmpty()) throw new IllegalArgumentException(String.join("; ", e));
    }

    private static void rango(List<String> e, String nombre, int v, int min, int max) {
        if (v < min || v > max) e.add(nombre + " debe estar entre " + min + " y " + max);
    }
}
