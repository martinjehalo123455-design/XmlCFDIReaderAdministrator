import java.nio.file.Files;
import java.io.File;
import java.io.FileWriter;
import java.io.FileFilter;
import java.io.IOException;
import java.io.BufferedWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;




public class LeerXML {
    private static ArrayList<String> UUIDS_LIST = new ArrayList<>();
    private static File[] ARCHIVOSXML = null;

    private static String RUTA_DIR_ARCHIVOS_XML = "/Users/martin/IdeaProjects/ReadXML/XMLS/";
    private static String RUTA_DIR_PROVEEDORES = "/Users/martin/IdeaProjects/ReadXML/proveedores/";
    private static String RUTA_DIR_TXT = "/Users/martin/IdeaProjects/ReadXML/registros_txt/";
    private static String RUTA_NOMBRES_ARCHIVOS_XML_TXT = "/Users/martin/IdeaProjects/ReadXML/registros_txt/nombres_archivos_xml";
    private static String RUTA_RFCS_PROVEEDORES_TXT = "/Users/martin/IdeaProjects/ReadXML/registros_txt/rfcs_proveedores";

    private static final Set<String> NOMBRES_ARCHIVOS_XML_HASH = new HashSet<>();
    private static final Set<String> RFCS_PROVEEDORES_HASH = new HashSet<>();

    // Verifica que el proovedor exista (para crear carpeta).
    private static boolean proveedorExist(String RFCproveedor) {
        if (RFCS_PROVEEDORES_HASH.contains(RFCproveedor)) return true; return false;
    }

    // Verifica si el nombre del archivo existe (para saber si el archivo es nuevo).
    private static boolean isThisNewFile(File archivoXML){
        String nombreArchivoXml = archivoXML.getName();
        if (NOMBRES_ARCHIVOS_XML_HASH.contains(nombreArchivoXml)) return false; return true;
    }

    // Guarda el RFC de un proveedor en un arreglo global
    private static void createNewProveedorDirectory(String nombreProveedor) {
        try {
            nombreProveedor = nombreProveedor.replaceAll("[\\\\/:*?\"<>|]", "_");
            String nameDir = nombreProveedor.toUpperCase();
            File directorio = new File(RUTA_DIR_PROVEEDORES + nameDir);

            if (!directorio.exists()) {
                directorio.mkdirs();
                System.out.println("Se creó un nuevo directorio para proveedor " + nameDir);
            }
        } catch (Exception e){
            System.err.println("Error: " + e);
        }
    }

    // Busca, filtra y devuelve todos los archivos de tipo xml de la carpeta
    private static File[] getXmlFilesFromDirectory(){
        FileFilter filtro = (file) -> file.isFile() && file.getName().toLowerCase().endsWith(".xml");
        File directorio = new File(RUTA_DIR_ARCHIVOS_XML);

        if (!directorio.isDirectory()) {
            System.out.println("La ruta " + RUTA_DIR_ARCHIVOS_XML + " no coincide con un directorio.");
            return null;
        } else {
            return directorio.listFiles(filtro);
        }
    }

    // Crea un documento xml listo para leerse y lo devuelve.
    private static Document getLectorXmlDocument(File xmlFile) {
        try{
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

            // Bloquea DOCTYPE (los CFDI no lo usan).
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            DocumentBuilder builder = factory.newDocumentBuilder();

            // Evita el mensaje duplicado "[Fatal Error]".
            builder.setErrorHandler(null);

            // Parsear el archivo XML
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();
            return doc;
        } catch (Exception e) {
            System.out.println("No se pudo leer el XML: " + xmlFile.getName() + " -> " + e.getMessage());
            return null;
        }
    }

    // Arroja True si el directorio existe; si no, False.
    private static boolean pathExist(String ruta){
        // Se transforma RUTA_RFCS_TXT en un objeto Path (ruta)
        Path ruta_txt = Paths.get(ruta);

        // Verifica que la ruta del directorio exista.
        if (Files.exists(ruta_txt)) return true; return false;
    }

    // Carga los RFCs en un Hash.
    private static void loadRfcsProveedoresInHash(){
        // Intenta registrar todas las lineas del texto de RFC's en el Hash (Si se arranca por primera vez el programa)
        try {
            Path ruta_txt = Paths.get(RUTA_RFCS_PROVEEDORES_TXT);
            for (String linea : Files.readAllLines(ruta_txt)) {
                if (!linea.isBlank()) RFCS_PROVEEDORES_HASH.add(linea.trim());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Escribe el rfc del proveedor en un archivo de texto.
    private static void writeRfcProveedorInTxt(String rfc_parameter) {
        // add() devuelve false si ya existía
        if (RFCS_PROVEEDORES_HASH.add(rfc_parameter)) {
            try (FileWriter fileWriter = new FileWriter(RUTA_RFCS_PROVEEDORES_TXT, true);
                 BufferedWriter bw = new BufferedWriter(fileWriter)) {
                bw.write(rfc_parameter);
                bw.newLine();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // Devuelve el RFC del emisor del xml a partir de un cocumento xml dado.
    private static String getEmisorRfc(Document doc){
        NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
        if (emisorNodes.getLength() > 0) {
            Element emisor = (Element) emisorNodes.item(0);
            String RFCproveedor = emisor.getAttribute("Rfc");
            if (!RFCproveedor.isBlank()){
                System.out.println("RFC: " + RFCproveedor);
                return RFCproveedor;
            }
        }
        return null;
    }

    // Devuelve el String del nombre del proveedor sin caracteres raros.
    private static String getCleanProveedorName(String nombreProveedor) {
        if (nombreProveedor == null) return null;

        String nombreLimpio = nombreProveedor
                .replaceAll("[\\\\/:*?\"<>|]", "_")   // Caracteres no permitidos en carpetas -> _
                .replaceAll("\\s+", " ")              // Varios espacios o saltos de línea -> un espacio
                .trim()                               // Quita espacios al inicio y al final
                .replaceAll("[. ]+$", "")             // Quita puntos o espacios al final (Windows no los permite)
                .toUpperCase();

        if (nombreLimpio.isBlank()) return null;
        return nombreLimpio;
    }

    // Devuelve el Nombre del emisor del xml a partir de un cocumento xml dado.
    private static String getEmisorName(Document doc){
        NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
        if (emisorNodes.getLength() > 0) {
            Element emisor = (Element) emisorNodes.item(0);
            String nombreProveedor = emisor.getAttribute("Nombre");

            // Se limpia antes de devolverlo.
            String nombreProveedorLimpio = getCleanProveedorName(nombreProveedor);
            if (nombreProveedor != null ) {
                return nombreProveedorLimpio;
            }
        }
        return null;
    }

    private static String getNameXmlFile(File archivoXml){
        return archivoXml.getName();
    }

    private static String getNamePdfFile(File archivoXml){
        String nombreArchivoPdf = archivoXml.getName().replaceAll("(?i)\\.xml$", ".pdf");
        return nombreArchivoPdf;
    }

    private static void copyXmlToDirectory(String nombreProveedor, String nombreArchivoXml) {
        try {
            // 1. Definir rutas de origen y destino
            Path origenXml = Paths.get(RUTA_DIR_ARCHIVOS_XML + nombreArchivoXml);
            Path destinoXml = Paths.get(RUTA_DIR_PROVEEDORES + nombreProveedor + "/" +  nombreArchivoXml);

            // 2. Copiar el archivo, si existe no lo copia y lanza error.
            if (Files.exists(destinoXml)) {
                System.out.println("El archivo ya se encuentra dentro del directorio: " + nombreArchivoXml);
            } else if (!Files.exists(origenXml)) {
                System.out.println("No se encontró el archivo: " + nombreArchivoXml);
            } else {
                Files.copy(origenXml, destinoXml);
                System.out.println("Se copió el XML exitosamente: " + nombreArchivoXml);
            }
        } catch (IOException e) {
            System.err.println("Error al copiar: " + e.getMessage());
        }
    }

    private static void copyPdfToDirectory(String nombreProveedor, String nombreArchivoXml) {
        try {
            // 1. Se quita la extensión .xml y se remplaza por .pdf
            String nombreArchivoPdf = nombreArchivoXml.replaceAll("(?i)\\.xml$", ".pdf");   // factura.xml -> factura.pdf

            // 2. Definir rutas de origen y destino
            Path origenPdf = Paths.get(RUTA_DIR_ARCHIVOS_XML + nombreArchivoPdf);
            Path destinoPdf = Paths.get(RUTA_DIR_PROVEEDORES + nombreProveedor + "/" +  nombreArchivoPdf);

            if (Files.exists(destinoPdf)) {
                System.out.println("El archivo ya existe dentro del directorio: " + nombreArchivoPdf);
            }
            else if (!Files.exists(origenPdf)) {
                System.out.println("No se encontró el archivo: " + nombreArchivoPdf);
            } else {
                // 3. Copiar el archivo, si existe no lo copia y lanza error.
                Files.copy(origenPdf, destinoPdf);
                System.out.println("Se copió el PDF exitosamente: " + nombreArchivoPdf);
            }
        } catch (IOException e) {
            System.err.println("Error al copiar: " + e.getMessage());
        }
    }

    private static void createTxtFileNames(){
        String nombreArchivoTxt = "nombres_archivos_xml";
        try (FileWriter writer = new FileWriter(RUTA_DIR_TXT + nombreArchivoTxt)) {
            System.out.println("Archivo: " + nombreArchivoTxt +  " creado exitosamente.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void createTxtFileRFCs(){
        String nombreArchivoTxt = "rfcs_proveedores";
        try (FileWriter writer = new FileWriter(RUTA_DIR_TXT + nombreArchivoTxt)) {
            System.out.println("Archivo: " + nombreArchivoTxt +  " creado exitosamente.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        try {
            // VALIDACIÓN DE RUTAS Y CARPETAS
            // Se verifica que la ruta de la carpeta que contiene los XML exista o sea correcta.
            if (!pathExist(RUTA_DIR_ARCHIVOS_XML)) {
                System.out.print("No se encuentra el directorio: " + RUTA_DIR_ARCHIVOS_XML);
                return;
            }

            // Se verifica que las rutas de las carpetas de registros existan.
            if (!pathExist(RUTA_NOMBRES_ARCHIVOS_XML_TXT)) {
                System.out.println("No se encuentra el archivo: " + RUTA_DIR_ARCHIVOS_XML);
                createTxtFileNames();
            }

            // Se verifica que la ruta del archivo de texto de los registros de RFC sea correcta o que exista.
            if (!pathExist(RUTA_RFCS_PROVEEDORES_TXT)) {
                System.out.println("No se encuentra el directorio: " + RUTA_RFCS_PROVEEDORES_TXT);
                createTxtFileRFCs();
            }

            // VALIDACIÓN, ARRANCA EL PROGRAMA POR PRIMERA VEZ.
            // Carga todos los archivos XML de la carpeta RUTA_DIR_ARCHIVOS_XML en arreglo global ARCHIVOSXML.
            ARCHIVOSXML = getXmlFilesFromDirectory();
            if (ARCHIVOSXML == null) {
                System.out.println("Arreglo de registros de xml vacío. No hay XML en carpeta o la carpeta especificada no existe.");
                return;
            }

            // Carga todos los nombres de los archivos XML de la carpeta RUTA_DIR_ARCHIVOS_XML en el HASH global NOMBRES_ARCHIVOS_XML_HASH.
            if (NOMBRES_ARCHIVOS_XML_HASH == null){
                System.out.println("HASH de registros de nombres de archivos xml vacío. No hay registros de archivos.");
            }

            // Carga los XML del archivo de texto RUTA_RFCS_TXT en el Hash global RFCS_PROVEEDORES_HASH.
            loadRfcsProveedoresInHash();
            if (RFCS_PROVEEDORES_HASH == null) System.out.println("HASH de registros de RFCs vacío. No hay registros de RFC.");

            // COMIENZA PROCESO PRINCIPAL.
            // Hace el recorrido por cada archivo XML del arreglo global ARCHIVOSXML.
            for (File xml : ARCHIVOSXML) {
                String nombreArchivoXml = getNameXmlFile(xml);
                String nombreArchivoPdf = getNamePdfFile(xml);

                // Se lee el xml para obtener el RFC y el nombre del proveedor.
                Document doc = getLectorXmlDocument(xml);                           // Se obtiene el documento xml con la configuración listo para leerse.
                if (doc == null) continue;                                        // Si no se obtiene ningun archivo es porque el xml está roto, en este caso se indica que continue para que no rompa el proceso.

                String rfc_proveedor = getEmisorRfc(doc);                           // Se obtiene el RFC del proveedor en el xml para verificar si existe.
                if (rfc_proveedor == null) continue;     // Se indica que continue para que no rompa el proceso en caso de que no obtenga ningun RFC.

                String nombreProveedor = getEmisorName(doc);                    // Se obtiene el nombre del proveedor para crear su carpeta.
                if (nombreProveedor == null) continue;

                writeRfcProveedorInTxt(rfc_proveedor);                          // Se agrega el RFC del proveedor en los registros del archivo de texto.
                createNewProveedorDirectory(nombreProveedor);                   // Se crea la carpeta con nombre del proveedor.
                copyXmlToDirectory(nombreProveedor, nombreArchivoXml);          // Se copia el XML al directorio correspondiente.
                copyPdfToDirectory(nombreProveedor, nombreArchivoPdf);          // Se copia el PDF al directorio correspondiente.
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
