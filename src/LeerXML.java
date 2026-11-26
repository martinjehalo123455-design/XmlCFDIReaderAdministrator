import java.nio.file.Files;
import java.io.File;
import java.io.FileWriter;
import java.io.FileFilter;
import java.io.IOException;
import java.io.BufferedWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class LeerXML {
    private static File[] ARCHIVOSXML = null;
    private static ArrayList<String> UUIDS_LIST = new ArrayList<>();
    private static String RUTA_DIR_PROVEEDORES = "/Users/martin/IdeaProjects/ReadXML/Proveedores/";
    private static String RUTA_NOMBRES_ARCHIVOS_XML_TXT = "/Users/martin/IdeaProjects/ReadXML/src/nombres_archivos_xml";
    private static String RUTA_RFCS_TXT = "/Users/martin/IdeaProjects/ReadXML/src/rfcs_proveedores";
    private static String RUTA_DIR_ARCHIVOS_XML = "/Users/martin/IdeaProjects/ReadXML/src/";
    private static final Set<String> NOMBRES_ARCHIVOS_XML_HASH = new HashSet<>();
    private static final Set<String> RFCS_PROVEEDORES_HASH = new HashSet<>();

    // Verifica que el proovedor exista (para crear carpeta)
    private static boolean proveedorExist(String RFCproveedor) {
        if (RFCS_PROVEEDORES_HASH.contains(RFCproveedor)) return true; return false;
    }

    // Guarda el RFC de un proveedor en un arreglo global
    private static void createNewProveedorDirectory(String nombreProveedor) {
        nombreProveedor = nombreProveedor.replaceAll("[\\\\/:*?\"<>|]", "_");
        String nameDir = nombreProveedor.toUpperCase();
        File directorio = new File(RUTA_DIR_PROVEEDORES + nameDir);

        if (directorio.exists()) {
            System.out.println("El directorio ya existe: " + nameDir);
        } else if (directorio.mkdirs()) {
            System.out.println("Se creó un nuevo directorio para proveedor " + nameDir);
        } else {
            System.out.println("No se pudo crear el directorio: " + nameDir);
        }
    }

    // Busca, filtra y devuelve todos los archivos de tipo xml de la carpeta
    private static File[] getXmlFilesFromDirectory(){
        FileFilter filtro = (file) -> file.getName().toLowerCase().endsWith(".xml");
        File directorio = new File(RUTA_DIR_ARCHIVOS_XML);

        if (!directorio.isDirectory()) {
            System.out.println("La ruta " + RUTA_DIR_ARCHIVOS_XML + " no coincide con un directorio.");
            return null;
        } else {
            return directorio.listFiles(filtro);
        }
    }

    private static boolean dirExist(String ruta){
        // Se transforma RUTA_RFCS_TXT en un objeto Path (ruta)
        Path ruta_txt = Paths.get(ruta);

        // Verifica que la ruta del directorio exista.
        if (!Files.exists(ruta_txt)) return false; return true;
    }

    private static void loadRfcsProveedoresInHash(){
        // Intenta registrar todas las lineas del texto de RFC's en el Hash (Si se arranca por primera vez el programa)
        try {
            Path ruta_txt = Paths.get(RUTA_RFCS_TXT);
            for (String linea : Files.readAllLines(ruta_txt)) {
                if (!linea.isBlank()) RFCS_PROVEEDORES_HASH.add(linea.trim());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void writeRfcProveedorInTxt(String rfc_parameter) {
        // Intenta escribir el RFC dentro del documento de texto
        // add() devuelve false si ya existía
        if (RFCS_PROVEEDORES_HASH.add(rfc_parameter)) {
            try (FileWriter fileWriter = new FileWriter(RUTA_RFCS_TXT, true);
                 BufferedWriter bw = new BufferedWriter(fileWriter)) {
                bw.write(rfc_parameter);
                bw.newLine();
                System.out.println("* Nuevo proveedor RFC: " + rfc_parameter);
                System.out.println(RFCS_PROVEEDORES_HASH);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // Guarda los archivos XML del directorio en el archivo de texto
    private static void writeXmlFileNamesInTxt () {
        // Se transforma RUTA_RFCS_TXT en un objeto Path (ruta)
        Path ruta_txt = Paths.get(RUTA_NOMBRES_ARCHIVOS_XML_TXT);

        // Verifica que la ruta del directorio exista
        if (!Files.exists(ruta_txt)) {
            System.out.println("No se encontró la ruta especificada: " + RUTA_RFCS_TXT);
            return;
        }

        // Intenta registrar todas las lineas del texto en el Hash (Si se arranca por primera vez el programa)
        try {
            for (String linea : Files.readAllLines(ruta_txt)) {
                if (!linea.isBlank()) NOMBRES_ARCHIVOS_XML_HASH.add(linea.trim());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Escribe el nombre de cada archivo xml de la ruta dentro del archivo de texto
        if (ARCHIVOSXML != null) {
            for (File archivo : ARCHIVOSXML) {
                if (NOMBRES_ARCHIVOS_XML_HASH.add(archivo.getName())) {   // add() devuelve false si ya existía
                    try (FileWriter fileWriter = new FileWriter(RUTA_NOMBRES_ARCHIVOS_XML_TXT, true);
                         BufferedWriter bw = new BufferedWriter(fileWriter)) {
                        bw.write(archivo.getName());
                        bw.newLine();
                        System.out.println("* Nuevo: " + archivo.getName());
                        System.out.println(NOMBRES_ARCHIVOS_XML_HASH);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private static String getEmisorRfc(Document doc){
        NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
        if (emisorNodes.getLength() > 0) {
            Element emisor = (Element) emisorNodes.item(0);
            String RFCproveedor = emisor.getAttribute("Rfc");
            return RFCproveedor;
        }
        return null;
    }

    private static String getEmisorName(Document doc){
        NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
        if (emisorNodes.getLength() > 0) {
            Element emisor = (Element) emisorNodes.item(0);
            String nombreProveedor = emisor.getAttribute("Nombre");
            return nombreProveedor;
        }
        return null;
    }

    private static Document getLectorXmlDocument(File xmlFile) {
        try{
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            factory.setNamespaceAware(true);

            // 2. Parsear el archivo XML
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            return doc;
        } catch (Exception e) {
            System.out.println("No se pudo leer el XML: " + xmlFile.getName() + " -> " + e.getMessage());
            return null;
        }
    }

    // Incompleto: FALTA CONFIGURAR BIEN.
    private static void copyToDirectory(String nombreArchivo) {
        // 1. Definir rutas de origen y destino
        Path origen = Paths.get(RUTA_DIR_ARCHIVOS_XML + nombreArchivo);
        Path destino = Paths.get(RUTA_DIR_PROVEEDORES + nombreArchivo);

        try {
            // 2. Copiar el archivo, sobrescribiendo si existe.
            Files.copy(origen, destino);
            System.out.println("Archivo copiado exitosamente en " + destino);
        } catch (IOException e) {
            System.err.println("Error al copiar: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        try {
            if (dirExist(RUTA_DIR_ARCHIVOS_XML)) {
                // Carga todos los archivos XML de la carpeta RUTA_DIR_ARCHIVOS_XML en arreglo global ARCHIVOSXML.
                ARCHIVOSXML = getXmlFilesFromDirectory();
            } else {
                System.out.print("No se encuentra el directorio: " + RUTA_DIR_ARCHIVOS_XML);
            }

            if (dirExist(RUTA_RFCS_TXT)){
                // Carga los XML del archivo de texto RUTA_RFCS_TXT en el Hash global RFCS_PROVEEDORES_HASH.
                loadRfcsProveedoresInHash();

                // Escribe los nombres de cada archivo XML en el archivo de texto RUTA_RFCS_TXT y los carga en el Hash global NOMBRES_ARCHIVOS_XML_HASH.
                writeXmlFileNamesInTxt();
            } else {
                System.out.print("No se encuentra el directorio: " + RUTA_RFCS_TXT);
            }

            // Hace el recorrido por cada archivo XML del arreglo global ARCHIVOSXML.
            for (File xml : ARCHIVOSXML) {
                // Se obtiene el documento xml con la configuración listo para leerse.
                Document doc = getLectorXmlDocument(xml);

                // Se obtiene el nombre del archivo.
                String nombreArchivoXml = xml.getName();

                // Si no se obtiene ningun archivo es porque el xml está roto, en este caso se indica que continue para que no rompa el proceso.
                if (doc == null) continue;

                // Se obtiene el RFC del proveedor en el xml para verificar si existe.
                String rfc_proveedor = getEmisorRfc(doc);

                // Se indica que continue para que no rompa el proceso en caso de que no obtenga ningun RFC.
                if (rfc_proveedor == null || rfc_proveedor.isBlank()) continue;

                // Se verifica si existe el RFC del proveedor que viene en el xml.
                if (proveedorExist(rfc_proveedor)) {
                    copyToDirectory(xml.getName());
                } else {
                    // Se agrega el RFC del proveedor en los registros del archivo de texto.
                    writeRfcProveedorInTxt(rfc_proveedor);

                    // Se obtiene el nombre del proveedor para crear su carpeta.
                    String nombreProveedor = getEmisorName(doc);

                    // Se crea la carpeta con nombre del proveedor.
                    createNewProveedorDirectory(nombreProveedor);

                    // Imprime el RFC y Nombre del emisor del xml (Proveedor).
                    System.out.println("* NUEVO PROVEEDOR REGISTRADO EN CARPETA:");
                    System.out.println("    * RFC: " + rfc_proveedor);
                    System.out.println("    * Nombre: " + nombreProveedor);
                }
            }

            // 3. Obtener el UUID (Timbre Fiscal Digital)
//            NodeList tfdNodes = doc.getElementsByTagName("tfd:TimbreFiscalDigital");
//            if (tfdNodes.getLength() > 0) {
//                Element tfd = (Element) tfdNodes.item(0);
//                String uuid = tfd.getAttribute("UUID");
//                System.out.println("UUID: " + uuid);
//            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
