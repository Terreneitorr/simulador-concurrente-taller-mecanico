package taller.viewmodel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import taller.model.Configuracion;
import taller.model.Estadisticas;
import taller.model.EventoSimulacion;
import taller.model.Simulacion;

/**
 * ViewModel: se suscribe al modelo (Observer), traduce sus eventos a propiedades de JavaFX y expone los comandos.
 * No conoce FXGL ni nodos gráficos. Toda modificación de estado se hace a través del {@code Executor} inyectado
 * (en la aplicación, el hilo de JavaFX; en las pruebas, un hilo propio), nunca desde los hilos de los actores.
 */
public final class TallerViewModel {

    public enum Fase { CONFIGURANDO, EJECUTANDO, PAUSADA, TERMINADA }

    private final Executor ui;

    private final SimpleObjectProperty<Fase> fase = new SimpleObjectProperty<>(Fase.CONFIGURANDO);
    private final SimpleStringProperty error = new SimpleStringProperty("");
    private final SimpleDoubleProperty velocidad = new SimpleDoubleProperty(1.0);
    private final SimpleIntegerProperty elevadoresCapacidad = new SimpleIntegerProperty();
    private final SimpleIntegerProperty elevadoresOcupados = new SimpleIntegerProperty();
    private final SimpleIntegerProperty salaOcupada = new SimpleIntegerProperty();
    private final SimpleIntegerProperty salaCapacidad = new SimpleIntegerProperty();
    private final SimpleIntegerProperty almacenStock = new SimpleIntegerProperty();
    private final SimpleIntegerProperty almacenCapacidad = new SimpleIntegerProperty();
    private final SimpleIntegerProperty atendidos = new SimpleIntegerProperty();
    private final SimpleIntegerProperty perdidos = new SimpleIntegerProperty();
    private final SimpleDoubleProperty esperaSalaSeg = new SimpleDoubleProperty();
    private final SimpleDoubleProperty esperaElevadorSeg = new SimpleDoubleProperty();
    private final SimpleDoubleProperty esperaRefaccionSeg = new SimpleDoubleProperty();
    private final SimpleDoubleProperty ocupacionElevadoresPct = new SimpleDoubleProperty();
    private final SimpleDoubleProperty duracionSeg = new SimpleDoubleProperty();
    private final ObservableList<ActorVM> actores = FXCollections.observableArrayList();
    private final ObservableList<Boolean> elevadorOcupado = FXCollections.observableArrayList();

    // Solo se tocan desde el hilo de la interfaz.
    private final Map<String, ActorVM> porId = new HashMap<>();
    private Simulacion simulacion;
    private int generacion;

    public TallerViewModel(Executor ui) { this.ui = ui; }

    // ---------- comandos ----------

    /** Valida y arranca. Devuelve false (y publica el motivo en {@link #errorProperty()}) si la configuración es inválida. */
    public boolean iniciar(Configuracion cfg) {
        List<String> errores = cfg.errores();
        if (!errores.isEmpty()) {
            ui.execute(() -> error.set(String.join("\n", errores)));
            return false;
        }
        ui.execute(() -> arrancar(cfg));
        return true;
    }

    public void pausar() {
        ui.execute(() -> {
            if (fase.get() == Fase.EJECUTANDO) { simulacion.pausar(); fase.set(Fase.PAUSADA); }
        });
    }

    public void reanudar() {
        ui.execute(() -> {
            if (fase.get() == Fase.PAUSADA) { simulacion.reanudar(); fase.set(Fase.EJECUTANDO); }
        });
    }

    /** Detiene la simulación; la fase pasa a TERMINADA cuando el modelo confirma que todos los hilos cerraron. */
    public void detener() {
        ui.execute(() -> {
            if (fase.get() == Fase.EJECUTANDO || fase.get() == Fase.PAUSADA) simulacion.detener();
        });
    }

    /** Descarta los resultados y vuelve a la pantalla de configuración. */
    public void nuevaSimulacion() {
        ui.execute(() -> {
            if (fase.get() != Fase.TERMINADA) return;
            generacion++;
            simulacion = null;
            limpiar();
            fase.set(Fase.CONFIGURANDO);
        });
    }

    public void setVelocidad(double v) {
        if (v < 0.1 || v > 8) throw new IllegalArgumentException("La velocidad debe estar entre 0.1 y 8");
        ui.execute(() -> {
            velocidad.set(v);
            if (simulacion != null) simulacion.setVelocidad(v);
        });
    }

    // ---------- lógica interna (hilo de la interfaz) ----------

    private void arrancar(Configuracion cfg) {
        if (fase.get() != Fase.CONFIGURANDO) return;
        error.set("");
        Simulacion nueva = new Simulacion(cfg);
        int gen = ++generacion;
        simulacion = nueva;
        limpiar();
        elevadoresCapacidad.set(cfg.elevadores());
        salaCapacidad.set(cfg.capacidadSala());
        almacenCapacidad.set(cfg.capacidadAlmacen());
        almacenStock.set(cfg.stockInicial());
        for (int i = 0; i < cfg.elevadores(); i++) elevadorOcupado.add(false);
        // Los eventos llegan desde los hilos de los actores: se reenvían a la interfaz y se descartan si son de otra simulación.
        nueva.agregarObservador(e -> ui.execute(() -> { if (gen == generacion) aplicar(e); }));
        nueva.setVelocidad(velocidad.get());
        fase.set(Fase.EJECUTANDO);
        nueva.iniciar();
    }

    private void limpiar() {
        porId.clear();
        actores.clear();
        elevadorOcupado.clear();
        elevadoresOcupados.set(0);
        elevadoresCapacidad.set(0);
        salaOcupada.set(0);
        salaCapacidad.set(0);
        almacenStock.set(0);
        almacenCapacidad.set(0);
        aplicarResumen(new Estadisticas.Resumen(0, 0, 0, 0, 0, 0, 0));
    }

    private void aplicar(EventoSimulacion e) {
        switch (e.tipo()) {
            case ACTOR_ESTADO -> {
                ActorVM vm = porId.get(e.actorId());
                if (vm == null) {
                    vm = new ActorVM(e.actorId(), e.tipoActor(), e.estado(), e.a());
                    porId.put(e.actorId(), vm);
                    actores.add(vm);
                } else {
                    vm.actualizar(e.estado(), e.a());
                }
            }
            case ELEVADOR -> {
                if (e.a() >= 0 && e.a() < elevadorOcupado.size()) elevadorOcupado.set(e.a(), e.b() == 1);
                elevadoresOcupados.set((int) elevadorOcupado.stream().filter(Boolean::booleanValue).count());
            }
            case SALA -> { salaOcupada.set(e.a()); salaCapacidad.set(e.b()); }
            case ALMACEN -> { almacenStock.set(e.a()); almacenCapacidad.set(e.b()); }
            case ESTADISTICAS -> aplicarResumen(e.resumen());
            case TERMINADA -> { aplicarResumen(e.resumen()); fase.set(Fase.TERMINADA); }
        }
    }

    private void aplicarResumen(Estadisticas.Resumen r) {
        atendidos.set(r.atendidos());
        perdidos.set(r.perdidos());
        esperaSalaSeg.set(r.esperaSalaMs() / 1000.0);
        esperaElevadorSeg.set(r.esperaElevadorMs() / 1000.0);
        esperaRefaccionSeg.set(r.esperaRefaccionMs() / 1000.0);
        ocupacionElevadoresPct.set(r.ocupacionElevadoresPct());
        duracionSeg.set(r.duracionMs() / 1000.0);
    }

    // ---------- estado observable (solo lectura para la vista) ----------

    public ReadOnlyObjectProperty<Fase> faseProperty() { return fase; }
    public ReadOnlyStringProperty errorProperty() { return error; }
    public ReadOnlyDoubleProperty velocidadProperty() { return velocidad; }
    public ReadOnlyIntegerProperty elevadoresCapacidadProperty() { return elevadoresCapacidad; }
    public ReadOnlyIntegerProperty elevadoresOcupadosProperty() { return elevadoresOcupados; }
    public ReadOnlyIntegerProperty salaOcupadaProperty() { return salaOcupada; }
    public ReadOnlyIntegerProperty salaCapacidadProperty() { return salaCapacidad; }
    public ReadOnlyIntegerProperty almacenStockProperty() { return almacenStock; }
    public ReadOnlyIntegerProperty almacenCapacidadProperty() { return almacenCapacidad; }
    public ReadOnlyIntegerProperty atendidosProperty() { return atendidos; }
    public ReadOnlyIntegerProperty perdidosProperty() { return perdidos; }
    public ReadOnlyDoubleProperty esperaSalaSegProperty() { return esperaSalaSeg; }
    public ReadOnlyDoubleProperty esperaElevadorSegProperty() { return esperaElevadorSeg; }
    public ReadOnlyDoubleProperty esperaRefaccionSegProperty() { return esperaRefaccionSeg; }
    public ReadOnlyDoubleProperty ocupacionElevadoresPctProperty() { return ocupacionElevadoresPct; }
    public ReadOnlyDoubleProperty duracionSegProperty() { return duracionSeg; }
    public ObservableList<ActorVM> actores() { return actores; }
    public ObservableList<Boolean> elevadorOcupado() { return elevadorOcupado; }
}
