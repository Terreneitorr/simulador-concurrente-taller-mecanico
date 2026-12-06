package taller.model;

/** Estados posibles de los actores. Cada tipo de actor usa un subconjunto. */
public enum Estado {
    // Cliente
    POR_LLEGAR, LLEGANDO, EN_SALA, ESPERANDO_ELEVADOR, EN_REPARACION, SALIENDO, SE_VA, TERMINADO,
    // Mecánico
    DORMIDO, TOMANDO_CLIENTE, ESPERANDO_REFACCION, REPARANDO, ENTREGANDO,
    // Proveedor
    EN_RUTA, ESPERANDO_ESPACIO, DESCARGANDO
}
