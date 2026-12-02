import Dao.AdopcionDao;
import Dao.AdoptanteDao;
import Dao.AnimalDao;
import Dao.GestionDao;
import Dao.RefugioDao;
import Models.*;
import Parsers.JSON_XMLexporters;
import Seguridad_Control.GestorCredenciales;
import Seguridad_Control.RegistroSesiones;
import com.mongodb.client.MongoDatabase;
import com.mongodb.MongoException;
import org.bson.Document;

import java.io.BufferedReader;
import java.io.Console;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.ParsePosition;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.security.GeneralSecurityException;

/** Punto de entrada y menús de gestión del refugio. */
public class App {

    static BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

    static Refugio refugio = new Refugio();
    static RefugioDao refugioDao = new RefugioDao();
    /** Registros completos, incluidos los que se han dado de baja. */
    static List<Animal> all_animales = new ArrayList<>();
    static List<Adoptante> all_adoptantes = new ArrayList<>();
    static List<Adopcion> all_adopciones = new ArrayList<>();

    /** Registros activos que se muestran en las operaciones habituales. */
    static List<Animal> animales = new ArrayList<>();
    static List<Adoptante> adoptantes = new ArrayList<>();
    static List<Adopcion> adopciones = new ArrayList<>();

    static AnimalDao animalDao = new AnimalDao();
    static AdoptanteDao adoptanteDao = new AdoptanteDao();
    static AdopcionDao adopcionDao = new AdopcionDao();

    /**
     * Inicia sesión, carga los datos y ejecuta el menú principal.
     *
     * @param args argumentos de inicio, no utilizados
     */
    public static void main(String[] args) throws IOException, GeneralSecurityException {
        String usuarioSesion;
        try {
            usuarioSesion = iniciarSesion();
        } catch (IOException e) {
            System.out.println("No se pueden leer los ficheros de seguridad.");
            return;
        } catch (GeneralSecurityException e) {
            System.out.println("Error en el sistema de seguridad. No se puede iniciar sesión.");
            return;
        }
        if (usuarioSesion == null) {
            return;
        }
        try {
            cargarDatosIniciales();
        } catch (MongoException e) {
            System.out.println("No se pudieron cargar los datos de MongoDB: " + e.getMessage());
            return;
        }

        int opcion = -1;
        do {
            System.out.print("=========\n" +
                    "\tMENÚ\n" +
                    "=========\n" +
                    "\t1) Animales\n" +
                    "\t2) Adoptantes\n" +
                    "\t3) Adopciones\n" +
                    "\t4) Sobre el refugio\n" +
                    "\t5) Exportar a JSON\n" +
                    "\t6) Exportar a XML\n" +
                    "\t7) Cambiar contraseña\n" +
                    "\t8) Salir\n" +
                    "--> Opción: "
            );
            try {
                String entrada = br.readLine();
                if (entrada == null) {
                    opcion = 8;
                } else {
                    opcion = Integer.parseInt(entrada);
                }
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
                continue;
            } catch (IOException e) {
                System.out.println("No se ha podido leer la opción.");
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        menuAnimales();
                        break;
                    case 2:
                        menuAdoptantes();
                        break;
                    case 3:
                        menuAdopciones();
                        break;
                    case 4:
                        menuRefugio();
                        break;
                    case 5:
                        exportadorJSON();
                        break;
                    case 6:
                        exportadorXML();
                        break;
                    case 7:
                        try {
                            cambiarContrasena(usuarioSesion);
                        } catch (IOException | GeneralSecurityException e) {
                            System.out.println("No se ha podido cambiar la contraseña.");
                        }
                        break;
                    case 8:
                        try {
                            RegistroSesiones.registrarCierre(usuarioSesion);
                        } catch (IOException e) {
                            System.out.println("No se ha podido registrar el cierre de sesión.");
                        }
                        break;
                    default:
                        System.out.println("Selecciona una opción válida entre el 1 y 8");
                }
            } catch (MongoException e) {
                System.out.println("Error al acceder a MongoDB: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Error de entrada/salida: " + e.getMessage());
            }
        } while (opcion != 8);
    }

    /** Solicita el acceso hasta iniciar sesión, alcanzar el límite o salir. */
    private static String iniciarSesion() throws IOException, GeneralSecurityException {

        int intentosFallidos = 0;
        while (true) {
            System.out.print("=========\n" +
                    "\tACCESO\n" +
                    "=========\n" +
                    "\t1) Iniciar sesión\n" +
                    "\t2) Registrarse\n" +
                    "\t3) Salir\n" +
                    "--> Opción: ");
            String opcion = br.readLine();
            if (opcion == null) {
                return null;
            }

            switch (opcion.trim()) {
                case "1":
                    String usuario = pedirLogin();
                    if (usuario != null) {
                        return usuario;
                    }
                    intentosFallidos++;
                    if (intentosFallidos == 3) {
                        RegistroSesiones.registrarBloqueo();
                        System.out.println("Se ha alcanzado el máximo de intentos.");
                        return null;
                    }
                    System.out.println("Usuario o contraseña incorrectos. Intentos restantes: " + (3 - intentosFallidos));
                    break;
                case "2":
                    registrarUsuario();
                    break;
                case "3":
                    return null;
                default:
                    System.out.println("Selecciona una opción válida entre el 1 y 3");
            }
        }
    }

    /** Solicita las credenciales e intenta autenticar al usuario. */
    private static String pedirLogin() throws IOException, GeneralSecurityException {
        System.out.print("Usuario: ");
        String usuario = br.readLine();
        char[] contrasena = leerContrasena("Contraseña: ");
        try {
            if (GestorCredenciales.autenticar(usuario, contrasena)) {
                RegistroSesiones.registrarAcceso(usuario);
                System.out.println("Acceso correcto. Bienvenido/a, " + usuario + ".");
                return usuario;
            }
        } finally {
            Arrays.fill(contrasena, '\0');
        }
        RegistroSesiones.registrarFallo(usuario);
        return null;
    }

    /** Solicita y registra un usuario nuevo. */
    private static void registrarUsuario() throws IOException, GeneralSecurityException {
        System.out.print("Nuevo usuario (4-20 letras o números): ");
        String usuario = br.readLine();
        char[] contrasena = leerContrasena("Contraseña (3-8 caracteres, mayúscula, minúscula y número): ");
        char[] confirmacion = leerContrasena("Repite la contraseña: ");
        try {
            if (!Arrays.equals(contrasena, confirmacion)) {
                System.out.println("Las contraseñas no coinciden.");
                return;
            }
            GestorCredenciales.crearUsuario(usuario, contrasena);
            RegistroSesiones.registrarAlta(usuario);
            System.out.println("Usuario creado. Ya puedes iniciar sesión.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } finally {
            Arrays.fill(contrasena, '\0');
            Arrays.fill(confirmacion, '\0');
        }
    }

    /** Verifica la contraseña actual y guarda la nueva contraseña del usuario. */
    private static void cambiarContrasena(String usuarioSesion) throws IOException, GeneralSecurityException {
        char[] contrasenaActual = leerContrasena("Contraseña actual: ");
        try {
            if (!GestorCredenciales.autenticar(usuarioSesion, contrasenaActual)) {
                System.out.println("La contraseña actual no es correcta.");
                return;
            }
        } finally {
            Arrays.fill(contrasenaActual, '\0');
        }

        char[] nuevaContrasena = leerContrasena("Nueva contraseña (3-8 caracteres, mayúscula, minúscula y número): ");
        char[] confirmacion = leerContrasena("Repite la nueva contraseña: ");
        try {
            if (!Arrays.equals(nuevaContrasena, confirmacion)) {
                System.out.println("Las contraseñas no coinciden.");
                return;
            }
            GestorCredenciales.cambiarContrasena(usuarioSesion, nuevaContrasena);
            RegistroSesiones.registrarCambioContrasena(usuarioSesion);
            System.out.println("Contraseña actualizada.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } finally {
            Arrays.fill(nuevaContrasena, '\0');
            Arrays.fill(confirmacion, '\0');
        }
    }

    /** Lee una contraseña sin mostrarla cuando hay consola disponible. */
    private static char[] leerContrasena(String mensaje) throws IOException {
        Console consola = System.console();
        if (consola != null) {
            char[] contrasena = consola.readPassword("%s", mensaje);
            return contrasena == null ? new char[0] : contrasena;
        }

        System.out.print(mensaje);
        String entrada = br.readLine();
        return entrada == null ? new char[0] : entrada.toCharArray();
    }

    /**
     * Carga las entidades desde MongoDB y separa los registros activos del historial.
     */
    public static void cargarDatosIniciales() {
        all_animales.clear();
        all_adoptantes.clear();
        all_adopciones.clear();
        animales.clear();
        adoptantes.clear();
        adopciones.clear();

        all_animales.addAll(animalDao.listarTodos());
        for (Animal animal : all_animales) {
            if (animal.isEnRefugio()) {
                animales.add(animal);
            }
        }

        all_adoptantes.addAll(adoptanteDao.listarTodos());
        for (Adoptante adoptante : all_adoptantes) {
            if (adoptante.isEnRefugio()) {
                adoptantes.add(adoptante);
            }
        }

        all_adopciones.addAll(adopcionDao.listarTodos());
        for (Adopcion adopcion : all_adopciones) {
            if (adopcion.isEnRefugio()) {
                adopciones.add(adopcion);
            }
        }

        Refugio refugioCargado = refugioDao.obtener();
        if (refugioCargado != null) {
            refugio = refugioCargado;
        }else{
            refugio.setNombre("Crossing Animals");
            refugio.setCif("0506");
            try {
                refugio.setFechaApertura(parsearFecha("21/05/1967"));
            } catch (ParseException e) {
                throw new IllegalStateException("La fecha de apertura predeterminada no es válida.", e);
            }
            refugio.setDireccion("Av Sotomayor 69");
            refugio.setTelefono("274283456");
            refugio.setEmail("crossingAnimals@gmail.org");

        }


    }

    /** Exporta todas las colecciones de MongoDB a un fichero JSON. */
    public static void exportadorJSON() throws IOException {
        String carpeta = "exportacionesJSON";
        Files.createDirectories(Paths.get(carpeta));
        String fichero = carpeta + File.separator + "exportacion.json";

        JSON_XMLexporters.exportarJson(obtenerDatosDeTodasLasColecciones(), fichero);
        System.out.println("Exportación JSON guardada en " + fichero);
    }

    /** Exporta todas las colecciones de MongoDB a un fichero XML. */
    public static void exportadorXML() throws IOException {
        String carpeta = "exportacionesXML";
        Files.createDirectories(Paths.get(carpeta));
        String fichero = carpeta + File.separator + "exportacion.xml";

        JSON_XMLexporters.exportarXml(obtenerDatosDeTodasLasColecciones(), "baseDatos", "coleccion", fichero);
        System.out.println("Exportación XML guardada en " + fichero);
    }

    /** Agrupa las colecciones y sus documentos para exportarlos. */
    private static List<Document> obtenerDatosDeTodasLasColecciones() {
        MongoDatabase baseDatos = GestionDao.getInstancia().getBaseDatos();
        List<String> nombresColecciones = baseDatos.listCollectionNames().into(new ArrayList<>());
        Collections.sort(nombresColecciones);

        List<Document> datos = new ArrayList<>();
        for (String nombreColeccion : nombresColecciones) {
            List<Document> documentos = baseDatos.getCollection(nombreColeccion)
                    .find()
                    .into(new ArrayList<>());
            datos.add(new Document("nombre", nombreColeccion)
                    .append("documentos", documentos));
        }
        return datos;
    }


    /** Muestra el menú de gestión de animales. */
    public static void menuAnimales() throws IOException {
        int opcion = -1;
        do {
            System.out.println("------");
            System.out.print("=== Menú animales ===\n" +
                    "\t1) Alta de animal\n" +
                    "\t2) Baja de animal\n" +
                    "\t3) Modificar animal\n" +
                    "\t4) Listado de animales\n" +
                    "\t5) Búsqueda por nombre\n" +
                    "\t6) Búsqueda por especie\n" +
                    "\t7) Búsqueda por raza\n" +
                    "\t8) Historial médico\n" +
                    "\t9) Volver\n" +
                    "--> Opción: "
            );
            try {
                opcion = Integer.parseInt(br.readLine());
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
                continue;
            } catch (IOException e) {
                System.out.println("Error");
            }

            switch (opcion) {
                case 1:
                    altaAnimal();
                    break;
                case 2:
                    bajaAnimal();
                    break;
                case 3:
                    editarAnimal();
                    break;
                case 4:
                    mostrarLista(animales);
                    break;
                case 5:
                    buscarAnimalPorNombre();
                    break;
                case 6:
                    buscarAnimalPorEspecie();
                    break;
                case 7:
                    buscarAnimalPorRaza();
                    break;
                case 8:
                    menuHistorialMedico();
                    break;
                case 9:
                    System.out.println("*Volviendo al menú principal");
                    break;
                default:
                    System.out.println("Error: Introduce un numero entero del 1 al 9");
            }
        } while (opcion != 9);
    }

    /** Solicita los datos de un animal nuevo y lo guarda en MongoDB. */
    public static void altaAnimal() throws IOException {
        System.out.println("------");
        System.out.println("--- Alta animal ---");

        System.out.print("Nombre: ");
        String nombre = br.readLine();
        System.out.print("Especie: ");
        String especie = br.readLine();
        System.out.print("Raza: ");
        String raza = br.readLine();

        int edad = leerEdad();
        Sexo sexo = leerSexo();

        System.out.print("Descripción: ");
        String descripcion = br.readLine();

        Date fechaIngreso = leerFecha("Fecha ingreso (dd/mm/yyyy): ");
        EstadoAnimal estado = leerEstadoAnimal();

        Animal animal = new Animal(nombre, especie, raza, edad, sexo, descripcion, fechaIngreso, estado);
        animal.setId(animalDao.siguienteId());
        animales.add(animal);
        all_animales.add(animal);
        System.out.println("Animal creado");
        animalDao.insertar(animal);
        System.out.println("✓ Animal dado de alta con id " + animal.getId());
    }

    /** Da de baja el animal seleccionado sin borrarlo del historial. */
    public static void bajaAnimal() {
        System.out.println("------");
        System.out.println("--- Baja de animal ---");

        mostrarLista(animales);
        System.out.print("--> Opción: ");

        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= animales.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Animal aEliminar = animales.get(opcion);
        if (!animalDao.marcarEliminado(aEliminar.getId())) {
            System.out.println("No se ha podido ocultar el animal de la base de datos.");
            return;
        }
        aEliminar.setEnRefugio(false);
        animales.remove(aEliminar);

        System.out.println("✓ Animal ocultado; se conserva en el historial.");
    }

    /**
     * Permite modificar los datos de un animal activo.
     *
     * @throws IOException si no se puede leer la entrada
     */
    public static void editarAnimal() throws IOException {
        System.out.println("------");
        System.out.println("--- Editar animal ---");

        mostrarLista(animales);

        System.out.print("--> Editar: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= animales.size()) {
            System.out.println("Índice no válido");
            return;
        }

        System.out.print("Nombre: ");
        String nombre = br.readLine();
        System.out.print("Especie: ");
        String especie = br.readLine();
        System.out.print("Raza: ");
        String raza = br.readLine();

        int edad = leerEdad();
        Sexo sexo = leerSexo();

        System.out.print("Descripción: ");
        String descripcion = br.readLine();

        EstadoAnimal estado = leerEstadoAnimal();
        Animal animal = animales.get(opcion);

        animal.setNombre(nombre);
        animal.setEspecie(especie);
        animal.setRaza(raza);
        animal.setEdad(edad);
        animal.setSexo(sexo);
        animal.setDescripcion(descripcion);
        animal.setEstado(estado);

        if (!animalDao.actualizar(animal)) {
            System.out.println("No se ha podido guardar el animal modificado.");
            return;
        }
        System.out.println("✓ Animal modificado.");
    }

    /** Busca animales activos por nombre y muestra sus datos. */
    public static void buscarAnimalPorNombre() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar animal por nombre ---");

        System.out.print("Nombre: ");
        String nombre = br.readLine();

        boolean encontrado = false;
        for (Animal animal : animales) {
            if (esIgualIgnoreCase(animal.getNombre(), nombre)) {
                System.out.println("- Animal encontrado -");
                System.out.println("--> Nombre: " + animal.getNombre());
                System.out.println("--> Especie: " + animal.getEspecie());
                System.out.println("--> Raza: " + animal.getRaza());
                System.out.println("--> Edad: " + animal.getEdad());
                System.out.println("--> Sexo: " + animal.getSexo());
                System.out.println("--> Descripcion: " + animal.getDescripcion());
                System.out.println("--> Ingreso: " + animal.getFechaIngreso());
                System.out.println("--> En refugio: " + animal.isEnRefugio());

                encontrado = true;
            }
        }
        if (!encontrado) {
            System.out.println("No se ha podido encontrar el animal");
        }
    }

    /** Busca animales activos por especie y muestra sus datos. */
    public static void buscarAnimalPorEspecie() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar animal por especie ---");

        System.out.print("Especie: ");
        String especie = br.readLine();

        boolean encontrado = false;
        for (Animal animal : animales) {
            if (esIgualIgnoreCase(animal.getEspecie(), especie)) {
                System.out.println("- Animal encontrado -");
                System.out.println("--> Nombre: " + animal.getNombre());
                System.out.println("--> Especie: " + animal.getEspecie());
                System.out.println("--> Raza: " + animal.getRaza());
                System.out.println("--> Edad: " + animal.getEdad());
                System.out.println("--> Sexo: " + animal.getSexo());
                System.out.println("--> Descripcion: " + animal.getDescripcion());
                System.out.println("--> Ingreso: " + animal.getFechaIngreso());
                System.out.println("--> En refugio: " + animal.isEnRefugio());

                encontrado = true;
            }
        }
        if (!encontrado) {
            System.out.println("No se ha podido encontrar el animal");
        }
    }

    /** Busca animales activos por raza y muestra sus datos. */
    public static void buscarAnimalPorRaza() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar animal por raza ---");

        System.out.print("Raza: ");
        String raza = br.readLine();

        boolean encontrado = false;
        for (Animal animal : animales) {
            if (esIgualIgnoreCase(animal.getRaza(), raza)) {
                System.out.println("- Animal encontrado -");
                System.out.println("--> Nombre: " + animal.getNombre());
                System.out.println("--> Especie: " + animal.getEspecie());
                System.out.println("--> Raza: " + animal.getRaza());
                System.out.println("--> Edad: " + animal.getEdad());
                System.out.println("--> Sexo: " + animal.getSexo());
                System.out.println("--> Descripcion: " + animal.getDescripcion());
                System.out.println("--> Ingreso: " + animal.getFechaIngreso());
                System.out.println("--> En refugio: " + animal.isEnRefugio());

                encontrado = true;
            }
        }
        if (!encontrado) {
            System.out.println("No se ha podido encontrar el animal");
        }
    }

    /** Muestra las opciones para consultar y actualizar historiales médicos. */
    public static void menuHistorialMedico() throws IOException {
        int opcion = -1;
        do {
            System.out.println("------");
            System.out.print("=== Menú historial médico ===\n" +
                    "\t1) Consultar historial\n" +
                    "\t2) Nueva consulta\n" +
                    "\t3) Volver\n" +
                    "--> Opción: "
            );
            try {
                opcion = Integer.parseInt(br.readLine());
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
                continue;
            } catch (IOException e) {
                System.out.println("Error");
            }

            switch (opcion) {
                case 1:
                    consultarHistorialMedico();
                    break;
                case 2:
                    nuevaConsultaMedica();
                    break;
                case 3:
                    System.out.println("*Volviendo al menú principal");
                    break;
                default:
                    System.out.println("Error: Introduce un numero entero del 1 al 3");
            }
        } while (opcion != 3);
    }

    /** Muestra el historial médico del animal seleccionado. */
    public static void consultarHistorialMedico() {
        System.out.println("------");
        System.out.println("--- Consultar historial médico ---");

        mostrarLista(animales);

        System.out.print("--> Elige: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= animales.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Animal animal = animales.get(opcion);
        System.out.println("------");
        System.out.println("Historial médico:");
        for (RegistroMedico registro : animal.getHistorialMedico()) {
            System.out.println("--> (" + registro.getFecha() + ") " + registro.getVeterinario() + ":");
            System.out.println(registro.getDescripcion());
            System.out.println("---------");
        }
    }

    /** Solicita una consulta médica y la persiste en el historial del animal. */
    public static void nuevaConsultaMedica() throws IOException {
        System.out.println("------");
        System.out.println("--- Nueva consulta médica ---");

        mostrarLista(animales);

        System.out.print("--> Elige: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= animales.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Animal animal = animales.get(opcion);
        System.out.println("------");
        Date fecha = leerFecha("Fecha (dd/mm/yyyy): ");
        System.out.print("Descripción: ");
        String descripcion = br.readLine();
        System.out.print("Veterinario: ");
        String vet = br.readLine();
        if (descripcion == null || vet == null) {
            System.out.println("No se han podido leer los datos de la consulta.");
            return;
        }
        RegistroMedico reg = new RegistroMedico(fecha, descripcion, vet);
        if (!animalDao.anadirRegistroMedico(animal.getId(), reg)) {
            System.out.println("No se ha podido guardar el registro médico.");
            return;
        }
        animal.getHistorialMedico().add(reg);
        System.out.println("Registro médico guardado.");
    }

    /** Muestra el menú de gestión de adoptantes. */
    public static void menuAdoptantes() throws IOException {
        int opcion = -1;
        do {
            System.out.println("------");
            System.out.print("=== Menú adoptantes ===\n" +
                    "\t1) Alta de adoptante\n" +
                    "\t2) Baja de adoptante\n" +
                    "\t3) Modificar adoptante\n" +
                    "\t4) Listado de adoptantes\n" +
                    "\t5) Búsqueda por nombre\n" +
                    "\t6) Búsqueda por apellidos\n" +
                    "\t7) Búsqueda por DNI\n" +
                    "\t8) Consultar solicitudes y adopciones\n" +
                    "\t9) Volver\n" +
                    "--> Opción: "
            );
            try {
                opcion = Integer.parseInt(br.readLine());
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
                continue;
            } catch (IOException e) {
                System.out.println("Error");
            }

            switch (opcion) {
                case 1:
                    altaAdoptante();
                    break;
                case 2:
                    bajaAdoptante();
                    break;
                case 3:
                    editarAdoptante();
                    break;
                case 4:
                    mostrarLista(adoptantes);
                    break;
                case 5:
                    buscarAdoptantePorNombre();
                    break;
                case 6:
                    buscarAdoptantePorApellidos();
                    break;
                case 7:
                    buscarAdoptantePorDni();
                    break;
                case 8:
                    consultarSolicitudesAdopciones();
                    break;
                case 9:
                    System.out.println("*Volviendo al menú principal");
                    break;
                default:
                    System.out.println("Error: Introduce un numero entero del 1 al 9");
            }
        } while (opcion != 9);
    }

    /** Solicita los datos de un adoptante nuevo y lo guarda en MongoDB. */
    public static void altaAdoptante() throws IOException {
        System.out.println("------");
        System.out.println("--- Alta adoptante ---");

        System.out.print("DNI: ");
        String dni = br.readLine();
        System.out.print("Nombre: ");
        String nombre = br.readLine();
        System.out.print("Apellidos: ");
        String apellidos = br.readLine();
        System.out.print("Tlf: ");
        String tlf = br.readLine();
        System.out.print("Dirección: ");
        String direccion = br.readLine();
        System.out.print("Email: ");
        String email = br.readLine();

        Date fechaRegistro = leerFecha("Fecha registro (dd/mm/yyyy): ");
        System.out.print("Preferencia: ");
        String pref = br.readLine();

        Adoptante adoptante = new Adoptante(dni, nombre, apellidos, tlf, direccion,
                email, fechaRegistro, pref);
        adoptante.setId(adoptanteDao.siguienteId());
        adoptantes.add(adoptante);
        all_adoptantes.add(adoptante);

        adoptanteDao.insertar(adoptante);
        System.out.println("✓ Adoptante dado de alta con id " + adoptante.getId());
    }

    /** Da de baja el adoptante seleccionado sin borrarlo del historial. */
    public static void bajaAdoptante() {
        System.out.println("------");
        System.out.println("--- Baja de adoptante ---");

        mostrarLista(adoptantes);
        System.out.print("--> Opción: ");

        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adoptantes.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Adoptante aEliminar = adoptantes.get(opcion);
        if (!adoptanteDao.marcarEliminado(aEliminar.getId())) {
            System.out.println("No se ha podido ocultar el adoptante de la base de datos.");
            return;
        }
        aEliminar.setEnRefugio(false);
        adoptantes.remove(aEliminar);

        System.out.println("✓ Adoptante ocultado; se conserva en el historial.");
    }

    /**
     * Permite modificar los datos de un adoptante activo.
     *
     * @throws IOException si no se puede leer la entrada
     */
    public static void editarAdoptante() throws IOException {
        System.out.println("------");
        System.out.println("--- Editar adoptante ---");

        mostrarLista(adoptantes);

        System.out.print("--> Editar: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adoptantes.size()) {
            System.out.println("Índice no válido");
            return;
        }

        System.out.print("DNI: ");
        String dni = br.readLine();
        System.out.print("Nombre: ");
        String nombre = br.readLine();
        System.out.print("Apellidos: ");
        String apellidos = br.readLine();
        System.out.print("Tlf: ");

        String tlf = br.readLine();
        System.out.print("Dirección: ");
        String direccion = br.readLine();
        System.out.print("Email: ");
        String email = br.readLine();
        System.out.print("Preferencia: ");
        String pref = br.readLine();

        Adoptante adopt = adoptantes.get(opcion);

        adopt.setDni(dni);
        adopt.setNombre(nombre);
        adopt.setApellidos(apellidos);
        adopt.setTelefono(tlf);
        adopt.setDireccion(direccion);
        adopt.setEmail(email);
        adopt.setPreferencias(pref);

        if (!adoptanteDao.actualizar(adopt)) {
            System.out.println("No se ha podido guardar el adoptante modificado.");
            return;
        }
        System.out.println("✓ Adoptante modificado.");
    }

    /** Busca adoptantes activos por nombre y muestra sus datos. */
    public static void buscarAdoptantePorNombre() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adoptante por nombre ---");

        System.out.print("Nombre: ");
        String nombre = br.readLine();

        boolean encontrado = false;
        for (Adoptante adoptante : adoptantes) {
            if (esIgualIgnoreCase(adoptante.getNombre(), nombre)) {
                System.out.println("- Adoptante encontrado -");
                System.out.println("--> DNI: " + adoptante.getDni());
                System.out.println("--> Nombre: " + adoptante.getNombre());
                System.out.println("--> Apellidos: " + adoptante.getApellidos());
                System.out.println("--> Tlf: " + adoptante.getTelefono());
                System.out.println("--> Dirección: " + adoptante.getDireccion());
                System.out.println("--> Email: " + adoptante.getEmail());
                System.out.println("--> Registro: " + adoptante.getFechaRegistro());
                System.out.println("--> Preferencias: " + adoptante.getPreferencias());
                System.out.println("--> En refugio: " + adoptante.isEnRefugio());

                encontrado = true;
            }
        }
        if (!encontrado) {
            System.out.println("No se ha podido encontrar el adoptante");
        }
    }

    /** Busca adoptantes activos por apellidos y muestra sus datos. */
    public static void buscarAdoptantePorApellidos() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adoptante por apellidos ---");

        System.out.print("Apellidos: ");
        String apellidos = br.readLine();

        boolean encontrado = false;
        for (Adoptante adoptante : adoptantes) {
            if (esIgualIgnoreCase(adoptante.getApellidos(), apellidos)) {
                System.out.println("- Adoptante encontrado -");
                System.out.println("--> DNI: " + adoptante.getDni());
                System.out.println("--> Nombre: " + adoptante.getNombre());
                System.out.println("--> Apellidos: " + adoptante.getApellidos());
                System.out.println("--> Tlf: " + adoptante.getTelefono());
                System.out.println("--> Dirección: " + adoptante.getDireccion());
                System.out.println("--> Email: " + adoptante.getEmail());
                System.out.println("--> Registro: " + adoptante.getFechaRegistro());
                System.out.println("--> Preferencias: " + adoptante.getPreferencias());
                System.out.println("--> En refugio: " + adoptante.isEnRefugio());

                encontrado = true;
            }
        }
        if (!encontrado) {
            System.out.println("No se ha podido encontrar el adoptante");
        }
    }

    /** Busca adoptantes activos por DNI y muestra sus datos. */
    public static void buscarAdoptantePorDni() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adoptante por DNI ---");

        System.out.print("DNI: ");
        String dni = br.readLine();

        boolean encontrado = false;
        for (Adoptante adoptante : adoptantes) {
            if (esIgualIgnoreCase(adoptante.getDni(), dni)) {
                System.out.println("- Adoptante encontrado -");
                System.out.println("--> DNI: " + adoptante.getDni());
                System.out.println("--> Nombre: " + adoptante.getNombre());
                System.out.println("--> Apellidos: " + adoptante.getApellidos());
                System.out.println("--> Tlf: " + adoptante.getTelefono());
                System.out.println("--> Dirección: " + adoptante.getDireccion());
                System.out.println("--> Email: " + adoptante.getEmail());
                System.out.println("--> Registro: " + adoptante.getFechaRegistro());
                System.out.println("--> Preferencias: " + adoptante.getPreferencias());
                System.out.println("--> En refugio: " + adoptante.isEnRefugio());

                encontrado = true;
            }
        }
        if (!encontrado) {
            System.out.println("No se ha podido encontrar el adoptante");
        }
    }

    /** Muestra las adopciones asociadas al adoptante seleccionado. */
    public static void consultarSolicitudesAdopciones() {
        System.out.println("------");
        System.out.println("--- Consultar solicitudes y adopciones ---");

        mostrarLista(adoptantes);

        System.out.print("--> Elige: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adoptantes.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Adoptante adoptante = adoptantes.get(opcion);
        List<Adopcion> susAdopciones = adopcionDao.buscarPorAdoptante(adoptante.getId());
        if (susAdopciones.isEmpty()) {
            System.out.println("De momento no hay adopciones.");
            return;
        }

        for (int i = 0; i < susAdopciones.size(); i++) {
            Adopcion adopcion = susAdopciones.get(i);
            String nombreAnimal = adopcion.getAnimal() == null ? "animal no disponible" : adopcion.getAnimal().getNombre();
            if (adopcion.getEstado() == EstadoAdopcion.APROBADA) {
                System.out.println(i + " - " + nombreAnimal + " --> APROBADA");
            } else {
                System.out.println(i + " - " + nombreAnimal);
            }
        }
    }

    /** Muestra el menú de gestión de adopciones. */
    public static void menuAdopciones() throws IOException {
        int opcion = -1;
        do {
            System.out.println("------");
            System.out.print("=== Menú adopciones ===\n" +
                    "\t1) Alta de adopción\n" +
                    "\t2) Baja de adopción\n" +
                    "\t3) Modificar adopción\n" +
                    "\t4) Listado de adopciones\n" +
                    "\t5) Búsqueda por animal\n" +
                    "\t6) Búsqueda por adoptante\n" +
                    "\t7) Nueva consulta\n" +
                    "\t8) Volver\n" +
                    "--> Opción: "
            );
            try {
                opcion = Integer.parseInt(br.readLine());
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
                continue;
            } catch (IOException e) {
                System.out.println("Error");
            }

            switch (opcion) {
                case 1:
                    altaAdopcion();
                    break;
                case 2:
                    bajaAdopcion();
                    break;
                case 3:
                    editarAdopcion();
                    break;
                case 4:
                    mostrarLista(adopciones);
                    break;
                case 5:
                    buscarAdopcionPorAnimal();
                    break;
                case 6:
                    buscarAdopcionPorAdoptante();
                    break;
                case 7:
                    nuevoSeguimiento();
                    break;
                case 8:
                    System.out.println("*Volviendo al menú principal");
                    break;
                default:
                    System.out.println("Error: Introduce un numero entero del 1 al 8");
            }
        } while (opcion != 8);
    }

    /** Solicita los datos de una solicitud de adopción y la guarda. */
    public static void altaAdopcion() throws IOException {
        System.out.println("------");
        System.out.println("--- Alta adopción ---");

        if (adoptantes.isEmpty()) {
            System.out.println("No hay adoptantes disponibles para registrar una adopción.");
            return;
        }
        if (animales.isEmpty()) {
            System.out.println("No hay animales disponibles para registrar una adopción.");
            return;
        }

        System.out.println("Elige qué adoptante quiere tramitar adopción:");
        mostrarLista(adoptantes);
        System.out.print("--> Opción: ");

        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adoptantes.size()) {
            System.out.println("Índice no válido");
            return;
        }
        Adoptante adoptante = adoptantes.get(opcion);

        System.out.println("Elige qué animal quiere adoptar:");
        mostrarLista(animales);
        System.out.print("--> Opción: ");

        int opc = -1;
        try {
            opc = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opc < 0 || opc >= animales.size()) {
            System.out.println("Índice no válido");
            return;
        }
        Animal animal = animales.get(opc);

        for (Adopcion existente : adopciones) {
            if (existente.getEstado() == EstadoAdopcion.PENDIENTE
                    && existente.getAnimal() != null
                    && existente.getAdoptante() != null
                    && existente.getAnimal().getId() == animal.getId()
                    && existente.getAdoptante().getId() == adoptante.getId()) {
                System.out.println("Ya existe una solicitud pendiente para este animal y adoptante.");
                return;
            }
        }

        Date fecha = leerFecha("Fecha (dd/mm/yyyy): ");

        System.out.print("Observaciones: ");
        String observ = br.readLine();
        if (observ == null) {
            System.out.println("No se han podido leer las observaciones.");
            return;
        }

        Adopcion adopcion = new Adopcion(animal, adoptante, fecha, observ);
        adopcion.setId(adopcionDao.siguienteId());

        adoptante.getAdopciones().add(adopcion);
        animal.getAdopciones().add(adopcion);

        adopciones.add(adopcion);
        all_adopciones.add(adopcion);

        adopcionDao.insertar(adopcion);
        System.out.println("✓ Adopcion registrada.");
    }

    /** Da de baja la adopción seleccionada sin borrarla del historial. */
    public static void bajaAdopcion() {
        System.out.println("------");
        System.out.println("--- Baja de adopcion ---");

        mostrarLista(adopciones);
        System.out.print("--> Opción: ");

        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adopciones.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Adopcion aEliminar = adopciones.get(opcion);
        if (!adopcionDao.marcarEliminado(aEliminar.getId())) {
            System.out.println("No se ha podido ocultar la adopción de la base de datos.");
            return;
        }
        aEliminar.setEnRefugio(false);
        adopciones.remove(aEliminar);

        if (aEliminar.getAdoptante() != null) {
            aEliminar.getAdoptante().getAdopciones().remove(aEliminar);
        }
        if (aEliminar.getAnimal() != null) {
            aEliminar.getAnimal().getAdopciones().remove(aEliminar);
        }
        System.out.println("✓ Adopción ocultada; se conserva en el historial.");
    }

    /**
     * Permite modificar las fechas, observaciones y estado de una adopción.
     *
     * @throws IOException si no se puede leer la entrada
     */
    public static void editarAdopcion() throws IOException {
        System.out.println("------");
        System.out.println("--- Editar adopción ---");

        mostrarLista(adopciones);

        System.out.print("--> Editar: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adopciones.size()) {
            System.out.println("Índice no válido");
            return;
        }

        Date fechaSolic = leerFecha("Fecha solicitud (dd/mm/yyyy): ");

        Date fechaResol = null;
        while (true) {
            System.out.print("Fecha resolución (dd/mm/yyyy, vacío si no hay): ");
            String entradaFechaResolucion = br.readLine();
            if (entradaFechaResolucion == null) {
                throw new IOException("No se ha podido leer la fecha de resolución.");
            }
            if (entradaFechaResolucion.trim().isEmpty()) {
                break;
            }
            try {
                fechaResol = parsearFecha(entradaFechaResolucion);
                break;
            } catch (ParseException e) {
                System.out.println("Fecha de resolución no válida. Usa el formato dd/mm/yyyy.");
            }
        }

        System.out.print("Observaciones: ");
        String observ = br.readLine();

        EstadoAdopcion estado = leerEstadoAdopcion();

        Adopcion adopc = adopciones.get(opcion);

        adopc.setFechaSolicitud(fechaSolic);
        adopc.setFechaResolucion(fechaResol);
        adopc.setObservaciones(observ);
        adopc.setEstado(estado);

        if (!adopcionDao.actualizar(adopc)) {
            System.out.println("No se ha podido guardar la adopción modificada.");
            return;
        }
        System.out.println("✓ Adopcion modificada.");
    }

    /** Busca adopciones activas por nombre del animal. */
    public static void buscarAdopcionPorAnimal() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adopcion por animal ---");

        System.out.print("Nombre animal: ");
        String animalNombre = br.readLine();

        boolean encontrada = false;
        List<Adopcion> encontradas = new ArrayList<>();
        for (Adopcion adopc : adopciones) {
            if (adopc.getAnimal() != null
                    && esIgualIgnoreCase(adopc.getAnimal().getNombre(), animalNombre)) {
                encontradas.add(adopc);
                encontrada = true;
            }
        }
        if (!encontrada) {
            System.out.println("No se ha podido encontrar la adopción");
        } else {
            System.out.println("- Adopcion(es) encontrada(s) -");
            for (Adopcion adopcion : encontradas) {
                System.out.println("--> Animal: " + adopcion.getAnimal().getNombre());
                System.out.println("--> Adoptante: " + adopcion.getAdoptante().getNombre());
                System.out.println("--> Estado: " + adopcion.getEstado());
                System.out.println("----------");
            }
        }
    }

    /** Busca adopciones activas por nombre del adoptante. */
    public static void buscarAdopcionPorAdoptante() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adopcion por adoptante ---");

        System.out.print("Nombre adoptante: ");
        String adoptanteNombre = br.readLine();

        boolean encontrada = false;
        List<Adopcion> encontradas = new ArrayList<>();
        for (Adopcion adopc : adopciones) {
            if (adopc.getAdoptante() != null
                    && esIgualIgnoreCase(adopc.getAdoptante().getNombre(), adoptanteNombre)) {
                encontradas.add(adopc);
                encontrada = true;
            }
        }
        if (!encontrada) {
            System.out.println("No se ha podido encontrar la adopción");
        } else {
            System.out.println("- Adopcion(es) encontrada(s) -");
            for (Adopcion adopcion : encontradas) {
                System.out.println("--> Animal: " + adopcion.getAnimal().getNombre());
                System.out.println("--> Adoptante: " + adopcion.getAdoptante().getNombre());
                System.out.println("--> Estado: " + adopcion.getEstado());
                System.out.println("----------");
            }
        }
    }

    /** Solicita y guarda un seguimiento para la adopción seleccionada. */
    public static void nuevoSeguimiento() throws IOException {
        System.out.println("------");
        System.out.println("--- Nuevo seguimiento ---");

        mostrarLista(adopciones);

        System.out.print("--> Editar: ");
        int opcion = -1;
        try {
            opcion = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Valor no válido");
            return;
        } catch (IOException e) {
            System.out.println("Error");
        }

        if (opcion < 0 || opcion >= adopciones.size()) {
            System.out.println("Índice no válido");
            return;
        }

        mostrarLista(adopciones.get(opcion).getSeguimiento());

        Date fecha = leerFecha("Fecha (dd/mm/yyyy): ");

        System.out.print("Comentario: ");
        String comentario = br.readLine();

        Seguimiento seguimiento = new Seguimiento(fecha, comentario, adopciones.get(opcion));
        if (!adopcionDao.anadirSeguimiento(adopciones.get(opcion).getId(), seguimiento)) {
            System.out.println("No se ha podido guardar el seguimiento.");
            return;
        }
        adopciones.get(opcion).getSeguimiento().add(seguimiento);

        System.out.println("Nuevo seguimiento añadido");
    }

    /** Muestra el menú de información y administración del refugio. */
    public static void menuRefugio() throws IOException {
        int opcion = -1;
        do {
            System.out.println("------");
            System.out.print("=== Menú del Refugio ===\n" +
                    "\t1) Información general\n" +
                    "\t2) Datos de contacto\n" +
                    "\t3) Modificar datos\n" +
                    "\t4) Historial de afiliados\n" +
                    "\t5) Historial de animales\n" +
                    "\t6) Historial de adopciones\n" +
                    "\t7) Volver\n" +
                    "--> Opción: "
            );
            try {
                opcion = Integer.parseInt(br.readLine());
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
                continue;
            } catch (IOException e) {
                System.out.println("Error");
            }

            switch (opcion) {
                case 1:
                    informacionGeneral();
                    break;
                case 2:
                    datosContacto();
                    break;
                case 3:
                    modificarDatos();
                    break;
                case 4:
                    historialAfiliados();
                    break;
                case 5:
                    historialAnimales();
                    break;
                case 6:
                    historialAdopciones();
                    break;
                case 7:
                    System.out.println("*Volviendo al menú principal");
                    break;
                default:
                    System.out.println("Error: Introduce un numero entero del 1 al 7");
            }
        } while (opcion != 7);
    }

    /** Muestra la información general del refugio. */
    public static void informacionGeneral() throws IOException {
        System.out.println("---**********************---");
        System.out.println("--- Bienvenido al Refugio " + refugio.getNombre() + "  ---");
        System.out.println("En este lugar, abierto en " + refugio.getFechaApertura() + " nos tomamos muy en serio las animaladas, tanto asi \n" +
                " que damos la bienvenida con brazos abiertos a todos los animales que te puedas imaginar. \n" +
                "Desde animales chorizo abandonados, exoticos o simplemente que ya no pueden ser cuidados por sus anteriores dueños \n" +
                "tienen aqui su nuevo y calido hogar. \n" +
                "Por ello ven a disfrutar de ellos en " + refugio.getDireccion());
        System.out.println("---**********************---");
    }

    /** Muestra los datos de contacto del refugio. */
    public static void datosContacto() throws IOException {
        System.out.println("---**********************---");
        System.out.println("--- Contactanos por estos medios  ---");
        System.out.println("Nuestro e-mail: " + refugio.getEmail());
        System.out.println("Nuestro telefono: " + refugio.getTelefono());
        System.out.println("Nuestro codigo postal: " + refugio.getCif());
        System.out.println("---**********************---");
    }

    /** Solicita y guarda los datos generales y de contacto del refugio. */
    public static void modificarDatos() throws IOException {
        System.out.println("---** Introduce los nuevos datos **---");
        System.out.println("Nuevo nombre: ");
        refugio.setNombre(br.readLine());
        System.out.println("Nuevo CIF: ");
        refugio.setCif(br.readLine());
        System.out.println("Nueva direccion: ");
        refugio.setDireccion(br.readLine());
        System.out.println("Nuevo Telefono: ");
        refugio.setTelefono(br.readLine());
        System.out.println("Nuevo e-mail:");
        refugio.setEmail(br.readLine());

        refugioDao.guardar(refugio);

        System.out.println("Datos cambiados con exito");
    }

    /** Muestra el historial de adoptantes, incluidos los dados de baja. */
    public static void historialAfiliados() throws IOException {
        System.out.println("Hemos tenido en total " + all_adoptantes.size() + " afiliados");
        System.out.println("---** Estos son todos los afiliados que hemos tenido **---");
        for (Adoptante a : all_adoptantes) {
            System.out.println(a.getNombre() + " " + a.getApellidos());
        }
    }

    /** Muestra el historial de animales, incluidos los dados de baja. */
    public static void historialAnimales() throws IOException {
        System.out.println("Hemos tenido en total " + all_animales.size() + " animales");
        System.out.println("---** Estos son todos los animales que hemos albergado **---");
        for (Animal a : all_animales) {
            System.out.println(a.getNombre() + " --> " + a.getEspecie() + " | " + a.getRaza());
        }
    }

    /** Muestra el número total de adopciones registradas. */
    public static void historialAdopciones() throws IOException {
        System.out.println("¡Hemos logrado que " + all_adopciones.size() + " animales encontraran una nueva familia! Y sumando!!");
    }
    /**
     * Muestra los elementos de una lista con el índice que se usa en los menús.
     *
     * @param lista elementos que se van a mostrar
     */
    public static void mostrarLista(List<?> lista) {
        System.out.println("------");
        System.out.println("--- Mostrar lista ---");
        for (int i = 0; i < lista.size(); i++) {
            System.out.println(i + " - " + lista.get(i));
        }
    }

    /** Solicita una edad entera no negativa. */
    private static int leerEdad() throws IOException {
        while (true) {
            System.out.print("Edad: ");
            String entrada = br.readLine();
            if (entrada == null) {
                throw new IOException("No se ha podido leer la edad.");
            }
            try {
                int edad = Integer.parseInt(entrada);
                if (edad < 0) {
                    System.out.println("Error. La edad no puede ser negativa.");
                    continue;
                }
                return edad;
            } catch (NumberFormatException e) {
                System.out.println("Error. Introduce una edad válida en números.");
            }
        }
    }

    /** Solicita el sexo hasta recibir uno de los valores admitidos. */
    private static Sexo leerSexo() throws IOException {
        while (true) {
            System.out.print("Sexo (M | H): ");
            String entrada = br.readLine();
            if (entrada == null) {
                throw new IOException("No se ha podido leer el sexo.");
            }
            if (esIgualIgnoreCase(entrada, "M")) {
                return Sexo.MACHO;
            }
            if (esIgualIgnoreCase(entrada, "H")) {
                return Sexo.HEMBRA;
            }
            System.out.println("Sexo no válido. Introduce M o H.");
        }
    }

    /** Solicita una fecha válida con formato {@code dd/MM/yyyy}. */
    private static Date leerFecha(String mensaje) throws IOException {
        while (true) {
            System.out.print(mensaje);
            String entrada = br.readLine();
            if (entrada == null) {
                throw new IOException("No se ha podido leer la fecha.");
            }
            try {
                return parsearFecha(entrada);
            } catch (ParseException e) {
                System.out.println("Fecha no válida. Usa el formato dd/mm/yyyy.");
            }
        }
    }

    /** Convierte una fecha estricta con formato {@code dd/MM/yyyy}. */
    private static Date parsearFecha(String entrada) throws ParseException {
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
        formato.setLenient(false);
        ParsePosition posicion = new ParsePosition(0);
        Date fecha = formato.parse(entrada, posicion);
        if (fecha == null || posicion.getIndex() != entrada.length()) {
            throw new ParseException("Fecha no válida.", Math.max(posicion.getErrorIndex(), posicion.getIndex()));
        }
        return fecha;
    }

    /** Solicita un estado de animal válido. */
    private static EstadoAnimal leerEstadoAnimal() throws IOException {
        while (true) {
            System.out.print("Estado (Disponible | Reservado | Adoptado | Tratamiento): ");
            String entrada = br.readLine();
            if (entrada == null) {
                throw new IOException("No se ha podido leer el estado del animal.");
            }
            if (esIgualIgnoreCase(entrada, "disponible")) return EstadoAnimal.DISPONIBLE;
            if (esIgualIgnoreCase(entrada, "reservado")) return EstadoAnimal.RESERVADO;
            if (esIgualIgnoreCase(entrada, "adoptado")) return EstadoAnimal.ADOPTADO;
            if (esIgualIgnoreCase(entrada, "tratamiento")) return EstadoAnimal.EN_TRATAMIENTO;
            System.out.println("Estado no válido. Elige Disponible, Reservado, Adoptado o Tratamiento.");
        }
    }

    /** Solicita un estado de adopción válido. */
    private static EstadoAdopcion leerEstadoAdopcion() throws IOException {
        while (true) {
            System.out.print("Estado (Pendiente | Aprobada | Rechazada): ");
            String entrada = br.readLine();
            if (entrada == null) {
                throw new IOException("No se ha podido leer el estado de la adopción.");
            }
            if (esIgualIgnoreCase(entrada, "pendiente")) return EstadoAdopcion.PENDIENTE;
            if (esIgualIgnoreCase(entrada, "aprobada")) return EstadoAdopcion.APROBADA;
            if (esIgualIgnoreCase(entrada, "rechazada")) return EstadoAdopcion.RECHAZADA;
            System.out.println("Estado no válido. Elige Pendiente, Aprobada o Rechazada.");
        }
    }

    /** Compara dos textos sin distinguir mayúsculas de minúsculas. */
    private static boolean esIgualIgnoreCase(String valor, String esperado) {
        return valor != null && esperado != null && valor.equalsIgnoreCase(esperado);
    }
}
