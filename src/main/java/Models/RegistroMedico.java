package Models;

import java.time.LocalDate;
import java.util.Date;

/**
 * Registro del historial médico de un animal.
 * Se guarda dentro del documento del animal.
 */
public class RegistroMedico {

    private Date fecha;
    private String descripcion;
    private String veterinario;

    public RegistroMedico() {
    }

    /** Crea un registro médico con fecha, descripción y veterinario. */
    public RegistroMedico(Date fecha, String descripcion, String veterinario) {
        this.fecha = fecha;
        this.descripcion = descripcion;
        this.veterinario = veterinario;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getVeterinario() {
        return veterinario;
    }

    public void setVeterinario(String veterinario) {
        this.veterinario = veterinario;
    }

    @Override
    public String toString() {
        return fecha + " - " + descripcion + " (vet: " + veterinario + ")";
    }
}
