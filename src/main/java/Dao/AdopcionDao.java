package Dao;

import Idao.IAdopcionDao;
import Models.Adopcion;
import Models.EstadoAdopcion;
import Models.Seguimiento;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Acceso a datos de adopciones y sus seguimientos. */
public class AdopcionDao extends Dao<Adopcion, Integer> implements IAdopcionDao {
    public AdopcionDao() {
        super("adopciones");
    }

    @Override
    protected Document aDocumento(Adopcion a) {
        List<Document> seguimientos = new ArrayList<>();
        for (Seguimiento s : a.getSeguimiento()) {
            seguimientos.add(new Document("fecha", s.getFecha()).append("comentario", s.getComentario()));
        }
        return new Document("_id", a.getId())
                .append("idAnimal", a.getAnimal().getId())
                .append("idAdoptante", a.getAdoptante().getId())
                .append("fechaSolicitud", a.getFechaSolicitud())
                .append("fechaResolucion", a.getFechaResolucion())
                .append("estado", a.getEstado().name())
                .append("observaciones", a.getObservaciones())
                .append("seguimiento", seguimientos)
                .append("eliminado", !a.isEnRefugio());
    }

    private final AnimalDao animalDao = new AnimalDao();
    private final AdoptanteDao adoptanteDao = new AdoptanteDao();

    @Override
    protected Adopcion aObjeto(Document d) {
        Adopcion a = new Adopcion();
        a.setId(leerEntero(d, "_id"));
        a.setAnimal(animalDao.buscarPorId(leerEntero(d, "idAnimal")));
        a.setAdoptante(adoptanteDao.buscarPorId(leerEntero(d, "idAdoptante")));
        a.setFechaSolicitud(d.getDate("fechaSolicitud"));
        a.setFechaResolucion(d.getDate("fechaResolucion"));
        a.setEstado(EstadoAdopcion.valueOf(d.getString("estado")));
        a.setObservaciones(d.getString("observaciones"));
        a.setEnRefugio(!d.getBoolean("eliminado", false));

        for (Document s : d.getList("seguimiento", Document.class, new ArrayList<>())) {
            a.getSeguimiento().add(new Seguimiento(s.getDate("fecha"), s.getString("comentario"), a)
            );
        }
        return a;
    }

    @Override
    protected Integer getId(Adopcion a) {
        return a.getId();
    }

    /** Busca adopciones activas asociadas al adoptante indicado. */
    @Override
    public List<Adopcion> buscarPorAdoptante(int idAdoptante) {
        return buscar(Filters.and(Filters.eq("idAdoptante", idAdoptante), Filters.ne("eliminado", true)));
    }

    /** Busca adopciones activas asociadas al animal indicado. */
    @Override
    public List<Adopcion> buscarPorAnimal(int idAnimal) {
        return buscar(Filters.and(Filters.eq("idAnimal", idAnimal), Filters.ne("eliminado", true)));
    }

    /** Actualiza el estado y la fecha en que se resolvió la adopción. */
    @Override
    public boolean cambiarEstado(int idAdopcion, String estado, Date fechaResolucion) {
        return coleccion.updateOne(Filters.eq("_id", idAdopcion),
                        Updates.combine(Updates.set("estado", estado), Updates.set("fechaResolucion", fechaResolucion)))
                .getMatchedCount() > 0;
    }

    /** Añade un seguimiento al documento de la adopción. */
    @Override
    public boolean anadirSeguimiento(int idAdopcion, Seguimiento s) {
        Document d = new Document("fecha", s.getFecha()).append("comentario", s.getComentario());
        return coleccion.updateOne(Filters.eq("_id", idAdopcion), Updates.push("seguimiento", d))
                .getMatchedCount() > 0;
    }
}
