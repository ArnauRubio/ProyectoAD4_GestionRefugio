package Idao;

import Dao.Dao;
import Models.Animal;
import Models.RegistroMedico;

/** Operaciones de persistencia específicas para los animales. */
public interface IAnimalDao extends IDao<Animal, Integer> {
    /** Devuelve el siguiente identificador numérico disponible. */
    int siguienteId();

    /** Añade un registro al historial médico del animal. */
    boolean anadirRegistroMedico(int idAnimal, RegistroMedico registro);

    /** Actualiza el estado del animal. */
    boolean cambiarEstado(int idAnimal, String estado);
}
