package Idao;

import org.bson.Document;

import java.util.List;

public interface IDao<T, K> {
    void insertar(T objeto);

    T buscarPorId(K id);

    /** Devuelve todos los documentos, incluidos los marcados como eliminados. */
    List<T> listarTodos();

    boolean actualizar(T objeto);

    /** Marca como eliminado el documento sin borrarlo de la colección. */
    boolean eliminar(K id);

    /**
     * Borrado lógico: el documento se queda, pero con eliminado = true.
     */
    boolean marcarEliminado(K id);

    /**
     * Devuelve los documentos tal cual (Document) para exportarlos a JSON/XML.
     */
    List<Document> listarDocumentos();
}
