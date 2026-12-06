package taller.view;

import java.util.concurrent.ThreadLocalRandom;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

/** Efectos visuales de corta vida (humo, chispas, zzz, cajas). Se dibujan en una capa encima de la escena y se autodestruyen. */
final class Efectos {
    private final Group capa;

    Efectos(Group capa) { this.capa = capa; }

    void limpiar() { capa.getChildren().clear(); }

    /** Nube de humo/polvo que sale del auto al avanzar. */
    void humo(double x, double y) {
        Circle c = new Circle(x, y, 4, Color.rgb(110, 110, 110, 0.45));
        capa.getChildren().add(c);
        reproducir(c, new Timeline(new KeyFrame(Duration.millis(650),
                new KeyValue(c.centerYProperty(), y - 16),
                new KeyValue(c.radiusProperty(), 10),
                new KeyValue(c.opacityProperty(), 0.0))));
    }

    /** Chispa que salta de la herramienta mientras se repara. */
    void chispa(double x, double y) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Circle c = new Circle(x, y, 2.5, r.nextBoolean() ? Color.GOLD : Color.ORANGE);
        capa.getChildren().add(c);
        reproducir(c, new Timeline(new KeyFrame(Duration.millis(420),
                new KeyValue(c.centerXProperty(), x + r.nextDouble(-26, 26), Interpolator.EASE_OUT),
                new KeyValue(c.centerYProperty(), y - 10 - r.nextDouble(0, 24), Interpolator.EASE_OUT),
                new KeyValue(c.opacityProperty(), 0.0))));
    }

    /** "z" que flota sobre el mecánico dormido. */
    void zeta(double x, double y) {
        Text t = new Text(x, y, "z");
        t.setFont(Font.font("System", FontWeight.BOLD, 15));
        t.setFill(Color.web("#455A64"));
        capa.getChildren().add(t);
        reproducir(t, new Timeline(new KeyFrame(Duration.millis(1400),
                new KeyValue(t.yProperty(), y - 34),
                new KeyValue(t.xProperty(), x + 12),
                new KeyValue(t.opacityProperty(), 0.0))));
    }

    /** Cajas que vuelan en arco desde el camión hasta el estante. */
    void cajas(double x0, double y0, double x1, double y1, int cantidad) {
        double cima = Math.min(y0, y1) - 60;
        for (int i = 0; i < cantidad; i++) {
            Rectangle caja = new Rectangle(x0, y0, 22, 22);
            caja.setArcWidth(4);
            caja.setArcHeight(4);
            caja.setFill(Color.web("#D7A86E"));
            caja.setStroke(Color.web("#8D6E63"));
            caja.setStrokeWidth(2);
            caja.setOpacity(0);
            capa.getChildren().add(caja);
            double destinoX = x1 + i * 52;
            Timeline vuelo = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(caja.opacityProperty(), 1.0)),
                    new KeyFrame(Duration.millis(380), new KeyValue(caja.yProperty(), cima, Interpolator.EASE_OUT)),
                    new KeyFrame(Duration.millis(760),
                            new KeyValue(caja.yProperty(), y1, Interpolator.EASE_IN),
                            new KeyValue(caja.xProperty(), destinoX),
                            new KeyValue(caja.opacityProperty(), 0.9)));
            vuelo.setDelay(Duration.millis(i * 260L));
            reproducir(caja, vuelo);
        }
    }

    /** Pequeño "latido" de tamaño para llamar la atención sobre un cambio. */
    void pulso(Node n) {
        n.setScaleX(1.07);
        n.setScaleY(1.07);
        new Timeline(new KeyFrame(Duration.millis(280),
                new KeyValue(n.scaleXProperty(), 1.0), new KeyValue(n.scaleYProperty(), 1.0))).play();
    }

    private void reproducir(Node nodo, Timeline linea) {
        linea.setOnFinished(e -> capa.getChildren().remove(nodo));
        linea.play();
    }
}
