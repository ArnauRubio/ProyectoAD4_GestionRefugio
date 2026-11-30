package Tests;

import Parsers.JSON_XMLexporters;
import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;
import org.bson.Document;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JSON_XMLexportersTest extends TestCase {
    private Path carpetaTemporal;

    public JSON_XMLexportersTest(String nombre) {
        super(nombre);
    }

    public static Test suite() {
        return new TestSuite(JSON_XMLexportersTest.class);
    }

    @Override
    protected void setUp() throws Exception {
        carpetaTemporal = Files.createTempDirectory("exportadores-test");
    }

    @Override
    protected void tearDown() throws Exception {
        Files.deleteIfExists(carpetaTemporal.resolve("datos.json"));
        Files.deleteIfExists(carpetaTemporal.resolve("datos.xml"));
        Files.deleteIfExists(carpetaTemporal);
    }

    public void testExportarJsonIncluyeTodosLosDocumentos() throws Exception {
        List<Document> documentos = new ArrayList<>();
        documentos.add(new Document("_id", 1).append("nombre", "Luna"));
        documentos.add(new Document("_id", 2).append("nombre", "Sol"));
        Path fichero = carpetaTemporal.resolve("datos.json");

        JSON_XMLexporters.exportarJson(documentos, fichero.toString());

        String contenido = new String(Files.readAllBytes(fichero), StandardCharsets.UTF_8);
        assertTrue(contenido.startsWith("["));
        assertTrue(contenido.contains("\"nombre\""));
        assertTrue(contenido.contains("Luna"));
        assertTrue(contenido.contains("Sol"));
        assertTrue(contenido.trim().endsWith("]"));
    }

    public void testExportarXmlEscapaCaracteresEspeciales() throws Exception {
        List<Document> documentos = new ArrayList<>();
        documentos.add(new Document("nombre", "Luna & <Sol>"));
        Path fichero = carpetaTemporal.resolve("datos.xml");

        JSON_XMLexporters.exportarXml(documentos, "baseDatos", "animal", fichero.toString());

        String contenido = new String(Files.readAllBytes(fichero), StandardCharsets.UTF_8);
        assertTrue(contenido.startsWith("<?xml version=\"1.0\""));
        assertTrue(contenido.contains("<baseDatos>"));
        assertTrue(contenido.contains("<animal>"));
        assertTrue(contenido.contains("Luna &amp; &lt;Sol&gt;"));
        assertTrue(contenido.contains("</baseDatos>"));
    }

    public void testExportarColeccionVaciaGeneraUnArrayJsonVacio() throws Exception {
        Path fichero = carpetaTemporal.resolve("datos.json");

        JSON_XMLexporters.exportarJson(new ArrayList<Document>(), fichero.toString());

        String contenido = new String(Files.readAllBytes(fichero), StandardCharsets.UTF_8);
        assertEquals("[" + System.lineSeparator() + System.lineSeparator() + "]" + System.lineSeparator(),
                contenido);
    }
    //mvn -Dtest=Tests.JSON_XMLexportersTest test
}
