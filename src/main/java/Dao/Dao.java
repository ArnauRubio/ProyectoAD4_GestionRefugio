package Dao;

import Idao.IDao;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementa las operaciones comunes de acceso a datos.
 * Las clases concretas definen cómo convertir sus entidades a documentos.
 */
public class Dao<T, K> implements IDao<T, K> {
    protected final MongoCollection<Document> coleccion;

    protected Dao(String nombreColeccion) {
        coleccion = GestionDao.getInstancia().getBaseDatos().getCollection(nombreColeccion);
    }

    /**
     * Convierte una entidad en un documento de MongoDB.
     * Las subclases deben proporcionar la conversión.
     */
    protected Document aDocumento(T objeto) {
        return null;
    }

    /**
     * Convierte un documento de MongoDB en una entidad.
     * Las subclases deben proporcionar la conversión.
     */
    protected T aObjeto(Document doc) {
        return null;
    }

    /**
     * Devuelve el identificador que se usa como {@code _id}.
     * Las subclases deben proporcionar el identificador.
     */
    protected K getId(T objeto) {
        return null;
    }

    /**
     * Define el orden de los resultados; por defecto, por {@code _id}.
     */
    protected Bson orden() {
        return Sorts.ascending("_id");
    }

    /** Inserta la entidad convertida a documento en la colección. */
    @Override
    public void insertar(T objeto) {
        coleccion.insertOne(aDocumento(objeto));
    }

    /** Busca por identificador y devuelve {@code null} si no hay coincidencias. */
    @Override
    public T buscarPorId(K id) {
        Document d = coleccion.find(Filters.eq("_id", id)).first();
        return d == null ? null : aObjeto(d);
    }

    /** Devuelve todos los documentos, incluidos los marcados como eliminados. */
    @Override
    public List<T> listarTodos() {
        return buscar(new Document());
    }

    @Override
    public boolean actualizar(T objeto) {
        return coleccion.replaceOne(Filters.eq("_id", getId(objeto)), aDocumento(objeto))
                .getMatchedCount() > 0;
    }

    /** Marca como eliminado el documento sin borrarlo físicamente. */
    @Override
    public boolean eliminar(K id) {
        return marcarEliminado(id);
    }

    /** Devuelve los documentos de la colección ordenados para exportarlos. */
    @Override
    public boolean marcarEliminado(K id) {
        return coleccion.updateOne(Filters.eq("_id", id), Updates.set("eliminado", true))
                .getMatchedCount() > 0;
    }

    @Override
    public List<Document> listarDocumentos() {
        return coleccion.find().sort(orden()).into(new ArrayList<>());
    }

    /**
     * Ejecuta un filtro, ordena los resultados y los convierte en entidades.
     */
    protected List<T> buscar(Bson filtro) {
        List<T> lista = new ArrayList<>();
        for (Document d : coleccion.find(filtro).sort(orden())) {
            lista.add(aObjeto(d));
        }
        return lista;
    }

    /**
     * Calcula el siguiente identificador numérico a partir del mayor existente.
     */
    public int siguienteId() {
        Document ultimo = coleccion.find().sort(Sorts.descending("_id")).first();
        return ultimo == null ? 1 : leerEntero(ultimo, "_id") + 1;
    }

    /**
     * Lee un campo numérico como entero, incluso si MongoDB lo devolvió como decimal.
     */
    protected static int leerEntero(Document doc, String campo) {
        Object valor = doc.get(campo);
        return valor instanceof Number ? ((Number) valor).intValue() : 0;
    }
}
