package Dao;

import Idao.IGestionDao;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/** Coordina el acceso a la conexión y a los metadatos de MongoDB. */
public class GestionDao implements IGestionDao {

    private static GestionDao instancia;

    private GestionDao() {
    }

    /**
     * Devuelve la instancia compartida y la crea cuando aún no existe.
     */
    public static GestionDao getInstancia() {
        if (instancia == null) {
            instancia = new GestionDao();
        }
        return instancia;
    }

    /** Devuelve la base de datos asociada a la conexión actual. */
    @Override
    public MongoDatabase getBaseDatos() {
        return ConexionBD.getInstancia().getBaseDatos();
    }

    /** Comprueba si el servidor MongoDB responde. */
    @Override
    public boolean comprobarConexion() {
        return ConexionBD.getInstancia().comprobarConexion();
    }

    /** Crea los índices usados para ordenar y consultar los datos. */
    @Override
    public void crearIndices() {
        MongoDatabase baseDatos = getBaseDatos();
        baseDatos.getCollection("animales").createIndex(Indexes.ascending("especie"));
        baseDatos.getCollection("animales").createIndex(Indexes.ascending("estado"));
        baseDatos.getCollection("adoptantes").createIndex(Indexes.ascending("apellidos", "nombre"));
        baseDatos.getCollection("adoptantes").createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
        baseDatos.getCollection("adopciones").createIndex(Indexes.ascending("idAnimal"));
        baseDatos.getCollection("adopciones").createIndex(Indexes.ascending("idAdoptante"));
        baseDatos.getCollection("adopciones").createIndex(Indexes.descending("fechaSolicitud"));
    }

    /** Cierra la conexión y permite crear una nueva instancia más adelante. */
    @Override
    public void cerrar() {
        ConexionBD.getInstancia().cerrar();
        instancia = null;
    }

    /** Recopila estadísticas generales de la base de datos. */
    @Override
    public Document infoBaseDatos() {
        MongoDatabase baseDatos = getBaseDatos();
        Document stats = baseDatos.runCommand(new Document("dbStats", 1));
        List<String> colecciones = baseDatos.listCollectionNames().into(new ArrayList<>());

        return new Document("nombre", baseDatos.getName())
                .append("colecciones", colecciones)
                .append("numColecciones", colecciones.size())
                .append("numDocumentos", stats.get("objects"))
                .append("numIndices", stats.get("indexes"))
                .append("tamanoDatosBytes", stats.get("dataSize"));
    }

    /** Recopila el número de documentos y los nombres de índices por colección. */
    @Override
    public List<Document> infoColecciones() {
        MongoDatabase baseDatos = getBaseDatos();
        List<Document> lista = new ArrayList<>();
        for (String nombre : baseDatos.listCollectionNames()) {
            MongoCollection<Document> col = baseDatos.getCollection(nombre);

            List<String> indices = new ArrayList<>();
            for (Document indice : col.listIndexes()) {
                indices.add(indice.getString("name"));
            }
            lista.add(new Document("nombre", nombre)
                    .append("numDocumentos", col.countDocuments())
                    .append("indices", indices));
        }
        return lista;
    }

    /** Recopila los campos, el tipo y la unicidad de los índices existentes. */
    @Override
    public List<Document> infoIndices() {
        MongoDatabase baseDatos = getBaseDatos();
        List<Document> lista = new ArrayList<>();
        for (String nombre : baseDatos.listCollectionNames()) {
            for (Document indice : baseDatos.getCollection(nombre).listIndexes()) {
                Document claves = indice.get("key", Document.class);
                List<String> campos = new ArrayList<>(claves.keySet());

                lista.add(new Document("coleccion", nombre)
                        .append("nombre", indice.getString("name"))
                        .append("campos", campos)
                        .append("tipo", tipoIndice(claves))
                        .append("unico", indice.getBoolean("unique", false)));
            }
        }
        return lista;
    }

    /**
     * Traduce la definición del índice a una descripción legible.
     */
    private String tipoIndice(Document claves) {
        String tipo = claves.size() > 1 ? "compuesto " : "simple ";
        Object valor = claves.values().iterator().next();
        if (valor instanceof Number) {
            tipo += ((Number) valor).intValue() == 1 ? "ascendente" : "descendente";
        } else {
            tipo += String.valueOf(valor);
        }
        return tipo;
    }
}
