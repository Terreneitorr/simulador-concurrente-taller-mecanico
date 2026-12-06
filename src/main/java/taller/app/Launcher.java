package taller.app;

import com.almasb.fxgl.app.GameApplication;

/** Clase de arranque (no extiende Application, así funciona con classpath y con "mvn javafx:run"). */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        GameApplication.launch(TallerApp.class, args);
    }
}
