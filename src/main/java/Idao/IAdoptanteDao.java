package Idao;

import Models.Adoptante;

/** Operaciones de persistencia específicas para los adoptantes. */
public interface IAdoptanteDao extends IDao<Adoptante, Integer> {
    /** Devuelve el siguiente identificador numérico disponible. */
    int siguienteId();

    /** Busca un adoptante por su identificador. */
    Adoptante buscarPorId(Integer id);

    /** Busca un adoptante por su DNI o devuelve {@code null} si no existe. */
    Adoptante buscarPorDni(String dni);

    /** Añade una preferencia al adoptante si todavía no está registrada. */
    boolean anadirPreferencia(int idAdoptante, String preferencia);
}
