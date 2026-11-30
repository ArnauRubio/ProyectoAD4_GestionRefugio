package Seguridad_Control;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guarda y comprueba las credenciales de VARIOS usuarios en un fichero BINARIO.
 *
 * La contraseña NUNCA se guarda: se guarda su hash calculado con
 * PBKDF2WithHmacSHA256 + salt aleatorio (apartados 4 y 5.4 del tema).
 *
 * El fichero credenciales.dat contiene un registro detrás de otro:
 *   usuario (UTF) | longitud salt (int) | salt (bytes) | longitud hash (int) | hash (bytes)
 */
public class GestorCredenciales {

    private static final String CARPETA = "Seguridad_Controles";
    private static final String FICHERO = CARPETA + File.separator + "credenciales.dat";

    private static final String USUARIO_INICIAL = "admin";
    private static final String CLAVE_INICIAL = "12345Abcde";

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 600000;     // las del ejemplo del tema
    private static final int LONGITUD_HASH = 256;      // bits -> 32 bytes
    private static final int LONGITUD_SALT = 16;       // bytes

    // ---------- Validación con expresiones regulares (apartado 2.1) ----------
    // Usuario: entre 4 y 20 letras o números
    private static final Pattern PATRON_USUARIO = Pattern.compile("[a-zA-Z0-9]{4,20}");
    // Contraseña: entre 8 y 30 caracteres sin espacios
    private static final Pattern PATRON_LONGITUD = Pattern.compile("\\S{3,8}");
    private static final Pattern PATRON_MAYUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern PATRON_MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern PATRON_NUMERO = Pattern.compile("[0-9]");

    /** Un registro del fichero: usuario + salt + hash. */
    private static class Credencial {
        String usuario;
        byte[] salt;
        byte[] hash;

        Credencial(String usuario, byte[] salt, byte[] hash) {
            this.usuario = usuario;
            this.salt = salt;
            this.hash = hash;
        }
    }

    private GestorCredenciales() {
    }

    // ======================= VALIDACIONES =======================

    public static boolean esUsuarioValido(String usuario) {
        if (usuario == null) return false;
        Matcher mat = PATRON_USUARIO.matcher(usuario);
        return mat.matches();
    }

    /** Entre 8 y 30 caracteres sin espacios, con al menos una mayúscula, una minúscula y un número. */
    public static boolean esContrasenaValida(char[] contrasena) {
        if (contrasena == null) return false;
        String texto = new String(contrasena);
        return PATRON_LONGITUD.matcher(texto).matches()
                && PATRON_MAYUSCULA.matcher(texto).find()
                && PATRON_MINUSCULA.matcher(texto).find()
                && PATRON_NUMERO.matcher(texto).find();
    }

    // ======================= OPERACIONES PÚBLICAS =======================

    /**
     * Crea el usuario admin solo si todavía no existe el fichero binario.
     *
     * @return true si se acaba de crear
     */
    public static boolean crearUsuarioInicialSiNoExiste() throws IOException, GeneralSecurityException {
        if (new File(FICHERO).exists()) {
            return false;
        }
        new File(CARPETA).mkdirs();
        List<Credencial> lista = new ArrayList<>();
        lista.add(nuevaCredencial(USUARIO_INICIAL, CLAVE_INICIAL.toCharArray()));
        escribirTodas(lista);
        return true;
    }

    /** Da de alta un usuario nuevo. Lanza IllegalArgumentException con el motivo si no es válido. */
    public static void crearUsuario(String usuario, char[] contrasena)
            throws IOException, GeneralSecurityException {
        if (!esUsuarioValido(usuario)) {
            throw new IllegalArgumentException("El usuario debe tener entre 4 y 20 letras o números, sin espacios.");
        }
        if (!esContrasenaValida(contrasena)) {
            throw new IllegalArgumentException(mensajeContrasena());
        }
        List<Credencial> lista = leerTodas();
        if (buscar(lista, usuario) != null) {
            throw new IllegalArgumentException("Ya existe un usuario con ese nombre.");
        }
        lista.add(nuevaCredencial(usuario, contrasena));
        escribirTodas(lista);
    }

    public static boolean autenticar(String usuario, char[] contrasena)
            throws IOException, GeneralSecurityException {
        // 1. Validar entradas antes de hacer nada
        if (!esUsuarioValido(usuario) || contrasena == null || contrasena.length == 0) {
            return false;
        }
        // 2. Buscar el usuario en el fichero
        Credencial c = buscar(leerTodas(), usuario);
        if (c == null) {
            return false;
        }
        // 3. Calcular el hash de la contraseña introducida con SU salt y compararlo
        byte[] hashIntroducido = calcularHash(contrasena, c.salt);
        // MessageDigest.isEqual compara sin dar pistas por el tiempo que tarda
        return MessageDigest.isEqual(c.hash, hashIntroducido);
    }

    public static void cambiarContrasena(String usuario, char[] nuevaContrasena)
            throws IOException, GeneralSecurityException {
        if (!esContrasenaValida(nuevaContrasena)) {
            throw new IllegalArgumentException(mensajeContrasena());
        }
        List<Credencial> lista = leerTodas();
        Credencial c = buscar(lista, usuario);
        if (c == null) {
            throw new IOException("El usuario no existe en el fichero de credenciales.");
        }
        Credencial nueva = nuevaCredencial(usuario, nuevaContrasena);   // salt nuevo
        c.salt = nueva.salt;
        c.hash = nueva.hash;
        escribirTodas(lista);
    }

    // ======================= MÉTODOS PRIVADOS =======================

    private static String mensajeContrasena() {
        return "La contraseña debe tener entre 3 y 8 caracteres, sin espacios, "
                + "y al menos una mayúscula, una minúscula y un número.";
    }

    private static Credencial buscar(List<Credencial> lista, String usuario) {
        for (Credencial c : lista) {
            if (c.usuario.equals(usuario)) {
                return c;
            }
        }
        return null;
    }

    /** Genera un salt aleatorio y calcula el hash de la contraseña. */
    private static Credencial nuevaCredencial(String usuario, char[] contrasena) throws GeneralSecurityException {
        byte[] salt = new byte[LONGITUD_SALT];
        new SecureRandom().nextBytes(salt);          // nunca java.util.Random
        return new Credencial(usuario, salt, calcularHash(contrasena, salt));
    }

    /** PBKDF2: deriva un hash de 256 bits a partir de la contraseña y el salt. */
    private static byte[] calcularHash(char[] contrasena, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(contrasena, salt, ITERACIONES, LONGITUD_HASH);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITMO);
            return factory.generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();   // borra la contraseña de memoria
        }
    }

    /** Lee todos los registros del fichero binario. */
    private static List<Credencial> leerTodas() throws IOException {
        List<Credencial> lista = new ArrayList<>();
        if (!new File(FICHERO).exists()) {
            return lista;
        }
        try (DataInputStream entrada = new DataInputStream(new FileInputStream(FICHERO))) {
            while (entrada.available() > 0) {          // mientras queden bytes por leer
                String usuario = entrada.readUTF();
                byte[] salt = leerBytes(entrada, LONGITUD_SALT);
                byte[] hash = leerBytes(entrada, LONGITUD_HASH / 8);
                lista.add(new Credencial(usuario, salt, hash));
            }
        }
        return lista;
    }

    /** Reescribe el fichero binario con todos los registros. */
    private static void escribirTodas(List<Credencial> lista) throws IOException {
        new File(CARPETA).mkdirs();
        try (DataOutputStream salida = new DataOutputStream(new FileOutputStream(FICHERO))) {
            for (Credencial c : lista) {
                salida.writeUTF(c.usuario);
                salida.writeInt(c.salt.length);
                salida.write(c.salt);
                salida.writeInt(c.hash.length);
                salida.write(c.hash);
            }
        }
    }

    /**
     * Lee una longitud y después ese número de bytes, comprobando que la
     * longitud es la esperada (evita leer de más si el fichero está manipulado).
     */
    private static byte[] leerBytes(DataInputStream entrada, int longitudEsperada) throws IOException {
        int longitud = entrada.readInt();
        if (longitud != longitudEsperada) {
            throw new IOException("El fichero de credenciales está dañado.");
        }
        byte[] datos = new byte[longitud];
        entrada.readFully(datos);
        return datos;
    }
}