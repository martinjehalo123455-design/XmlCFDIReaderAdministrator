import java.io.File;
import java.util.ArrayList;
import java.util.concurrent.ExecutionException;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class LeerXML {
    private static ArrayList<String> rfcsProveedores = new ArrayList<>();

    private static boolean getProveedor(String RFCproveedor) {
        long cantidadRFCS = rfcsProveedores.size();
        for(int i=0; i<cantidadRFCS; i++){
            if (rfcsProveedores.contains(RFCproveedor)) {
                return true;
            }
        }
        return false;
    }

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

    private static void addDirectory(String nameDir){
        File directorio = new File("/Users/martin/IdeaProjects/ReadXML/Proveedores/" + nameDir);

        // Verificar si ya existe antes de crear
        if (!directorio.exists()) {
            // mkdir() crea solo el último directorio
            // mkdirs() crea todos los directorios padres inexistentes
            if (directorio.mkdirs()) {
                System.out.println("Se creó un nuevo directorio para proveedor " + nameDir);
            } else {
                System.out.println("Error al crear el directorio.");
            }
        } else {
            System.out.println("El directorio ya existe.");
        }
    }

    private static void listarArchivos (String ruta) {
        File directorio = new File(ruta);
        if (directorio.isDirectory()) {
            File[] archivos = directorio.listFiles();
            if (archivos != null) {
                System.out.println("ARCHIVOS:");
                for (File archivo : archivos) {
                    System.out.println("* " + archivo.getName());
                }
            }
        }
    }

    public static void main(String[] args) {
        listarArchivos("/Users/martin/IdeaProjects/ReadXML/src/");

        try {
            // 1. Crear el factory y el builder
            File xmlFile = new File("/Users/martin/IdeaProjects/ReadXML/src/FA26-1477011.xml");

            // Importante: manejar namespaces del SAT (cfdi, tfd, etc.)
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);

            // 2. Parsear el archivo XML
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            // 3. Obtener el UUID (Timbre Fiscal Digital)
            NodeList tfdNodes = doc.getElementsByTagName("tfd:TimbreFiscalDigital");
            if (tfdNodes.getLength() > 0) {
                Element tfd = (Element) tfdNodes.item(0);
                String uuid = tfd.getAttribute("UUID");
                System.out.println("UUID: " + uuid);
            }

            // 4. obtener datos del Emisor y Receptor
            NodeList emisorNodes = doc.getElementsByTagName("cfdi:Emisor");
            if (emisorNodes.getLength() > 0) {
                Element emisor = (Element) emisorNodes.item(0);
                String rfcEmisor = emisor.getAttribute("Rfc");
                if (!getProveedor(rfcEmisor)){
                    System.out.println("Nuevo proveedor: " + rfcEmisor);
                    String nombreProveedor = emisor.getAttribute("Nombre");
                    pushProveedor(rfcEmisor);
                    addDirectory(nombreProveedor);
                    System.out.println("Proveedor guardado exitosamente");
                }
                System.out.println("RFC Emisor: " + rfcsProveedores.getLast());
            }

            // Nota: Dependiendo del formato, los namespaces pueden requerir manejo específico.
            // o uso de XPath para buscar atributos como "RFC" dentro de elementos namespace-qualified.
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
