package Models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Animal registrado en el refugio, con su historial médico y de adopciones.
 * Las bajas se representan con el indicador {@code enRefugio}.
 */
public class Animal {
    private int id;
    private String nombre;
    private String especie;
    private String raza;
    private int edad;
    private Sexo sexo;
    private String descripcion;
    private Date fechaIngreso;
    private EstadoAnimal estado;
    private List<RegistroMedico> historialMedico = new ArrayList<>();
    private boolean enRefugio;
    private List<Adopcion> adopciones = new ArrayList<>();

    public Animal() {
    }

    /** Crea un animal activo con los datos indicados. */
    public Animal(String nombre, String especie, String raza, int edad, Sexo sexo,
                  String descripcion, Date fechaIngreso, EstadoAnimal estado) {
        this.nombre = nombre;
        this.especie = especie;
        this.raza = raza;
        this.edad = edad;
        this.sexo = sexo;
        this.descripcion = descripcion;
        this.fechaIngreso = fechaIngreso;
        this.estado = estado;
        this.enRefugio = true;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEspecie() {
        return especie;
    }

    public void setEspecie(String especie) {
        this.especie = especie;
    }

    public String getRaza() {
        return raza;
    }

    public void setRaza(String raza) {
        this.raza = raza;
    }

    public int getEdad() {
        return edad;
    }

    public void setEdad(int edad) {
        this.edad = edad;
    }

    public Sexo getSexo() {
        return sexo;
    }

    public void setSexo(Sexo sexo) {
        this.sexo = sexo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Date getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(Date fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public EstadoAnimal getEstado() {
        return estado;
    }

    public void setEstado(EstadoAnimal estado) {
        this.estado = estado;
    }

    public List<RegistroMedico> getHistorialMedico() {
        return historialMedico;
    }

    public void setHistorialMedico(List<RegistroMedico> historialMedico) {
        this.historialMedico = historialMedico;
    }

    public boolean isEnRefugio() {
        return enRefugio;
    }

    public void setEnRefugio(boolean enRefugio) {
        this.enRefugio = enRefugio;
    }

    public List<Adopcion> getAdopciones() {
        if (adopciones == null) {
            adopciones = new ArrayList<>();
        }
        return adopciones;
    }

    public void setAdopciones(List<Adopcion> adopciones) {
        this.adopciones = adopciones == null ? new ArrayList<>() : adopciones;
    }

    @Override
    public String toString() {
        return nombre + " | " + especie + " - " + raza + " | " + edad + " años | "
                + sexo + " | ingreso: " + fechaIngreso + " | estado: " + estado
                + (!enRefugio ? " (ELIMINADO)" : "")
                + "\n      " + descripcion;
    }
}
