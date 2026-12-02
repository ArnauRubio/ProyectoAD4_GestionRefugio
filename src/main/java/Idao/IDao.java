package Idao;

import org.bson.Document;

import java.util.List;

/** Operaciones comunes de acceso a datos para una entidad. */
public interface IDao<T, K> {
    /** Inserta una entidad nueva. */
    void insertar(T objeto);

    /** Busca una entidad por su identificador o devuelve {@code null} si no existe. */
    T buscarPorId(K id);

    /** Devuelve todos los documentos, incluidos los marcados como eliminados. */
    List<T> listarTodos();

    /** Sustituye los datos de una entidad existente. */
    boolean actualizar(T objeto);

    /** Marca una entidad como eliminada sin quitarla de la colección. */
    boolean eliminar(K id);

    /** Marca como eliminado el documento sin borrarlo físicamente. */
    boolean marcarEliminado(K id);

    /** Devuelve los documentos de MongoDB sin convertirlos, para su exportación. */
    List<Document> listarDocumentos();
}
