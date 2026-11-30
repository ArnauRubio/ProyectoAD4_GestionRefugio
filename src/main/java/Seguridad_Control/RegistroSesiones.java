package Seguridad_Control;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Registro de sesiones con java.util.logging (apartado 2.3 del tema).
 * Guarda en un fichero de TEXTO quién accede y cuándo (la fecha y hora
 * las añade el SimpleFormatter automáticamente).
 */
public class RegistroSesiones {

    private static final String CARPETA = "Seguridad_Controles";
    private static final String FICHERO = CARPETA + File.separator + "sesiones.txt";

    // a/b. Creamos (o buscamos) el logger
    private static final Logger logger = Logger.getLogger("RegistroSesiones");
    private static boolean iniciado = false;

    private RegistroSesiones() {
    }

    /** Configura el logger la primera vez que se usa. */
    private static void iniciar() throws IOException {
        if (iniciado) return;

        new File(CARPETA).mkdirs();
        // c. Asociamos el logger a un fichero. true = añadir a lo que ya hay
        FileHandler fh = new FileHandler(FICHERO, true);
        // e. Formato de texto simple (si no, se escribiría en XML)
        fh.setFormatter(new SimpleFormatter());
        logger.addHandler(fh);
        // d. No mostrar los mensajes de log por consola
        logger.setUseParentHandlers(false);
        // f. Registrar todos los niveles
        logger.setLevel(Level.ALL);

        iniciado = true;
    }

    public static void registrarAcceso(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Inicio de sesión correcto. Usuario: " + limpiar(usuario));
    }

    public static void registrarFallo(String usuario) throws IOException {
        iniciar();
        logger.log(Level.WARNING, "Intento de acceso fallido. Usuario: " + limpiar(usuario));
    }

    public static void registrarBloqueo() throws IOException {
        iniciar();
        logger.log(Level.SEVERE, "Máximo de intentos alcanzado. Acceso bloqueado.");
    }

    public static void registrarAlta(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Nuevo usuario registrado: " + limpiar(usuario));
    }

    public static void registrarCambioContrasena(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Contraseña cambiada. Usuario: " + limpiar(usuario));
    }

    public static void registrarCierre(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Cierre de sesión. Usuario: " + limpiar(usuario));
    }

    /** Quita saltos de línea para que nadie pueda escribir líneas falsas en el log. */
    private static String limpiar(String texto) {
        if (texto == null) return "(vacío)";
        return texto.replace("\r", "").replace("\n", "");
    }
}