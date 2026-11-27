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
    private static ArrayList<String> UUIDS_LIST = new ArrayList<>();
    private static File[] ARCHIVOSXML = null;

    private static String RUTA_DIR_ARCHIVOS_XML = "/Users/martin/IdeaProjects/ReadXML/XMLS/";
    private static String RUTA_DIR_PROVEEDORES = "/Users/martin/IdeaProjects/ReadXML/proveedores/";
    private static String RUTA_NOMBRES_ARCHIVOS_XML_TXT = "/Users/martin/IdeaProjects/ReadXML/registros_txt/nombres_archivos_xml";
    private static String RUTA_RFCS_PROVEEDORES_TXT = "/Users/martin/IdeaProjects/ReadXML/registros_txt/rfcs_proveedores";

    private static final Set<String> NOMBRES_ARCHIVOS_XML_HASH = new HashSet<>();
    private static final Set<String> RFCS_PROVEEDORES_HASH = new HashSet<>();

    // Verifica que el proovedor exista (para crear carpeta).
    private static boolean proveedorExist(String RFCproveedor) {
        if (RFCS_PROVEEDORES_HASH.contains(RFCproveedor)) return true; return false;
    }

    // Verifica si el nombre del archivo existe (para saber si el archivo es nuevo).
    private static boolean isThisNewFile(String nombreArchivoXML){
        if (!NOMBRES_ARCHIVOS_XML_HASH.contains(nombreArchivoXML)) return true; return false;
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

    // Arroja True si el directorio existe, de lo contrario arroja False.
    private static boolean dirExist(String ruta){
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
            System.out.println("RFCs de proveedores registrados en texto:");
            for (String linea : Files.readAllLines(ruta_txt)) {
                if (!linea.isBlank()) RFCS_PROVEEDORES_HASH.add(linea.trim());
                System.out.println("    * " + linea);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Carga los Nombres de los archivos XML del archivo de texto en el Hash.
    private static void loadFileXmlNamesInHash(){
        // Intenta registrar todas las lineas del texto de RFC's en el Hash (Si se arranca por primera vez el programa)
        try {
            Path ruta_txt_nombres_archivos_xml = Paths.get(RUTA_NOMBRES_ARCHIVOS_XML_TXT);
            System.out.println("Nombres de archivos registrados en Texto:");
            for (String linea : Files.readAllLines(ruta_txt_nombres_archivos_xml)) {
                if (!linea.isBlank()) NOMBRES_ARCHIVOS_XML_HASH.add(linea.trim());
                System.out.println("    * " + linea);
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
                System.out.println("* Nuevo proveedor RFC: " + rfc_parameter);
                System.out.println(RFCS_PROVEEDORES_HASH);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // Guarda los archivos XML del directorio en el archivo de texto.
    private static void writeXmlFileNameInTxt () {
        // Escribe el nombre de cada archivo xml de la ruta dentro del archivo de texto.
        if (ARCHIVOSXML != null) {
            for (File archivo : ARCHIVOSXML) {
                // add() devuelve false si ya existía.
                if (NOMBRES_ARCHIVOS_XML_HASH.add(archivo.getName())) {
                    try (FileWriter fileWriter = new FileWriter(RUTA_NOMBRES_ARCHIVOS_XML_TXT, true);
                         BufferedWriter bw = new BufferedWriter(fileWriter)) {
                        bw.write(archivo.getName());
                        bw.newLine();
                        System.out.println("* Nuevo archivo encontrado: " + archivo.getName());
                        System.out.println(NOMBRES_ARCHIVOS_XML_HASH);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    // Devuelve el RFC del emisor del xml a partir de un cocumento xml dado.
    private static String getEmisorRfc(Document doc){
        NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
        if (emisorNodes.getLength() > 0) {
            Element emisor = (Element) emisorNodes.item(0);
            String RFCproveedor = emisor.getAttribute("Rfc");
            return RFCproveedor;
        }
        return null;
    }

    // Devuelve el Nombre del emisor del xml a partir de un cocumento xml dado.
    private static String getEmisorName(Document doc){
        NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
        if (emisorNodes.getLength() > 0) {
            Element emisor = (Element) emisorNodes.item(0);
            String nombreProveedor = emisor.getAttribute("Nombre");
            return nombreProveedor;
        }
        return null;
    }

    // Crea un documento xml listo para leerse y lo devuelve.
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
    private static void copyToDirectory(String nombreProveedor, String nombreArchivo) {
        // 1. Definir rutas de origen y destino
        Path origen = Paths.get(RUTA_DIR_ARCHIVOS_XML + nombreArchivo);
        Path destino = Paths.get(RUTA_DIR_PROVEEDORES + nombreProveedor + "/" +  nombreArchivo);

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
                return;
            }

            if (dirExist(RUTA_NOMBRES_ARCHIVOS_XML_TXT)) {
                // Carga todos los archivos XML de la carpeta RUTA_DIR_ARCHIVOS_XML en arreglo global ARCHIVOSXML.
                loadFileXmlNamesInHash();
            } else {
                System.out.print("No se encuentra el directorio: " + RUTA_DIR_ARCHIVOS_XML);
                return;
            }

            if (dirExist(RUTA_RFCS_PROVEEDORES_TXT)) {
                // Carga los XML del archivo de texto RUTA_RFCS_TXT en el Hash global RFCS_PROVEEDORES_HASH.
                loadRfcsProveedoresInHash();
            } else {
                System.out.print("No se encuentra el directorio: " + RUTA_RFCS_PROVEEDORES_TXT);
                return;
            }

            // Hace el recorrido por cada archivo XML del arreglo global ARCHIVOSXML.
            for (File xml : ARCHIVOSXML) {
                // Se obtiene el nombre del archivo.
                String nombreArchivoXml = xml.getName();

                if (isThisNewFile(nombreArchivoXml)){
                    writeXmlFileNameInTxt();    // Escribe el nombre del archivo XML en el archivo de texto RUTA_RFCS_TXT.
                    loadFileXmlNamesInHash();   // Carga en el Hash los nombres de los archivos xml que están en el archivo de texto.

                    Document doc = getLectorXmlDocument(xml);   // Se obtiene el documento xml con la configuración listo para leerse.
                    if (doc == null) continue;                  // Si no se obtiene ningun archivo es porque el xml está roto, en este caso se indica que continue para que no rompa el proceso.

                    String rfc_proveedor = getEmisorRfc(doc);                        // Se obtiene el RFC del proveedor en el xml para verificar si existe.
                    if (rfc_proveedor == null || rfc_proveedor.isBlank()) continue;  // Se indica que continue para que no rompa el proceso en caso de que no obtenga ningun RFC.

                    // Se verifica si existe el RFC del proveedor que viene en el xml.
                    if (proveedorExist(rfc_proveedor)) {
                        String nombreProveedor = getEmisorName(doc);    // Se obtiene el nombre del proveedor para crear su carpeta.
                        copyToDirectory(nombreProveedor, nombreArchivoXml);
                    } else {
                        writeRfcProveedorInTxt(rfc_proveedor);          // Se agrega el RFC del proveedor en los registros del archivo de texto.
                        loadRfcsProveedoresInHash();                    // Carga los XML del archivo de texto RUTA_RFCS_TXT en el Hash global RFCS_PROVEEDORES_HASH.
                        String nombreProveedor = getEmisorName(doc);    // Se obtiene el nombre del proveedor para crear su carpeta.
                        createNewProveedorDirectory(nombreProveedor);   // Se crea la carpeta con nombre del proveedor.
                        copyToDirectory(nombreProveedor, nombreArchivoXml);              // Se copia al directorio correspondiente.

                        // Finalmente imprime el RFC y Nombre del emisor del xml (Proveedor).
                        System.out.println("* NUEVO PROVEEDOR REGISTRADO EN CARPETA:");
                        System.out.println("    * RFC: " + rfc_proveedor);
                        System.out.println("    * Nombre: " + nombreProveedor);
                    }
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
