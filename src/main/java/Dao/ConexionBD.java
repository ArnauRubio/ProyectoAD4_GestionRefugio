package Dao;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

/** Gestiona la conexión compartida con la base de datos MongoDB. */
public class ConexionBD {
    private static final String URI = "mongodb://localhost:27017/?serverSelectionTimeoutMS=3000";
    private static final String NOMBRE_BD = "refugio";

    private static ConexionBD instancia;

    private final MongoClient cliente;
    private final MongoDatabase baseDatos;
    private boolean cerrada;

    private ConexionBD() {
        cliente = MongoClients.create(URI);
        baseDatos = cliente.getDatabase(NOMBRE_BD);
    }

    /** Devuelve la instancia compartida y la crea si no existe o está cerrada. */
    public static synchronized ConexionBD getInstancia() {
        if (instancia == null || instancia.cerrada) {
            instancia = new ConexionBD();
        }
        return instancia;
    }

    /** Devuelve la base de datos configurada para la aplicación. */
    public MongoDatabase getBaseDatos() {
        return baseDatos;
    }

    /** Obtiene una colección de la base de datos configurada. */
    public MongoCollection<Document> getColeccion(String nombre) {
        return baseDatos.getCollection(nombre);
    }

    /** Envía un ping al servidor y devuelve si la conexión está disponible. */
    public boolean comprobarConexion() {
        try {
            baseDatos.runCommand(new Document("ping", 1));
            return true;
        } catch (MongoException e) {
            return false;
        }
    }

    /** Cierra el cliente MongoDB una sola vez. */
    public synchronized void cerrar() {
        if (!cerrada) {
            cliente.close();
            cerrada = true;
            if (instancia == this) {
                instancia = null;
            }
        }
    }
}
