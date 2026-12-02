package Parsers;

import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

import java.io.*;
import java.util.List;
import java.util.Map;

/** Exporta documentos MongoDB a ficheros JSON y XML. */
public class JSON_XMLexporters {
    private static final String CARPETA = "exportaciones";

    /**
     * Pide el formato de exportación y guarda los documentos en la carpeta común.
     */
    public static void exportar(List<Document> documentos, String nombreFichero, String raiz, String elemento) throws IOException {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String ruta = CARPETA + File.separator + nombreFichero;

        int opcionFormato;
        if (documentos.isEmpty()) {
            System.out.println("No hay datos que exportar.");
            return;
        }
        System.out.println("Elige como quieres exportar los datos: \n" +
                "1- JSON \n" +
                "2- XML \n" +
                "3- Cancelar");
        opcionFormato = Integer.parseInt(br.readLine());

        switch (opcionFormato) {
            case 1:
                exportarJson(documentos, ruta + ".json");
                System.out.println("✓ Exportado a " + ruta + ".json");
                break;
            case 2:
                exportarXml(documentos, raiz, elemento, ruta + ".xml");
                System.out.println("✓ Exportado a " + ruta + ".xml");
                break;
            case 3:
                break;
            default:
                System.out.println("Introduce un nuemro entero del 1 al 4");
        }
    }

    /** Escribe los documentos en un fichero JSON legible. */
    public static void exportarJson(List<Document> documentos, String fichero) throws IOException {
        JsonWriterSettings ajustes = JsonWriterSettings.builder().outputMode(JsonMode.RELAXED).indent(true).build();

        try (PrintWriter pw = new PrintWriter(new FileWriter(fichero))) {
            pw.println("[");
            for (int i = 0; i < documentos.size(); i++) {
                pw.print(documentos.get(i).toJson(ajustes));
                if (i < documentos.size() - 1) {
                    pw.println(",");
                }
            }
            pw.println();
            pw.println("]");
            if (pw.checkError()) {
                throw new IOException("No se pudo completar la escritura del fichero JSON: " + fichero);
            }
        }
    }

    /** Escribe los documentos como elementos de una raíz XML. */
    public static void exportarXml(List<Document> documentos, String raiz, String elemento, String fichero)
            throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<").append(raiz).append(">\n");
        for (Document d : documentos) {
            escribirValor(sb, elemento, d, 1);
        }
        sb.append("</").append(raiz).append(">\n");

        try (PrintWriter pw = new PrintWriter(new FileWriter(fichero))) {
            pw.print(sb);
            if (pw.checkError()) {
                throw new IOException("No se pudo completar la escritura del fichero XML: " + fichero);
            }
        }
    }

    /**
     * Escribe una etiqueta XML y procesa de forma recursiva los documentos y las listas.
     */
    private static void escribirValor(StringBuilder sb, String etiqueta, Object valor, int nivel) {
        StringBuilder sangriaBuilder = new StringBuilder();
        for (int i = 0; i < nivel; i++) {
            sangriaBuilder.append("  ");
        }
        String sangria = sangriaBuilder.toString();

        if (valor instanceof Document) {
            sb.append(sangria).append("<").append(etiqueta).append(">\n");
            for (Map.Entry<String, Object> campo : ((Document) valor).entrySet()) {
                escribirValor(sb, campo.getKey(), campo.getValue(), nivel + 1);
            }
            sb.append(sangria).append("</").append(etiqueta).append(">\n");

        } else if (valor instanceof List) {
            sb.append(sangria).append("<").append(etiqueta).append(">\n");
            for (Object item : (List<?>) valor) {
                escribirValor(sb, "item", item, nivel + 1);
            }
            sb.append(sangria).append("</").append(etiqueta).append(">\n");

        } else {
            String texto = valor == null ? "" : escapar(valor.toString());
            sb.append(sangria).append("<").append(etiqueta).append(">")
                    .append(texto)
                    .append("</").append(etiqueta).append(">\n");
        }
    }

    /** Escapa los caracteres reservados de XML en un valor de texto. */
    private static String escapar(String texto) {
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
