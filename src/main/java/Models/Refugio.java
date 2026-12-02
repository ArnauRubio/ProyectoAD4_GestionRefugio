package Models;

import java.util.Date;

/** Datos generales y de contacto del refugio. */
public class Refugio {
    private String nombre;
    private String cif;
    private Date fechaApertura;
    private String direccion;
    private String telefono;
    private String email;

    public Refugio() {
    }

    /** Crea el refugio con sus datos generales y de contacto. */
    public Refugio(String nombre, String cif, Date fechaApertura, String direccion,
                   String telefono, String email) {
        this.nombre = nombre;
        this.cif = cif;
        this.fechaApertura = fechaApertura;
        this.direccion = direccion;
        this.telefono = telefono;
        this.email = email;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCif() {
        return cif;
    }

    public void setCif(String cif) {
        this.cif = cif;
    }

    public Date getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(Date fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String toString() {
        return "  " + nombre + "  (CIF: " + cif + ")\n"
                + "  Abierto desde: " + fechaApertura + "\n"
                + "  Dirección: " + direccion + "\n"
                + "  Contacto: " + telefono + " | " + email;
    }
}
