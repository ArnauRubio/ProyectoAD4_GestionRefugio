package Models;

import java.time.LocalDate;
import java.util.Date;

/**
 * Visita o revisión asociada a una adopción.
 * Se guarda dentro del documento de la adopción.
 */
public class Seguimiento {

    private Date fecha;
    private String comentario;
    private Adopcion adopcion;

    public Seguimiento() {
    }

    /** Crea un seguimiento con su fecha, comentario y adopción asociada. */
    public Seguimiento(Date fecha, String comentario, Adopcion adopcion) {
        this.fecha = fecha;
        this.comentario = comentario;
        this.adopcion = adopcion;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    @Override
    public String toString() {
        return fecha + " - " + comentario;
    }
}
