package taller.model;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Pausa, reanudación, velocidad y detención. Los actores llaman a {@link #puntoSeguro()} entre pasos:
 * si la simulación está pausada, esperan en una Condition (nunca se usa Thread.suspend/resume).
 */
public final class ControlSimulacion {
    private static final long PASO_MS = 20;

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition reanudada = lock.newCondition();
    private boolean pausada;                 // protegido por lock
    private long inicioNs, pausadoDesdeNs, pausadoTotalNs; // protegidos por lock
    private volatile boolean detenida;
    private volatile double velocidad = 1.0;

    public void iniciarReloj() {
        lock.lock();
        try { inicioNs = System.nanoTime(); } finally { lock.unlock(); }
    }

    public void pausar() {
        lock.lock();
        try {
            if (!pausada && !detenida) { pausada = true; pausadoDesdeNs = System.nanoTime(); }
        } finally { lock.unlock(); }
    }

    public void reanudar() {
        lock.lock();
        try {
            if (pausada) {
                pausadoTotalNs += System.nanoTime() - pausadoDesdeNs;
                pausada = false;
                reanudada.signalAll();
            }
        } finally { lock.unlock(); }
    }

    public void detener() {
        lock.lock();
        try {
            detenida = true;
            if (pausada) { pausadoTotalNs += System.nanoTime() - pausadoDesdeNs; pausada = false; }
            reanudada.signalAll();
        } finally { lock.unlock(); }
    }

    public boolean estaPausada() {
        lock.lock();
        try { return pausada; } finally { lock.unlock(); }
    }

    public boolean estaDetenida() { return detenida; }

    public double getVelocidad() { return velocidad; }

    public void setVelocidad(double v) {
        if (v < 0.1 || v > 8) throw new IllegalArgumentException("La velocidad debe estar entre 0.1 y 8");
        velocidad = v;
    }

    /** Milisegundos de simulación transcurridos sin contar las pausas. */
    public long tiempoActivoMs() {
        lock.lock();
        try {
            long fin = pausada ? pausadoDesdeNs : System.nanoTime();
            return TimeUnit.NANOSECONDS.toMillis(Math.max(0, fin - inicioNs - pausadoTotalNs));
        } finally { lock.unlock(); }
    }

    /** Punto seguro: bloquea mientras haya pausa y lanza InterruptedException si la simulación se detuvo. */
    public void puntoSeguro() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (pausada && !detenida) reanudada.await();
        } finally { lock.unlock(); }
        if (detenida) throw new InterruptedException("Simulación detenida");
    }

    /** Duerme {@code ms} milisegundos de simulación, respetando pausas y cambios de velocidad en vivo. */
    public void dormir(long ms) throws InterruptedException {
        long restante = ms;
        while (restante > 0) {
            puntoSeguro();
            long paso = Math.min(PASO_MS, restante);
            TimeUnit.NANOSECONDS.sleep((long) (paso * 1_000_000 / velocidad));
            restante -= paso;
        }
    }
}
