package taller.view;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/**
 * Carga los sprites exportados desde Figma (src/main/resources/assets/textures/*.png).
 * Si un PNG no existe, dibuja una figura de respaldo del mismo tamaño para que la simulación siga siendo legible.
 */
final class Sprites {
    private static final Map<String, Image> CACHE = new HashMap<>();

    private Sprites() { }

    static Image imagen(String nombre, double ancho, double alto, Color respaldo) {
        return CACHE.computeIfAbsent(nombre + "@" + ancho + "x" + alto, k -> cargar(nombre, ancho, alto, respaldo));
    }

    static ImageView vista(String nombre, double ancho, double alto, Color respaldo) {
        return new ImageView(imagen(nombre, ancho, alto, respaldo));
    }

    private static Image cargar(String nombre, double ancho, double alto, Color respaldo) {
        URL url = buscar(nombre);
        if (url != null) return new Image(url.toExternalForm(), ancho, alto, false, true);
        Rectangle figura = new Rectangle(ancho, alto, respaldo);
        figura.setArcWidth(14);
        figura.setArcHeight(14);
        figura.setStroke(Color.color(0, 0, 0, 0.5));
        SnapshotParameters parametros = new SnapshotParameters();
        parametros.setFill(Color.TRANSPARENT);
        return figura.snapshot(parametros, null);
    }

    /** Busca "auto-rojo.png" y, si no existe, "auto/rojo.png" (así exporta Figma los nombres con barra). */
    private static URL buscar(String nombre) {
        URL url = Sprites.class.getResource("/assets/textures/" + nombre + ".png");
        if (url == null) url = Sprites.class.getResource("/assets/textures/" + nombre.replaceFirst("-", "/") + ".png");
        return url;
    }

    /** Fondo del taller: el PNG de Figma o, si falta, una versión simple con las tres zonas. */
    static Node fondo(double ancho, double alto) {
        URL url = buscar("fondo-taller");
        if (url != null) return new ImageView(new Image(url.toExternalForm(), ancho, alto, false, true));
        Group g = new Group();
        g.getChildren().add(new Rectangle(ancho, 420, Color.web("#ECEFF1")));
        Rectangle piso = new Rectangle(0, 420, ancho, alto - 420);
        piso.setFill(Color.web("#90A4AE"));
        g.getChildren().add(piso);
        double[][] zonas = {{40, 300}, {400, 500}, {960, 280}};
        for (double[] z : zonas) {
            Rectangle r = new Rectangle(z[0], 440, z[1], 230);
            r.setFill(Color.TRANSPARENT);
            r.setStroke(Color.WHITE);
            r.setStrokeWidth(3);
            r.getStrokeDashArray().addAll(12.0, 8.0);
            g.getChildren().add(r);
        }
        return g;
    }
}
