import java.io.File;

public class archivoXMLActual {
    public File xmlArchivo = null;
    public String nombreDelArchivoXML = null;
    public String rfcProveedor = null;
    public String nombreProveedor = null;

    public void saveInfo(File xml, String rfc, String nameProv) {
        xmlArchivo = xml;
        nombreDelArchivoXML = xml.getName();
        rfcProveedor = rfc;
        nombreProveedor = nameProv;
    }
}
