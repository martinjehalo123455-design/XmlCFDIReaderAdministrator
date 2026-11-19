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
    private static File[] ARCHIVOSXML = null;
    private static ArrayList<String> rfcsProveedores = new ArrayList<>();
    private static ArrayList<String> UUIDS_LIST = new ArrayList<>();
    private static String RUTA_DIR_PROVEEDORES = "/Users/martin/IdeaProjects/ReadXML/Proveedores/";
    private static String RUTA_TXT = "/Users/martin/IdeaProjects/ReadXML/src/xmls";
    private static String RUTA_DIR_XMLS = "/Users/martin/IdeaProjects/ReadXML/src/";
    private static final Set<String> XMLS_REGISTRADOS = new HashSet<>();

    // Verifica que que el proovedor exista
    private static boolean proveedorExist(String RFCproveedor) {
        long cantidadRFCS = rfcsProveedores.size();
        for(int i=0; i<cantidadRFCS; i++){
            if (rfcsProveedores.contains(RFCproveedor)) {
                return true;
            }
        }
        return false;
    }

    // Guarda el RFC de un proveedor en un arreglo global
    private static void pushProveedor(String RFCproveedor) {
        if (RFCproveedor == null || RFCproveedor == "") {
            System.out.println("RFC de proveedor vacío, agrega el RFC para poder agregarlo");
            return;
        }

        try {
            rfcsProveedores.add(RFCproveedor);
        } catch (Exception e) {
            System.out.println("Hubo un error al agregar proveedor, intentelo de nuevo");
        }
    }

    // Crea un directorio nuevo con el nombre del proveedor en mayusculas
    private static void createDirectory(String nameDir) {
        nameDir.toUpperCase();
        File directorio = new File(RUTA_DIR_PROVEEDORES + nameDir);
        System.out.println("Se creó un nuevo directorio para proveedor " + nameDir);
        directorio.mkdirs();
    }

    // Recupera todos los archivos de tipo xml de la carpeta
    private static File[] filtrarArchivosXml(){
        FileFilter filtro = (file) -> file.getName().toLowerCase().endsWith(".xml");
        File directorio = new File(RUTA_DIR_XMLS);
        if (directorio.isDirectory()) {
            File[] xmls = directorio.listFiles(filtro);
            return xmls;
        }else{
            return null;
        }
    }

    // Guarda los archivos XML del directorio en una variable global
    private static void cargarXML (String ruta) {
        File[] archivosFiltrados = filtrarArchivosXml();

        if (archivosFiltrados != null) {
            ARCHIVOSXML = archivosFiltrados;
            System.out.println("Archivos XML cargados correctamente:");
            for (File archivo : ARCHIVOSXML) {
                if (XMLS_REGISTRADOS.add(archivo.getName())) {   // add() devuelve false si ya existía
                    escribirXmlTxt(archivo.getName());
                    System.out.println("* Nuevo: " + archivo.getName());
                }
            }
        }else {
            System.out.println("No se encontraron XML's nuevos");
        }
    }

    private static void cargarRegistrados() {
        Path ruta = Paths.get(RUTA_TXT);
        if (!Files.exists(ruta)) return;
        try {
            for (String linea : Files.readAllLines(ruta)) {
                if (!linea.isBlank()) XMLS_REGISTRADOS.add(linea.trim());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Escribe el nombre del documento xml en el documento de texto
    private static void escribirXmlTxt(String nombreArchivoXML){
        try (FileWriter fileWriter = new FileWriter(RUTA_TXT, true);
            BufferedWriter bw = new BufferedWriter(fileWriter)) {
            bw.write(nombreArchivoXML);
            bw.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        // Primero carga los nombres del xml en el Hash set
        cargarRegistrados();

        // Carga los XML en
        cargarXML("/Users/martin/IdeaProjects/ReadXML/src/");

//        try {
//            // 1. Crear el factory y el builder
//            File xmlFile = new File("/Users/martin/IdeaProjects/ReadXML/Proveedores/FA26-1477011.xml");
//
//            // Importante: manejar namespaces del SAT (cfdi, tfd, etc.)
//            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
//            factory.setNamespaceAware(true);
//
//            // 2. Parsear el archivo XML
//            DocumentBuilder builder = factory.newDocumentBuilder();
//            Document doc = builder.parse(xmlFile);
//            doc.getDocumentElement().normalize();
//
//            // 3. Obtener el UUID (Timbre Fiscal Digital)
//            NodeList tfdNodes = doc.getElementsByTagName("tfd:TimbreFiscalDigital");
//            if (tfdNodes.getLength() > 0) {
//                Element tfd = (Element) tfdNodes.item(0);
//                String uuid = tfd.getAttribute("UUID");
//                System.out.println("UUID: " + uuid);
//            }
//
//            // 4. obtener datos del Emisor y Receptor
//            NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
//            if (emisorNodes.getLength() > 0) {
//                Element emisor = (Element) emisorNodes.item(0);
//                String rfcEmisor = emisor.getAttribute("Rfc");
//                if (!proveedorExist(rfcEmisor)){
//                    System.out.println("Nuevo proveedor: " + rfcEmisor);
//                    String nombreProveedor = emisor.getAttribute("Nombre");
//                    pushProveedor(rfcEmisor);
//                    createDirectory(nombreProveedor);
//                    System.out.println("Proveedor guardado exitosamente");
//                }
//                System.out.println("RFC Emisor: " + rfcsProveedores.getLast());
//            }
//
//            // Nota: Dependiendo del formato, los namespaces pueden requerir manejo específico.
//            // o uso de XPath para buscar atributos como "RFC" dentro de elementos namespace-qualified.
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
    }
}
