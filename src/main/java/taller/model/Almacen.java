package taller.model;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Almacén de refacciones: buffer acotado (productor-consumidor) con ReentrantLock y dos Condition.
 * Los mecánicos esperan en {@code hayStock} y el proveedor en {@code hayEspacio}.
 */
public final class Almacen {
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition hayStock = lock.newCondition();
    private final Condition hayEspacio = lock.newCondition();
    private final int capacidad;
    private int stock; // protegido por lock
    private final Publicador publicador;

    public Almacen(int capacidad, int stockInicial, Publicador publicador) {
        if (capacidad < 1 || stockInicial < 0 || stockInicial > capacidad)
            throw new IllegalArgumentException("Capacidad o stock inicial inválidos");
        this.capacidad = capacidad;
        this.stock = stockInicial;
        this.publicador = publicador;
    }

    /** Retira una refacción; espera mientras el almacén esté vacío. */
    public void retirar() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (stock == 0) hayStock.await();
            stock--;
            hayEspacio.signalAll();
            publicador.publicar(EventoSimulacion.almacen(stock, capacidad));
        } finally {
            lock.unlock();
        }
    }

    /** Repone {@code unidades}; espera mientras no quepan. */
    public void reponer(int unidades) throws InterruptedException {
        if (unidades < 1 || unidades > capacidad) throw new IllegalArgumentException("Lote inválido: " + unidades);
        lock.lockInterruptibly();
        try {
            while (stock + unidades > capacidad) hayEspacio.await();
            stock += unidades;
            hayStock.signalAll();
            publicador.publicar(EventoSimulacion.almacen(stock, capacidad));
        } finally {
            lock.unlock();
        }
    }

    public int stock() {
        lock.lock();
        try { return stock; } finally { lock.unlock(); }
    }

    public int capacidad() { return capacidad; }
}
