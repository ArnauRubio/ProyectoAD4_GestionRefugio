package Idao;

import Dao.Dao;
import Models.Adopcion;
import Models.Seguimiento;

import java.util.Date;
import java.util.List;

/** Operaciones de persistencia específicas para las adopciones. */
public interface IAdopcionDao extends IDao<Adopcion, Integer> {
    /** Devuelve el siguiente identificador numérico disponible. */
    int siguienteId();

    /** Busca las solicitudes activas de un adoptante. */
    List<Adopcion> buscarPorAdoptante(int idAdoptante);

    /** Busca las solicitudes activas de un animal. */
    List<Adopcion> buscarPorAnimal(int idAnimal);

    /** Actualiza el estado y la fecha de resolución de una adopción. */
    boolean cambiarEstado(int idAdopcion, String estado, Date fechaResolucion);

    /** Añade un seguimiento a la adopción. */
    boolean anadirSeguimiento(int idAdopcion, Seguimiento seguimiento);
}
