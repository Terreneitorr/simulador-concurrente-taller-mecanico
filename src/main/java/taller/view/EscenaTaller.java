package taller.view;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.Entity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.ListChangeListener;
import javafx.scene.Group;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import taller.model.Estado;
import taller.model.TipoActor;
import taller.viewmodel.ActorVM;
import taller.viewmodel.TallerViewModel;
import taller.viewmodel.TallerViewModel.Fase;

/**
 * Escena FXGL: cada actor es una entidad que se mueve y cambia de sprite según su estado, y los recursos
 * (elevadores, sala, almacén) muestran su ocupación. Solo lee propiedades del ViewModel; no contiene lógica de sincronización.
 */
public final class EscenaTaller {
    private static final double ANCHO = 1280, ALTO = 720;
    private static final double AUTO_W = 120, AUTO_H = 64;
    private static final double MEC_W = 76, MEC_H = 92;
    private static final double CAMION_W = 210, CAMION_H = 88;
    private static final double ELEV_Y = 590, ELEV_H = 64;
    private static final double ALM_X = 1010, ALM_Y = 500, ALM_W = 180, ALM_H = 124;
    private static final String[] COLORES = {"rojo", "azul", "verde", "amarillo"};
    private static final Color[] COLORES_RESPALDO = {Color.CRIMSON, Color.DODGERBLUE, Color.SEAGREEN, Color.GOLD};

    private final TallerViewModel vm;
    private final Map<String, VistaActor> vistas = new HashMap<>();
    private final List<VistaActor> colaSala = new ArrayList<>();
    private final List<VistaActor> colaElevador = new ArrayList<>();
    private final List<Entity> recursos = new ArrayList<>();
    private final List<ImageView> imagenesElevador = new ArrayList<>();
    private ImageView imagenAlmacen;
    private int nivelAlmacenMostrado = -1;
    private Efectos efectos;
    private double reloj;

    public EscenaTaller(TallerViewModel vm) { this.vm = vm; }

    public void construir() {
        FXGL.entityBuilder().at(0, 0).view(Sprites.fondo(ANCHO, ALTO)).zIndex(-10).buildAndAttach();
        Group capaEfectos = new Group();
        capaEfectos.setMouseTransparent(true);
        FXGL.entityBuilder().at(0, 0).view(capaEfectos).zIndex(40).buildAndAttach();
        efectos = new Efectos(capaEfectos);

        vm.actores().addListener((ListChangeListener<ActorVM>) cambio -> {
            while (cambio.next()) {
                if (cambio.wasAdded()) cambio.getAddedSubList().forEach(this::crearVista);
            }
        });
        vm.faseProperty().addListener((o, anterior, nueva) -> {
            if (nueva == Fase.EJECUTANDO && anterior == Fase.CONFIGURANDO) construirRecursos();
            if (nueva == Fase.CONFIGURANDO) limpiar();
        });
        vm.elevadorOcupado().addListener((ListChangeListener<Boolean>) c -> actualizarElevadores());
        vm.almacenStockProperty().addListener((o, a, n) -> actualizarAlmacen());
        vm.almacenCapacidadProperty().addListener((o, a, n) -> actualizarAlmacen());
    }

    /** Se llama en cada cuadro de FXGL: mueve a los actores, los anima y lanza los efectos. */
    public void alActualizar(double tpf) {
        boolean pausa = vm.faseProperty().get() == Fase.PAUSADA;
        if (!pausa) reloj += tpf;
        double k = 1 - Math.exp(-tpf * 5 * Math.max(1, vm.velocidadProperty().get()));
        for (VistaActor v : vistas.values()) {
            double x0 = v.entidad.getX(), y0 = v.entidad.getY();
            boolean llego = v.moverHaciaObjetivo(k);
            double dx = v.entidad.getX() - x0, dy = v.entidad.getY() - y0;
            boolean moviendo = !llego && Math.abs(dx) + Math.abs(dy) > 0.4;
            Estado e = v.actor.estadoProperty().get();
            boolean oculto = e == Estado.POR_LLEGAR || (llego && (e == Estado.TERMINADO || e == Estado.SE_VA));
            double opacidad = v.raiz.getOpacity() + ((oculto ? 0 : 1) - v.raiz.getOpacity()) * Math.min(1, tpf * 8);
            v.raiz.setOpacity(opacidad);
            v.raiz.setVisible(opacidad > 0.02);
            if (!pausa) animar(v, e, moviendo, dx, tpf);
        }
    }

    private void animar(VistaActor v, Estado e, boolean moviendo, double dx, double tpf) {
        double t = reloj + v.fase;
        double x = v.entidad.getX(), y = v.entidad.getY();
        switch (v.actor.tipo()) {
            case CLIENTE -> {
                if (Math.abs(dx) > 0.3) v.voltear(dx < 0);
                v.imagen.setTranslateY(moviendo ? Math.sin(t * 18) * 1.6 : 0);
                v.imagen.setRotate(moviendo ? Math.sin(t * 9) * 1.2 : 0);
                v.imagen.setTranslateX(e == Estado.EN_REPARACION && hayMecanicoTrabajando(v) ? Math.sin(reloj * 45) * 0.9 : 0);
                if (moviendo) {
                    v.acumuladoHumo += tpf;
                    if (v.acumuladoHumo > 0.12) {
                        v.acumuladoHumo = 0;
                        efectos.humo(x + (v.mirandoIzquierda ? AUTO_W - 8 : 8), y + AUTO_H - 8);
                    }
                }
            }
            case MECANICO -> {
                if (Math.abs(dx) > 0.3) v.voltear(dx < 0);
                if (moviendo) {
                    v.imagen.setTranslateY(-Math.abs(Math.sin(t * 12)) * 5);
                    v.imagen.setRotate(Math.sin(t * 12) * 3);
                    v.imagen.setScaleY(1);
                } else {
                    v.imagen.setRotate(0);
                    v.imagen.setTranslateY(e == Estado.DORMIDO ? Math.sin(t * 2) * 1.5 : 0);
                    v.imagen.setScaleY(1 + 0.015 * Math.sin(t * 3));
                }
                if (e == Estado.REPARANDO) {
                    // alterna dos poses (llave arriba / llave abajo) para que se vea el golpe de trabajo
                    ponerSprite(v, ((int) (t * 5)) % 2 == 0 ? "mecanico-reparando-1" : "mecanico-reparando-2", MEC_W, MEC_H, Color.DODGERBLUE);
                    v.acumuladoChispa += tpf;
                    if (v.acumuladoChispa > 0.09) { v.acumuladoChispa = 0; efectos.chispa(x + MEC_W - 6, y + 28); }
                }
                if (e == Estado.DORMIDO) {
                    v.acumuladoZeta += tpf;
                    if (v.acumuladoZeta > 0.9) { v.acumuladoZeta = 0; efectos.zeta(x + 50, y + 2); }
                }
            }
            case PROVEEDOR -> v.imagen.setTranslateY(moviendo ? Math.sin(t * 20) * 1.2 : 0);
        }
    }

    private boolean hayMecanicoTrabajando(VistaActor auto) {
        int ranura = auto.actor.ranuraProperty().get();
        for (VistaActor o : vistas.values()) {
            if (o.actor.tipo() == TipoActor.MECANICO && o.actor.estadoProperty().get() == Estado.REPARANDO
                    && o.actor.ranuraProperty().get() == ranura) return true;
        }
        return false;
    }

    // ---------- creación y limpieza ----------

    private void crearVista(ActorVM a) {
        double ancho = switch (a.tipo()) { case CLIENTE -> AUTO_W; case MECANICO -> MEC_W; case PROVEEDOR -> CAMION_W; };
        double alto = switch (a.tipo()) { case CLIENTE -> AUTO_H; case MECANICO -> MEC_H; case PROVEEDOR -> CAMION_H; };
        double[] inicio = posicionInicial(a);

        Ellipse sombra = new Ellipse(ancho / 2, alto - 2, ancho * 0.42, 6);
        sombra.setFill(Color.rgb(0, 0, 0, 0.25));
        ImageView imagen = new ImageView();
        Text etiqueta = texto(a.id(), 12, Color.web("#1B2A35"));
        etiqueta.setX(ancho / 2 - 8);
        etiqueta.setY(a.tipo() == TipoActor.MECANICO ? -10 : -6);
        Text estadoTexto = texto("", 10, Color.web("#37474F"));
        estadoTexto.setY(a.tipo() == TipoActor.MECANICO ? -8 : -20);
        Group raiz = new Group(sombra, imagen, etiqueta, estadoTexto);
        raiz.setOpacity(0);

        Entity entidad = FXGL.entityBuilder().at(inicio[0], inicio[1]).view(raiz).zIndex(zDe(a.tipo())).buildAndAttach();
        VistaActor v = new VistaActor(a, entidad, raiz, imagen, etiqueta, estadoTexto, ancho, alto, inicio[0], inicio[1]);
        vistas.put(a.id(), v);
        a.estadoProperty().addListener((o, anterior, nuevo) -> alCambiarEstado(v));
        alCambiarEstado(v);
    }

    private static Text texto(String s, double tam, Color color) {
        Text t = new Text(s);
        t.setFont(Font.font("System", FontWeight.BOLD, tam));
        t.setFill(color);
        t.setStroke(Color.web("#FFFFFF"));
        t.setStrokeWidth(0.6);
        return t;
    }

    private static String textoDe(Estado e) {
        return switch (e) {
            case LLEGANDO -> "llegando";
            case EN_SALA -> "en sala";
            case ESPERANDO_ELEVADOR -> "espera elevador";
            case EN_REPARACION -> "en reparación";
            case SALIENDO -> "listo";
            case SE_VA -> "sala llena";
            case EN_RUTA -> "en ruta";
            case ESPERANDO_ESPACIO -> "espera espacio";
            case DESCARGANDO -> "descarga";
            default -> "";
        };
    }

    private void construirRecursos() {
        int n = Math.max(1, vm.elevadoresCapacidadProperty().get());
        double paso = 480.0 / n, ancho = paso - 20;
        for (int i = 0; i < n; i++) {
            ImageView iv = Sprites.vista("elevador-libre", ancho, ELEV_H, Color.SLATEGRAY);
            recursos.add(FXGL.entityBuilder().at(410 + i * paso, ELEV_Y).view(iv).zIndex(5).buildAndAttach());
            imagenesElevador.add(iv);
        }
        imagenAlmacen = new ImageView();
        recursos.add(FXGL.entityBuilder().at(ALM_X, ALM_Y).view(imagenAlmacen).zIndex(5).buildAndAttach());
        nivelAlmacenMostrado = -1;
        actualizarElevadores();
        actualizarAlmacen();
    }

    private void limpiar() {
        vistas.values().forEach(v -> v.entidad.removeFromWorld());
        vistas.clear();
        colaSala.clear();
        colaElevador.clear();
        recursos.forEach(Entity::removeFromWorld);
        if (efectos != null) efectos.limpiar();
        recursos.clear();
        imagenesElevador.clear();
        imagenAlmacen = null;
    }

    // ---------- recursos ----------

    private void actualizarElevadores() {
        int n = imagenesElevador.size();
        if (n == 0) return;
        double ancho = 480.0 / n - 20;
        for (int i = 0; i < n && i < vm.elevadorOcupado().size(); i++) {
            boolean ocupado = vm.elevadorOcupado().get(i);
            imagenesElevador.get(i).setImage(Sprites.imagen(ocupado ? "elevador-ocupado" : "elevador-libre", ancho, ELEV_H,
                    ocupado ? Color.INDIANRED : Color.SLATEGRAY));
        }
    }

    private void actualizarAlmacen() {
        if (imagenAlmacen == null) return;
        int cap = Math.max(1, vm.almacenCapacidadProperty().get());
        int nivel = cap <= 6 ? vm.almacenStockProperty().get() : (int) Math.round(vm.almacenStockProperty().get() * 6.0 / cap);
        nivel = Math.max(0, Math.min(6, nivel));
        if (nivel == nivelAlmacenMostrado) return;
        nivelAlmacenMostrado = nivel;
        boolean primera = imagenAlmacen.getImage() == null;
        imagenAlmacen.setImage(Sprites.imagen("almacen-stock-" + nivel, ALM_W, ALM_H, Color.SADDLEBROWN));
        if (!primera) efectos.pulso(imagenAlmacen);
    }

    // ---------- actores ----------

    private void alCambiarEstado(VistaActor v) {
        colaSala.remove(v);
        colaElevador.remove(v);
        Estado e = v.actor.estadoProperty().get();
        if (v.actor.tipo() == TipoActor.CLIENTE) {
            if (e == Estado.EN_SALA) colaSala.add(v);
            if (e == Estado.ESPERANDO_ELEVADOR) colaElevador.add(v);
        }
        elegirSprite(v, e);
        if (v.actor.tipo() != TipoActor.MECANICO) v.estadoTexto.setText(textoDe(e));
        if (v.actor.tipo() == TipoActor.PROVEEDOR && e == Estado.DESCARGANDO) {
            efectos.cajas(v.entidad.getX() + 150, v.entidad.getY() + 40, ALM_X + 30, ALM_Y + 20, 2);
        }
        double[] destino = destinoDe(v, e);
        v.objetivoX = destino[0];
        v.objetivoY = destino[1];
        reubicarColas();
    }

    private void reubicarColas() {
        for (int i = 0; i < colaSala.size(); i++) {
            colaSala.get(i).objetivoX = 60 + (i % 2) * 135;
            colaSala.get(i).objetivoY = 452 + (i / 2) * 54;
        }
        for (int i = 0; i < colaElevador.size(); i++) {
            colaElevador.get(i).objetivoX = Math.min(1160, 420 + i * 100);
            colaElevador.get(i).objetivoY = 335;
        }
    }

    private void elegirSprite(VistaActor v, Estado e) {
        int n = v.actor.numero();
        switch (v.actor.tipo()) {
            case CLIENTE -> ponerSprite(v, "auto-" + COLORES[(n - 1) % 4], AUTO_W, AUTO_H, COLORES_RESPALDO[(n - 1) % 4]);
            case PROVEEDOR -> ponerSprite(v, e == Estado.DESCARGANDO ? "proveedor-descargando" : "proveedor-en-ruta",
                    CAMION_W, CAMION_H, Color.DARKORANGE);
            case MECANICO -> {
                String sprite = switch (e) {
                    case DORMIDO -> "mecanico-dormido";
                    case TOMANDO_CLIENTE -> "mecanico-tomando-cliente";
                    case REPARANDO -> "mecanico-reparando-1";
                    case ENTREGANDO -> "mecanico-entregando";
                    default -> "mecanico-esperando";
                };
                ponerSprite(v, sprite, MEC_W, MEC_H, Color.DODGERBLUE);
            }
        }
    }

    private void ponerSprite(VistaActor v, String nombre, double w, double h, Color respaldo) {
        if (nombre.equals(v.spriteActual)) return;
        v.spriteActual = nombre;
        v.imagen.setImage(Sprites.imagen(nombre, w, h, respaldo));
    }

    private double[] posicionInicial(ActorVM a) {
        return switch (a.tipo()) {
            case CLIENTE -> new double[]{-160, 335};
            case PROVEEDOR -> new double[]{1330, 350};
            case MECANICO -> new double[]{410 + (a.numero() - 1) * 58, 450};
        };
    }

    private double[] destinoDe(VistaActor v, Estado e) {
        ActorVM a = v.actor;
        int n = a.numero();
        int elevadores = Math.max(1, vm.elevadoresCapacidadProperty().get());
        double paso = 480.0 / elevadores, ancho = paso - 20;
        int ranura = Math.max(0, Math.min(elevadores - 1, a.ranuraProperty().get()));
        double ex = 410 + ranura * paso;
        switch (a.tipo()) {
            case CLIENTE:
                return switch (e) {
                    case LLEGANDO -> new double[]{200, 335};
                    case EN_REPARACION -> new double[]{ex + (ancho - AUTO_W) / 2, ELEV_Y + 34 - AUTO_H};
                    case SALIENDO, TERMINADO -> new double[]{1350, 335};
                    case SE_VA -> new double[]{-170, 335};
                    case ESPERANDO_ELEVADOR, EN_SALA -> new double[]{v.objetivoX, v.objetivoY}; // lo fijan las colas
                    default -> new double[]{-160, 335};
                };
            case MECANICO:
                return switch (e) {
                    case TOMANDO_CLIENTE -> new double[]{310, 450 + (n % 3) * 14};
                    case ESPERANDO_REFACCION -> new double[]{930, 450 + (n % 4) * 40};
                    case REPARANDO, ENTREGANDO -> new double[]{ex + ancho - 45, 515};
                    default -> new double[]{410 + (n - 1) * 58, 450};
                };
            default:
                return switch (e) {
                    case ESPERANDO_ESPACIO, DESCARGANDO -> new double[]{1010, 350 - (n - 1) * 46};
                    default -> new double[]{1330, 350 - (n - 1) * 46};
                };
        }
    }

    private static int zDe(TipoActor t) {
        return switch (t) { case CLIENTE -> 10; case PROVEEDOR -> 15; case MECANICO -> 20; };
    }
}