package taller.app;

import com.almasb.fxgl.app.GameApplication;
import com.almasb.fxgl.app.GameSettings;
import javafx.application.Platform;
import taller.view.EscenaTaller;
import taller.view.InterfazTaller;
import taller.viewmodel.TallerViewModel;

/** Punto de composición: crea el ViewModel (con el hilo de JavaFX como ejecutor de interfaz) y las dos partes de la vista. */
public class TallerApp extends GameApplication {
    private TallerViewModel vm;
    private EscenaTaller escena;

    @Override
    protected void initSettings(GameSettings settings) {
        settings.setWidth(1280);
        settings.setHeight(720);
        settings.setTitle("Simulador concurrente: taller mecánico");
        settings.setVersion("1.0");
        settings.setMainMenuEnabled(false);
        settings.setGameMenuEnabled(false);
        settings.setIntroEnabled(false);
        settings.setDeveloperMenuEnabled(false);
    }

    @Override
    protected void initGame() {
        vm = new TallerViewModel(Platform::runLater);   // toda actualización visual pasa por el hilo de JavaFX
        escena = new EscenaTaller(vm);
        escena.construir();
    }

    @Override
    protected void initUI() {
        new InterfazTaller(vm).construir();
    }

    @Override
    protected void onUpdate(double tpf) {
        escena.alActualizar(tpf);
    }
}
