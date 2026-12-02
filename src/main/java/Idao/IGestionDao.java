package Idao;

import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.util.List;

/** Operaciones de conexión y consulta de metadatos de MongoDB. */
public interface IGestionDao {
    /** Devuelve la base de datos configurada. */
    MongoDatabase getBaseDatos();

    /** Comprueba si se puede conectar con el servidor. */
    boolean comprobarConexion();

    /** Crea los índices necesarios para las consultas de la aplicación. */
    void crearIndices();

    /** Cierra la conexión con MongoDB. */
    void cerrar();

    /** Devuelve estadísticas generales de la base de datos. */
    Document infoBaseDatos();

    /** Devuelve el número de documentos y los índices de cada colección. */
    List<Document> infoColecciones();

    /** Devuelve los índices definidos en las colecciones. */
    List<Document> infoIndices();
}
