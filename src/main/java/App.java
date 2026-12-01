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
import org.bson.Document;

import java.io.BufferedReader;
import java.io.Console;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.security.GeneralSecurityException;

public class App {

    static BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

    static Refugio refugio = new Refugio();
    static RefugioDao refugioDao = new RefugioDao();
    // Listas con todos los objetos
    static List<Animal> all_animales = new ArrayList<>();
    static List<Adoptante> all_adoptantes = new ArrayList<>();
    static List<Adopcion> all_adopciones = new ArrayList<>();

    // Listas con los objetos dados de alta
    static List<Animal> animales = new ArrayList<>();
    static List<Adoptante> adoptantes = new ArrayList<>();
    static List<Adopcion> adopciones = new ArrayList<>();

    static AnimalDao animalDao = new AnimalDao();
    static AdoptanteDao adoptanteDao = new AdoptanteDao();
    static AdopcionDao adopcionDao = new AdopcionDao();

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
        cargarDatosIniciales();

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
                opcion = Integer.parseInt(br.readLine());
            } catch (NumberFormatException e) {
                System.out.println("Valor no válido");
            } catch (IOException e) {
                System.out.println("Error");
            }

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
        } while (opcion != 8);
    }

    private static String iniciarSesion() throws IOException, GeneralSecurityException {
        if (GestorCredenciales.crearUsuarioInicialSiNoExiste()) {
            System.out.println("Se ha creado el usuario de control: admin / 12345Abcde.");
            System.out.println("Cambia esta contraseña desde la opción 7 del menú.");
        }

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
            System.out.println(e.getMessage());   // motivo: formato, usuario repetido...
        } finally {
            Arrays.fill(contrasena, '\0');
            Arrays.fill(confirmacion, '\0');
        }
    }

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

    public static void cargarDatosIniciales() {
        all_animales.clear();
        all_adoptantes.clear();
        all_adopciones.clear();
        animales.clear();
        adoptantes.clear();
        adopciones.clear();

        all_animales.addAll(animalDao.listarTodos());
        animales.addAll(all_animales);

        all_adoptantes.addAll(adoptanteDao.listarTodos());
        adoptantes.addAll(all_adoptantes);

        // Se cargan después de animales y adoptantes porque son referencias.
        all_adopciones.addAll(adopcionDao.listarTodos());
        adopciones.addAll(all_adopciones);

        Refugio refugioCargado = refugioDao.obtener();
        if (refugioCargado != null) {
            refugio = refugioCargado;
        }
    }

    public static void exportadorJSON() throws IOException {
        String carpeta = "exportacionesJSON";
        Files.createDirectories(Paths.get(carpeta));
        String fichero = carpeta + File.separator + "exportacion.json";

        JSON_XMLexporters.exportarJson(obtenerDatosDeTodasLasColecciones(), fichero);
        System.out.println("Exportación JSON guardada en " + fichero);
    }

    public static void exportadorXML() throws IOException {
        String carpeta = "exportacionesXML";
        Files.createDirectories(Paths.get(carpeta));
        String fichero = carpeta + File.separator + "exportacion.xml";

        JSON_XMLexporters.exportarXml(obtenerDatosDeTodasLasColecciones(), "baseDatos", "coleccion", fichero);
        System.out.println("Exportación XML guardada en " + fichero);
    }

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


    /**
     * Muestra las opciones para administrar piezas.
     */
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

    /**
     * Pide los datos de un animal nuevo y lo guarda
     */
    public static void altaAnimal() throws IOException {
        System.out.println("------");
        System.out.println("--- Alta animal ---");

        System.out.print("Nombre: ");
        String nombre = br.readLine();
        System.out.print("Especie: ");
        String especie = br.readLine();
        System.out.print("Raza: ");
        String raza = br.readLine();

        int edad;
        try {
            System.out.print("Edad: ");
            edad = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Error. Introduce una edad válida en números");
            return;
        } catch (IOException e) {
            System.out.println("Error al leer la edad");
            return;
        }

        System.out.print("Sexo (M | H): ");
        Sexo sexo;
        String teclado = br.readLine();
        if (teclado.equalsIgnoreCase("M")) {
            sexo = Sexo.MACHO;
        } else if (teclado.equalsIgnoreCase("H")) {
            sexo = Sexo.HEMBRA;
        } else {
            System.out.println("Elige una de las opciones disponibles");
            return;
        }

        System.out.print("Descripción: ");
        String descripcion = br.readLine();

        Date fechaIngreso;
        try {
            SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
            formato.setLenient(false);
            System.out.print("Fecha ingreso (dd/mm/yyyy): ");
            fechaIngreso = formato.parse(br.readLine());
        } catch (ParseException e) {
            System.out.println("Fecha no válida. Usa el formato dd/mm/yyyy.");
            return;
        }

        System.out.print("Estado (Disponible | Reservado | Adoptado | Tratamiento): ");
        EstadoAnimal estado;
        String input = br.readLine();
        if (input.equalsIgnoreCase("disponible")) {
            estado = EstadoAnimal.DISPONIBLE;
        } else if (input.equalsIgnoreCase("reservado")) {
            estado = EstadoAnimal.RESERVADO;
        } else if (input.equalsIgnoreCase("adoptado")) {
            estado = EstadoAnimal.ADOPTADO;
        } else if (input.equalsIgnoreCase("tratamiento")) {
            estado = EstadoAnimal.EN_TRATAMIENTO;
        } else {
            System.out.println("Elige una de las opciones disponibles.");
            return;
        }

        Animal animal = new Animal(nombre, especie, raza, edad, sexo, descripcion, fechaIngreso, estado);
        animal.setId(animalDao.siguienteId());
        animales.add(animal);
        all_animales.add(animal);
        System.out.println("Animal creado");
        // BD
        animalDao.insertar(animal);
        System.out.println("✓ Animal dado de alta con id " + animal.getId());
    }

    /**
     * Elimina el animal seleccionado.
     */
    public static void bajaAnimal() {
        System.out.println("------");
        System.out.println("--- Baja de animal ---");

        // Se muestra lista de animales y eligen uno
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
        aEliminar.setEnRefugio(false);
        animales.remove(aEliminar);

        // BD
        animalDao.eliminar(aEliminar.getId());
        System.out.println("✓ Animal borrado.");
    }

    /**
     * Permite cambiar los datos de un animal en alta.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void editarAnimal() throws IOException {
        System.out.println("------");
        System.out.println("--- Editar animal ---");

        // Se muestra lista de animales y eligen uno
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

        // Nuevos valores
        System.out.print("Nombre: ");
        String nombre = br.readLine();
        System.out.print("Especie: ");
        String especie = br.readLine();
        System.out.print("Raza: ");
        String raza = br.readLine();

        int edad;
        try {
            System.out.print("Edad: ");
            edad = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Error. Introduce una edad válida en números");
            return;
        } catch (IOException e) {
            System.out.println("Error al leer la edad");
            return;
        }

        System.out.print("Sexo (M | H): ");
        Sexo sexo;
        String teclado = br.readLine();
        if (teclado.equalsIgnoreCase("M")) {
            sexo = Sexo.MACHO;
        } else if (teclado.equalsIgnoreCase("H")) {
            sexo = Sexo.HEMBRA;
        } else {
            System.out.println("Elige una de las opciones disponibles");
            return;
        }

        System.out.print("Descripción: ");
        String descripcion = br.readLine();

        System.out.print("Estado (Disponible | Reservado | Adoptado | Tratamiento): ");
        EstadoAnimal estado;
        String input = br.readLine();
        if (input.equalsIgnoreCase("disponible")) {
            estado = EstadoAnimal.DISPONIBLE;
        } else if (input.equalsIgnoreCase("reservado")) {
            estado = EstadoAnimal.RESERVADO;
        } else if (input.equalsIgnoreCase("adoptado")) {
            estado = EstadoAnimal.ADOPTADO;
        } else if (input.equalsIgnoreCase("tratamiento")) {
            estado = EstadoAnimal.EN_TRATAMIENTO;
        } else {
            System.out.println("Elige una de las opciones disponibles.");
            return;
        }
        // Sobreescribir
        Animal animal = animales.get(opcion);

        animal.setNombre(nombre);
        animal.setEspecie(especie);
        animal.setRaza(raza);
        animal.setEdad(edad);
        animal.setSexo(sexo);
        animal.setDescripcion(descripcion);
        animal.setEstado(estado);

        // BD
        animalDao.actualizar(animal);
        System.out.println("✓ Animal modificado.");
    }

    /**
     * Busca y muestra animal por nombre.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAnimalPorNombre() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar animal por nombre ---");

        System.out.print("Nombre: ");
        String nombre = br.readLine();

        boolean encontrado = false;
        for (Animal animal : animales) {
            if (animal.getNombre().equalsIgnoreCase(nombre)) {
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

    /**
     * Busca y muestra animal por especie.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAnimalPorEspecie() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar animal por especie ---");

        System.out.print("Especie: ");
        String especie = br.readLine();

        boolean encontrado = false;
        for (Animal animal : animales) {
            if (animal.getEspecie().equalsIgnoreCase(especie)) {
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

    /**
     * Busca y muestra animal por raza.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAnimalPorRaza() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar animal por raza ---");

        System.out.print("Raza: ");
        String raza = br.readLine();

        boolean encontrado = false;
        for (Animal animal : animales) {
            if (animal.getRaza().equalsIgnoreCase(raza)) {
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

    public static void consultarHistorialMedico() {
        System.out.println("------");
        System.out.println("--- Consultar historial médico ---");

        // Se muestra lista de animales y eligen uno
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
        // Mostrar historial de ese animal
        System.out.println("------");
        System.out.println("Historial médico:");
        for (RegistroMedico registro : animal.getHistorialMedico()) {
            System.out.println("--> (" + registro.getFecha() + ") " + registro.getVeterinario() + ":");
            System.out.println(registro.getDescripcion());
            System.out.println("---------");
        }
    }

    public static void nuevaConsultaMedica() throws IOException {
        System.out.println("------");
        System.out.println("--- Nueva consulta médica ---");

        // Se muestra lista de animales y eligen uno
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
        // Nueva consulta
        System.out.println("------");
        Date fecha = null;
        try {
            System.out.print("Fecha (dd/mm/yyyy): ");
            fecha = new Date(br.readLine());
        } catch (IOException e) {
            System.out.println("Fecha no válida, sigue el formato del ejemplo");
            return;
        }
        System.out.print("Descripción: ");
        String descripcion = br.readLine();
        System.out.print("Veterinario: ");
        String vet = br.readLine();
        RegistroMedico reg;
        try {
            reg = new RegistroMedico(fecha, descripcion, vet);
        } catch (Exception e) {
            System.out.println("Error, no se ha podido crear el registro");
            return;
        }
        animal.getHistorialMedico().add(reg);
    }

    /**
     * Muestra las opciones para administrar adoptantes.
     */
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

    /**
     * Pide los datos de un adoptante nuevo y lo guarda
     */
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

        Date fechaRegistro;
        try {
            SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
            formato.setLenient(false);
            System.out.print("Fecha registro (dd/mm/yyyy): ");
            fechaRegistro = formato.parse(br.readLine());
        } catch (ParseException e) {
            System.out.println("Fecha no válida. Usa el formato dd/mm/yyyy.");
            return;
        }
        System.out.print("Preferencia: ");
        String pref = br.readLine();

        Adoptante adoptante = new Adoptante(dni, nombre, apellidos, tlf, direccion,
                email, fechaRegistro, pref);
        adoptante.setId(adoptanteDao.siguienteId());
        adoptantes.add(adoptante);
        all_adoptantes.add(adoptante);

        // BD
        adoptanteDao.insertar(adoptante);
        System.out.println("✓ Adoptante dado de alta con id " + adoptante.getId());
    }

    /**
     * Elimina el adoptante seleccionado.
     */
    public static void bajaAdoptante() {
        System.out.println("------");
        System.out.println("--- Baja de adoptante ---");

        // Se muestra lista de adoptantes y eligen uno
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
        aEliminar.setEnRefugio(true);
        adoptantes.remove(aEliminar);

        // BD
        adoptanteDao.eliminar(aEliminar.getId());
        System.out.println("✓ Adoptante borrado.");
    }

    /**
     * Permite cambiar los datos de un adoptante en alta.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void editarAdoptante() throws IOException {
        System.out.println("------");
        System.out.println("--- Editar adoptante ---");

        // Se muestra lista de adoptantes y eligen una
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

        // Nuevos valores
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

        // Sobreescribir
        Adoptante adopt = adoptantes.get(opcion);

        adopt.setDni(dni);
        adopt.setNombre(nombre);
        adopt.setApellidos(apellidos);
        adopt.setTelefono(tlf);
        adopt.setDireccion(direccion);
        adopt.setEmail(email);
        adopt.setPreferencias(pref);

        // BD
        adoptanteDao.actualizar(adopt);
        System.out.println("✓ Adoptante modificado.");
    }

    /**
     * Busca y muestra adoptante por nombre.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAdoptantePorNombre() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adoptante por nombre ---");

        System.out.print("Nombre: ");
        String nombre = br.readLine();

        boolean encontrado = false;
        for (Adoptante adoptante : adoptantes) {
            if (adoptante.getNombre().equalsIgnoreCase(nombre)) {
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

    /**
     * Busca y muestra adoptante por apellidos.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAdoptantePorApellidos() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adoptante por apellidos ---");

        System.out.print("Apellidos: ");
        String apellidos = br.readLine();

        boolean encontrado = false;
        for (Adoptante adoptante : adoptantes) {
            if (adoptante.getApellidos().equalsIgnoreCase(apellidos)) {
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

    /**
     * Busca y muestra adoptante por DNI.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAdoptantePorDni() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adoptante por DNI ---");

        System.out.print("DNI: ");
        String dni = br.readLine();

        boolean encontrado = false;
        for (Adoptante adoptante : adoptantes) {
            if (adoptante.getDni().equalsIgnoreCase(dni)) {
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

    public static void consultarSolicitudesAdopciones() {
        System.out.println("------");
        System.out.println("--- Consultar solicitudes y adopciones ---");

        // Se muestra lista de adoptantes y eligen una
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

        // Mostrar solicitudes + adopciones
        List<Adopcion> susAdopciones = adoptantes.get(opcion).getAdopciones();
        for (int i = 0; i < susAdopciones.size(); i++) {
            if (susAdopciones.get(i).getEstado().toString().equals("APROBADA")) {
                System.out.println(i + " - " + susAdopciones.get(i).getAnimal().getNombre() + " --> APROBADA");
            } else {
                System.out.println(i + " - " + susAdopciones.get(i).getAnimal().getNombre());
            }
        }
    }

    /**
     * Muestra las opciones para administrar adopciones.
     */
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

    /**
     * Pide los datos de una adopcion nueva y lo guarda
     */
    public static void altaAdopcion() throws IOException {
        System.out.println("------");
        System.out.println("--- Alta adopción ---");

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

        Date fecha;
        try {
            SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
            formato.setLenient(false);
            System.out.print("Fecha (dd/mm/yyyy): ");
            fecha = formato.parse(br.readLine());
        } catch (ParseException e) {
            System.out.println("Fecha no válida. Usa el formato dd/mm/yyyy.");
            return;
        }

        System.out.print("Observaciones: ");
        String observ = br.readLine();

        Adopcion adopcion = new Adopcion(animal, adoptante, fecha, observ);
        adopcion.setId(adopcionDao.siguienteId());

        adoptante.getAdopciones().add(adopcion);
        animal.getAdopciones().add(adopcion);

        adopciones.add(adopcion);
        all_adopciones.add(adopcion);

        // BD
        adopcionDao.insertar(adopcion);
        System.out.println("✓ Adopcion registrada.");
    }

    /**
     * Elimina la adopcion seleccionada.
     */
    public static void bajaAdopcion() {
        System.out.println("------");
        System.out.println("--- Baja de adopcion ---");

        // Se muestra lista de adopciones y eligen uno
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
        aEliminar.setEnRefugio(false);
        adopciones.remove(aEliminar);

        aEliminar.getAdoptante().getAdopciones().remove(aEliminar);
        aEliminar.getAnimal().getAdopciones().remove(aEliminar);

        // BD
        adopcionDao.eliminar(aEliminar.getId());
        System.out.println("✓ Adopcion borrada.");
    }

    /**
     * Permite cambiar los datos de un adoptante en alta.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void editarAdopcion() throws IOException {
        System.out.println("------");
        System.out.println("--- Editar adopción ---");

        // Se muestra lista de adopciones y eligen una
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

        // Nuevos valores
        Date fechaSolic;
        try {
            SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
            formato.setLenient(false);
            System.out.print("Fecha solicitud (dd/mm/yyyy): ");
            fechaSolic = formato.parse(br.readLine());
        } catch (ParseException e) {
            System.out.println("Fecha de solicitud no válida. Usa el formato dd/mm/yyyy.");
            return;
        }

        Date fechaResol = null;
        System.out.print("Fecha resolución (dd/mm/yyyy, vacío si no hay): ");
        String entradaFechaResolucion = br.readLine();
        if (!entradaFechaResolucion.trim().isEmpty()) {
            try {
                SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
                formato.setLenient(false);
                fechaResol = formato.parse(entradaFechaResolucion);
            } catch (ParseException e) {
                System.out.println("Fecha de resolución no válida. Usa el formato dd/mm/yyyy.");
                return;
            }
        }

        System.out.print("Observaciones: ");
        String observ = br.readLine();

        System.out.print("Estado (Pendiente | Aprobada | Rechazada): ");
        EstadoAdopcion estado;
        String input = br.readLine();
        if (input.equalsIgnoreCase("pendiente")) {
            estado = EstadoAdopcion.PENDIENTE;
        } else if (input.equalsIgnoreCase("aprobada")) {
            estado = EstadoAdopcion.APROBADA;
        } else if (input.equalsIgnoreCase("rechazada")) {
            estado = EstadoAdopcion.RECHAZADA;
        } else {
            System.out.println("Elige una de las opciones disponibles.");
            return;
        }

        // Sobreescribir
        Adopcion adopc = adopciones.get(opcion);

        adopc.setFechaSolicitud(fechaSolic);
        adopc.setFechaResolucion(fechaResol);
        adopc.setObservaciones(observ);
        adopc.setEstado(estado);

        // BD
        adopcionDao.actualizar(adopc);
        System.out.println("✓ Adopcion modificada.");
    }

    /**
     * Busca y muestra adopcion por animal.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAdopcionPorAnimal() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adopcion por animal ---");

        System.out.print("Nombre animal: ");
        String animalNombre = br.readLine();

        boolean encontrada = false;
        List<Adopcion> encontradas = new ArrayList<>();
        for (Adopcion adopc : adopciones) {
            if (adopc.getAnimal().getNombre().equalsIgnoreCase(animalNombre)) {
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

    /**
     * Busca y muestra adopcion por adoptante.
     *
     * @throws IOException si ocurre un error al leer la entrada
     */
    public static void buscarAdopcionPorAdoptante() throws IOException {
        System.out.println("------");
        System.out.println("--- Buscar adopcion por adoptante ---");

        System.out.print("Nombre adoptante: ");
        String adoptanteNombre = br.readLine();

        boolean encontrada = false;
        List<Adopcion> encontradas = new ArrayList<>();
        for (Adopcion adopc : adopciones) {
            if (adopc.getAdoptante().getNombre().equalsIgnoreCase(adoptanteNombre)) {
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

    public static void nuevoSeguimiento() throws IOException {
        System.out.println("------");
        System.out.println("--- Nuevo seguimiento ---");

        // Se muestra lista de adopciones y eligen una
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

        // Nuevo seguimiento
        Date fecha;
        try {
            SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
            formato.setLenient(false);
            System.out.print("Fecha (dd/mm/yyyy): ");
            fecha = formato.parse(br.readLine());
        } catch (ParseException | IOException e) {
            System.out.println("Fecha no válida. Usa el formato dd/mm/yyyy.");
            return;
        }

        System.out.print("Comentario: ");
        String comentario = br.readLine();

        Seguimiento seguimiento = new Seguimiento(fecha, comentario, adopciones.get(opcion));
        adopciones.get(opcion).getSeguimiento().add(seguimiento);

        System.out.println("Nuevo seguimiento añadido");
    }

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

    public static void informacionGeneral() throws IOException {
        System.out.println("---**********************---");
        System.out.println("--- Bienvenido al Refugio " + refugio.getNombre() + "  ---");
        System.out.println("En este lugar, abierto en " + refugio.getFechaApertura() + " nos tomamos muy en serio las animaladas, tanto que asi \n" +
                " que damos la bienvenida con brazos abiertos a todos los animales que te puedas imaginar. \n" +
                "Desde animales abandonados, exoticos o simplemente que ya no pueden ser cuidados por sus anteriores dueños \n" +
                "tienen aqui su nuevo y calido hogar. \n" +
                "Por ello ven a disfrutar de ellos en " + refugio.getDireccion());
        System.out.println("---**********************---");
    }

    public static void datosContacto() throws IOException {
        System.out.println("---**********************---");
        System.out.println("--- Contactanos por estos medios  ---");
        System.out.println("Nuestro e-mail: " + refugio.getEmail());
        System.out.println("Nuestro telefono: " + refugio.getTelefono());
        System.out.println("Nuestro codigo postal: " + refugio.getCif());
        System.out.println("---**********************---");
    }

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

    public static void historialAfiliados() throws IOException {
        System.out.println("Hemos tenido en total " + all_adoptantes.size() + " afiliados");
        System.out.println("---** Estos son todos los afiliados que hemos tenido **---");
        for (Adoptante a : all_adoptantes) {
            System.out.println(a.getNombre() + " " + a.getApellidos());
        }
    }

    public static void historialAnimales() throws IOException {
        System.out.println("Hemos tenido en total " + all_animales.size() + " animales");
        System.out.println("---** Estos son todos los animales que hemos albergado **---");
        for (Animal a : all_animales) {
            System.out.println(a.getNombre() + " --> " + a.getEspecie() + " | " + a.getRaza());
        }
    }

    public static void historialAdopciones() throws IOException {
        System.out.println("¡Hemos logrado que " + all_adopciones.size() + " animales encontraran una nueva familia! Y sumando!!");
    }


    // MÉTODOS COMUNES

    /**
     * Muestra los elementos de una lista.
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
}
