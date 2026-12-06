package taller.view;

import com.almasb.fxgl.dsl.FXGL;
import java.util.List;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import taller.model.Configuracion;
import taller.viewmodel.TallerViewModel;
import taller.viewmodel.TallerViewModel.Fase;

/** Controles de JavaFX sobre la escena: configuración, barra de control, estadísticas y resumen final. */
public final class InterfazTaller {
    private static final String ESTILO_PANEL = "-fx-background-color: rgba(255,255,255,0.96); -fx-background-radius: 12;"
            + " -fx-padding: 18; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 18, 0.2, 0, 4);";
    private static final String ESTILO_BARRA = "-fx-background-color: rgba(20,30,40,0.75); -fx-background-radius: 8; -fx-padding: 6 10;";

    private final TallerViewModel vm;
    private final VBox panelConfiguracion = new VBox(10);
    private final HBox barraControl = new HBox(8);
    private final Label estadisticas = new Label();
    private final VBox panelResumen = new VBox(8);
    private final Label etiquetaSala = etiquetaRecurso();
    private final Label etiquetaElevadores = etiquetaRecurso();
    private final Label etiquetaAlmacen = etiquetaRecurso();

    private Spinner<Integer> clientes, mecanicos, proveedores, elevadores, sala, almacen, stock, llegada, reparacion, reposicion;

    public InterfazTaller(TallerViewModel vm) { this.vm = vm; }

    public void construir() {
        construirConfiguracion();
        construirBarraControl();
        construirEstadisticas();
        construirResumen();

        FXGL.addUINode(panelConfiguracion, 440, 70);
        FXGL.addUINode(barraControl, 10, 8);
        FXGL.addUINode(estadisticas, 10, 692);
        FXGL.addUINode(panelResumen, 440, 140);
        FXGL.addUINode(etiquetaSala, 245, 672);
        FXGL.addUINode(etiquetaElevadores, 560, 672);
        FXGL.addUINode(etiquetaAlmacen, 1075, 672);

        vm.faseProperty().addListener((o, a, nueva) -> mostrar(nueva));
        mostrar(vm.faseProperty().get());
    }

    // ---------- configuración ----------

    private void construirConfiguracion() {
        Configuracion d = Configuracion.porDefecto();
        clientes = spinner(d.clientes());
        mecanicos = spinner(d.mecanicos());
        proveedores = spinner(d.proveedores());
        elevadores = spinner(d.elevadores());
        sala = spinner(d.capacidadSala());
        almacen = spinner(d.capacidadAlmacen());
        stock = spinner(d.stockInicial());
        llegada = spinner(d.llegadaMs());
        reparacion = spinner(d.reparacionMs());
        reposicion = spinner(d.reposicionMs());

        Label titulo = new Label("Configuración del taller");
        titulo.setFont(Font.font("System", FontWeight.BOLD, 20));
        GridPane rejilla = new GridPane();
        rejilla.setHgap(12);
        rejilla.setVgap(6);
        String[] nombres = {"Clientes (1-30)", "Mecánicos (1-8)", "Proveedores (1-3)", "Elevadores (1-3)",
                "Capacidad de la sala (1-8)", "Capacidad del almacén (1-12)", "Stock inicial (0-capacidad)",
                "Llegada de clientes, ms (50-10000)", "Reparación, ms (50-20000)", "Reposición, ms (50-20000)"};
        List<Spinner<Integer>> campos = List.of(clientes, mecanicos, proveedores, elevadores, sala, almacen, stock,
                llegada, reparacion, reposicion);
        for (int i = 0; i < nombres.length; i++) {
            rejilla.add(new Label(nombres[i]), 0, i);
            rejilla.add(campos.get(i), 1, i);
        }
        Label error = new Label();
        error.setTextFill(Color.CRIMSON);
        error.setWrapText(true);
        error.setMaxWidth(380);
        error.textProperty().bind(vm.errorProperty());

        Button iniciar = new Button("Iniciar simulación");
        iniciar.setDefaultButton(true);
        iniciar.setOnAction(ev -> vm.iniciar(new Configuracion(valor(clientes), valor(mecanicos), valor(proveedores),
                valor(elevadores), valor(sala), valor(almacen), valor(stock), valor(llegada), valor(reparacion), valor(reposicion))));
        panelConfiguracion.getChildren().addAll(titulo, rejilla, error, iniciar);
        panelConfiguracion.setStyle(ESTILO_PANEL);
        panelConfiguracion.setPrefWidth(420);
    }

    private static Spinner<Integer> spinner(int inicial) {
        Spinner<Integer> s = new Spinner<>(0, 100_000, inicial);
        s.setEditable(true);
        s.setPrefWidth(110);
        return s;
    }

    /** Lee lo que el usuario escribió aunque no haya pulsado Enter. */
    private static int valor(Spinner<Integer> s) {
        try {
            int v = Integer.parseInt(s.getEditor().getText().trim());
            s.getValueFactory().setValue(v);
            return v;
        } catch (NumberFormatException e) {
            return s.getValue();
        }
    }

    // ---------- barra de control ----------

    private void construirBarraControl() {
        Button pausa = new Button("Pausar");
        pausa.textProperty().bind(Bindings.createStringBinding(
                () -> vm.faseProperty().get() == Fase.PAUSADA ? "Reanudar" : "Pausar", vm.faseProperty()));
        pausa.setOnAction(ev -> {
            if (vm.faseProperty().get() == Fase.PAUSADA) vm.reanudar(); else vm.pausar();
        });
        Button detener = new Button("Detener");
        detener.setOnAction(ev -> vm.detener());

        Label velocidad = new Label("Velocidad:");
        velocidad.setTextFill(Color.WHITE);
        ToggleGroup grupo = new ToggleGroup();
        HBox velocidades = new HBox(4);
        for (double v : new double[]{0.5, 1, 2, 4}) {
            ToggleButton b = new ToggleButton((v == 0.5 ? "0.5" : String.valueOf((int) v)) + "x");
            b.setToggleGroup(grupo);
            b.setSelected(v == 1);
            b.setOnAction(ev -> {
                if (b.isSelected()) vm.setVelocidad(v); else b.setSelected(true);
            });
            velocidades.getChildren().add(b);
        }
        barraControl.getChildren().addAll(pausa, detener, velocidad, velocidades);
        barraControl.setStyle(ESTILO_BARRA);
    }

    // ---------- estadísticas y recursos ----------

    private void construirEstadisticas() {
        estadisticas.setStyle(ESTILO_BARRA);
        estadisticas.setTextFill(Color.WHITE);
        estadisticas.textProperty().bind(Bindings.createStringBinding(() -> String.format(Locale.US,
                        "Atendidos: %d   Perdidos: %d   Espera en sala: %.1f s   Espera de elevador: %.1f s   "
                                + "Espera de refacción: %.1f s   Uso de elevadores: %.0f %%",
                        vm.atendidosProperty().get(), vm.perdidosProperty().get(), vm.esperaSalaSegProperty().get(),
                        vm.esperaElevadorSegProperty().get(), vm.esperaRefaccionSegProperty().get(),
                        vm.ocupacionElevadoresPctProperty().get()),
                vm.atendidosProperty(), vm.perdidosProperty(), vm.esperaSalaSegProperty(), vm.esperaElevadorSegProperty(),
                vm.esperaRefaccionSegProperty(), vm.ocupacionElevadoresPctProperty()));

        etiquetaSala.textProperty().bind(Bindings.createStringBinding(
                () -> vm.salaOcupadaProperty().get() + "/" + vm.salaCapacidadProperty().get() + " autos",
                vm.salaOcupadaProperty(), vm.salaCapacidadProperty()));
        etiquetaElevadores.textProperty().bind(Bindings.createStringBinding(
                () -> vm.elevadoresOcupadosProperty().get() + "/" + vm.elevadoresCapacidadProperty().get() + " ocupados",
                vm.elevadoresOcupadosProperty(), vm.elevadoresCapacidadProperty()));
        etiquetaAlmacen.textProperty().bind(Bindings.createStringBinding(
                () -> "stock " + vm.almacenStockProperty().get() + "/" + vm.almacenCapacidadProperty().get(),
                vm.almacenStockProperty(), vm.almacenCapacidadProperty()));
    }

    private static Label etiquetaRecurso() {
        Label l = new Label();
        l.setStyle("-fx-background-color: rgba(20,30,40,0.75); -fx-background-radius: 6; -fx-padding: 2 8;");
        l.setTextFill(Color.WHITE);
        l.setFont(Font.font("System", FontWeight.BOLD, 13));
        return l;
    }

    // ---------- resumen final ----------

    private void construirResumen() {
        Label titulo = new Label("Simulación terminada");
        titulo.setFont(Font.font("System", FontWeight.BOLD, 20));
        Label detalle = new Label();
        detalle.setFont(Font.font("System", 15));
        detalle.textProperty().bind(Bindings.createStringBinding(() -> String.format(Locale.US,
                        "Clientes atendidos: %d%nClientes perdidos (sala llena): %d%nEspera promedio en sala: %.2f s%n"
                                + "Espera promedio de elevador: %.2f s%nEspera promedio de refacción: %.2f s%n"
                                + "Uso de los elevadores: %.0f %%%nDuración: %.1f s",
                        vm.atendidosProperty().get(), vm.perdidosProperty().get(), vm.esperaSalaSegProperty().get(),
                        vm.esperaElevadorSegProperty().get(), vm.esperaRefaccionSegProperty().get(),
                        vm.ocupacionElevadoresPctProperty().get(), vm.duracionSegProperty().get()),
                vm.atendidosProperty(), vm.perdidosProperty(), vm.esperaSalaSegProperty(), vm.esperaElevadorSegProperty(),
                vm.esperaRefaccionSegProperty(), vm.ocupacionElevadoresPctProperty(), vm.duracionSegProperty()));
        Button nueva = new Button("Nueva simulación");
        nueva.setOnAction(ev -> vm.nuevaSimulacion());
        panelResumen.getChildren().addAll(titulo, detalle, nueva);
        panelResumen.setStyle(ESTILO_PANEL);
        panelResumen.setPrefWidth(400);
    }

    private void mostrar(Fase fase) {
        panelConfiguracion.setVisible(fase == Fase.CONFIGURANDO);
        panelResumen.setVisible(fase == Fase.TERMINADA);
        boolean enCurso = fase == Fase.EJECUTANDO || fase == Fase.PAUSADA;
        barraControl.setVisible(enCurso);
        for (Node n : new Node[]{estadisticas, etiquetaSala, etiquetaElevadores, etiquetaAlmacen}) {
            n.setVisible(fase != Fase.CONFIGURANDO);
        }
    }
}
