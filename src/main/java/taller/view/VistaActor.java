package taller.view;

import com.almasb.fxgl.entity.Entity;
import java.util.concurrent.ThreadLocalRandom;
import javafx.scene.Group;
import javafx.scene.image.ImageView;
import javafx.scene.text.Text;
import taller.viewmodel.ActorVM;

/** Un actor en pantalla: entidad FXGL, nodos (sombra, sprite, etiquetas), objetivo de movimiento y estado de animación. */
final class VistaActor {
    final ActorVM actor;
    final Entity entidad;
    final Group raiz;
    final ImageView imagen;
    final Text etiqueta;
    final Text estadoTexto;
    final double ancho;
    final double alto;
    final double fase = ThreadLocalRandom.current().nextDouble(0, 6.28);
    double objetivoX;
    double objetivoY;
    String spriteActual = "";
    boolean mirandoIzquierda;
    double acumuladoHumo;
    double acumuladoChispa;
    double acumuladoZeta;

    VistaActor(ActorVM actor, Entity entidad, Group raiz, ImageView imagen, Text etiqueta, Text estadoTexto,
               double ancho, double alto, double x, double y) {
        this.actor = actor;
        this.entidad = entidad;
        this.raiz = raiz;
        this.imagen = imagen;
        this.etiqueta = etiqueta;
        this.estadoTexto = estadoTexto;
        this.ancho = ancho;
        this.alto = alto;
        this.objetivoX = x;
        this.objetivoY = y;
    }

    /** Se acerca suavemente al objetivo. Devuelve true si ya llegó. */
    boolean moverHaciaObjetivo(double k) {
        double x = entidad.getX() + (objetivoX - entidad.getX()) * k;
        double y = entidad.getY() + (objetivoY - entidad.getY()) * k;
        entidad.setPosition(x, y);
        return Math.abs(objetivoX - x) < 6 && Math.abs(objetivoY - y) < 6;
    }

    void voltear(boolean izquierda) {
        if (mirandoIzquierda == izquierda) return;
        mirandoIzquierda = izquierda;
        imagen.setScaleX(izquierda ? -1 : 1);
    }
}
