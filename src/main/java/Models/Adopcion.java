package Models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Solicitud de adopción asociada a un animal y a un adoptante.
 * Las referencias se guardan por identificador y la baja es lógica.
 */
public class Adopcion {

    private int id;
    private Animal animal;
    private Adoptante adoptante;
    private Date fechaSolicitud;
    private Date fechaResolucion;
    private EstadoAdopcion estado;
    private String observaciones;
    private List<Seguimiento> seguimiento = new ArrayList<>();
    private boolean enRefugio;

    public Adopcion() {
    }

    /**
     * Crea una solicitud pendiente y activa.
     */
    public Adopcion(Animal animal, Adoptante adoptante, Date fechaSolicitud, String observaciones) {
        this.animal = animal;
        this.adoptante = adoptante;
        this.fechaSolicitud = fechaSolicitud;
        this.observaciones = observaciones;
        this.estado = EstadoAdopcion.PENDIENTE;
        this.enRefugio = true;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Animal getAnimal() {
        return animal;
    }

    public void setAnimal(Animal animal) {
        this.animal = animal;
    }

    public Adoptante getAdoptante() {
        return adoptante;
    }

    public void setAdoptante(Adoptante adoptante) {
        this.adoptante = adoptante;
    }

    public Date getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(Date fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public Date getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(Date fechaResolucion) {
        this.fechaResolucion = fechaResolucion;
    }

    public EstadoAdopcion getEstado() {
        return estado;
    }

    public void setEstado(EstadoAdopcion estado) {
        this.estado = estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public List<Seguimiento> getSeguimiento() {
        return seguimiento;
    }

    public void setSeguimiento(List<Seguimiento> seguimiento) {
        this.seguimiento = seguimiento;
    }

    public boolean isEnRefugio() {
        return enRefugio;
    }

    public void setEnRefugio(boolean enRefugio) {
        this.enRefugio = enRefugio;
    }

    @Override
    public String toString() {
        return " animal: " + animal + " | adoptante: " + adoptante
                + " | solicitud: " + fechaSolicitud
                + " | resolución: " + (fechaResolucion == null ? "-" : fechaResolucion)
                + " | estado: " + estado + (!enRefugio ? " (ELIMINADA)" : "")
                + "\n      Obs: " + observaciones;
    }
}
