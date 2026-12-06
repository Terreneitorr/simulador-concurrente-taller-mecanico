package taller.viewmodel;

import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import taller.model.Estado;
import taller.model.TipoActor;

/** Estado observable de un actor, listo para enlazarse desde la vista. Solo se modifica desde el hilo de la interfaz. */
public final class ActorVM {
    private final String id;
    private final TipoActor tipo;
    private final SimpleObjectProperty<Estado> estado;
    private final SimpleIntegerProperty ranura;

    ActorVM(String id, TipoActor tipo, Estado estado, int ranura) {
        this.id = id;
        this.tipo = tipo;
        this.estado = new SimpleObjectProperty<>(estado);
        this.ranura = new SimpleIntegerProperty(ranura);
    }

    void actualizar(Estado nuevo, int nuevaRanura) {
        ranura.set(nuevaRanura);   // primero la ranura: quien escuche el estado ya la encuentra al día
        estado.set(nuevo);
    }

    public String id() { return id; }
    public TipoActor tipo() { return tipo; }
    public ReadOnlyObjectProperty<Estado> estadoProperty() { return estado; }
    public ReadOnlyIntegerProperty ranuraProperty() { return ranura; }

    /** Número del actor (C3 -> 3), útil para elegir color o posición. */
    public int numero() { return Integer.parseInt(id.substring(1)); }
}
