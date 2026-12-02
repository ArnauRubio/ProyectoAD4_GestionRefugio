package Idao;

import Models.Refugio;

/** Operaciones de persistencia para los datos únicos del refugio. */
public interface IRefugioDao {
    /** Devuelve los datos del refugio o {@code null} si aún no existen. */
    Refugio obtener();

    /** Inserta los datos del refugio o reemplaza los existentes. */
    void guardar(Refugio refugio);
}
