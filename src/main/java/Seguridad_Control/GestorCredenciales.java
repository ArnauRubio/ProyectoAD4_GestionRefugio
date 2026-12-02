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
 * Valida y gestiona las credenciales en un fichero binario.
 * La contraseña no se guarda: se conserva su hash PBKDF2 junto a un salt aleatorio.
 */
public class GestorCredenciales {

    private static final String CARPETA = "Seguridad_Controles";
    private static final String FICHERO = CARPETA + File.separator + "credenciales.dat";

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 600000;
    private static final int LONGITUD_HASH = 256;
    private static final int LONGITUD_SALT = 16;

    /** Patrón de usuario: entre 4 y 20 caracteres alfanuméricos. */
    private static final Pattern PATRON_USUARIO = Pattern.compile("[a-zA-Z0-9]{4,20}");
    /** Patrón de longitud de contraseña, sin espacios. */
    private static final Pattern PATRON_LONGITUD = Pattern.compile("\\S{3,8}");
    private static final Pattern PATRON_MAYUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern PATRON_MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern PATRON_NUMERO = Pattern.compile("[0-9]");

    /** Datos persistidos para verificar la contraseña de un usuario. */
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

    /** Comprueba que el usuario tenga entre 4 y 20 caracteres alfanuméricos. */
    public static boolean esUsuarioValido(String usuario) {
        if (usuario == null) return false;
        Matcher mat = PATRON_USUARIO.matcher(usuario);
        return mat.matches();
    }

    /** Comprueba que la contraseña tenga entre 3 y 8 caracteres y cumpla los requisitos de composición. */
    public static boolean esContrasenaValida(char[] contrasena) {
        if (contrasena == null) return false;
        String texto = new String(contrasena);
        return PATRON_LONGITUD.matcher(texto).matches() && PATRON_MAYUSCULA.matcher(texto).find() && PATRON_MINUSCULA.matcher(texto).find() && PATRON_NUMERO.matcher(texto).find();
    }

    /**
     * Crea un fichero de credenciales vacío si todavía no existe.
     *
     * @return {@code true} si se creó el fichero
     */
    public static boolean crearUsuarioInicialSiNoExiste() throws IOException, GeneralSecurityException {
        if (new File(FICHERO).exists()) {
            return false;
        }
        new File(CARPETA).mkdirs();
        List<Credencial> lista = new ArrayList<>();
        escribirTodas(lista);
        return true;
    }

    /**
     * Da de alta un usuario nuevo.
     *
     * @throws IllegalArgumentException si el usuario o la contraseña no son válidos,
     *                                  o el usuario ya existe
     */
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

    /**
     * Comprueba las credenciales de un usuario.
     *
     * @return {@code true} si la contraseña coincide con la almacenada
     */
    public static boolean autenticar(String usuario, char[] contrasena)
            throws IOException, GeneralSecurityException {
        if (!esUsuarioValido(usuario) || contrasena == null || contrasena.length == 0) {
            return false;
        }
        Credencial c = buscar(leerTodas(), usuario);
        if (c == null) {
            return false;
        }
        byte[] hashIntroducido = calcularHash(contrasena, c.salt);
        return MessageDigest.isEqual(c.hash, hashIntroducido);
    }

    /**
     * Cambia la contraseña y genera un salt nuevo para el usuario.
     *
     * @throws IllegalArgumentException si la nueva contraseña no cumple los requisitos
     * @throws IOException si el usuario no existe o no se puede acceder al fichero
     */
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
        Credencial nueva = nuevaCredencial(usuario, nuevaContrasena);
        c.salt = nueva.salt;
        c.hash = nueva.hash;
        escribirTodas(lista);
    }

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

    /** Genera un salt seguro y calcula el hash de la contraseña. */
    private static Credencial nuevaCredencial(String usuario, char[] contrasena) throws GeneralSecurityException {
        byte[] salt = new byte[LONGITUD_SALT];
        new SecureRandom().nextBytes(salt);
        return new Credencial(usuario, salt, calcularHash(contrasena, salt));
    }

    /** Deriva un hash de 256 bits con PBKDF2 a partir de la contraseña y el salt. */
    private static byte[] calcularHash(char[] contrasena, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(contrasena, salt, ITERACIONES, LONGITUD_HASH);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITMO);
            return factory.generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    /** Lee todos los registros del fichero binario; devuelve una lista vacía si no existe. */
    private static List<Credencial> leerTodas() throws IOException {
        List<Credencial> lista = new ArrayList<>();
        if (!new File(FICHERO).exists()) {
            return lista;
        }
        try (DataInputStream entrada = new DataInputStream(new FileInputStream(FICHERO))) {
            while (entrada.available() > 0) {
                String usuario = entrada.readUTF();
                byte[] salt = leerBytes(entrada, LONGITUD_SALT);
                byte[] hash = leerBytes(entrada, LONGITUD_HASH / 8);
                lista.add(new Credencial(usuario, salt, hash));
            }
        }
        return lista;
    }

    /** Reescribe el fichero binario con los registros recibidos. */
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

    /** Lee un bloque binario y comprueba que su longitud sea la esperada. */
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