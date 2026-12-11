import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;




// Ventana para elegir las carpetas, iniciar/detener la vigilancia y ver las facturas procesadas.
public class VentanaLeerXML extends JFrame {
    private static final String[] COLUMNAS = {"Hora", "Archivo", "RFC", "Proveedor", "XML", "PDF"};
    private static final int COLUMNA_ESTADO_XML = 4;
    private static final int COLUMNA_ESTADO_PDF = 5;
    private static final Set<String> ESTADOS_CON_ERROR = Set.of("No se pudo leer", "Sin RFC de emisor", "Sin nombre de emisor", "Error al copiar");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Guarda las carpetas elegidas para que se recuerden la próxima vez que se abra la ventana.
    private static final Preferences PREFERENCIAS = Preferences.userRoot().node("ReadXML");
    private static final String PREF_CARPETA_XML = "carpetaXml";
    private static final String PREF_CARPETA_PROVEEDORES = "carpetaProveedores";

    private final JTextField campoCarpetaXml = new JTextField(35);
    private final JTextField campoCarpetaProveedores = new JTextField(35);
    private final JButton botonElegirXml = new JButton("Elegir...");
    private final JButton botonElegirProveedores = new JButton("Elegir...");
    private final JButton botonIniciar = new JButton("Iniciar vigilancia");
    private final JButton botonDetener = new JButton("Detener");
    private final JLabel etiquetaEstado = new JLabel("Detenido");

    private final DefaultTableModel modeloTabla = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) { return false; }
    };
    // Fila de la tabla de cada archivo, para actualizarla si el XML se vuelve a procesar (por ejemplo, cuando llega su PDF).
    private final Map<String, Integer> filaPorArchivo = new HashMap<>();

    // Hilo que ejecuta LeerXML.processAndWatch(). Es null cuando no se está vigilando.
    private Thread hiloVigilancia;

    public VentanaLeerXML() {
        super("Lector de CFDI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        campoCarpetaXml.setEditable(false);
        campoCarpetaProveedores.setEditable(false);
        campoCarpetaXml.setText(PREFERENCIAS.get(PREF_CARPETA_XML, LeerXML.getRutaDirArchivosXml()));
        campoCarpetaProveedores.setText(PREFERENCIAS.get(PREF_CARPETA_PROVEEDORES, LeerXML.getRutaDirProveedores()));

        botonElegirXml.addActionListener(e -> chooseDirectory(campoCarpetaXml, "Carpeta de XML"));
        botonElegirProveedores.addActionListener(e -> chooseDirectory(campoCarpetaProveedores, "Carpeta de proveedores"));
        botonIniciar.addActionListener(e -> startWatching());
        botonDetener.addActionListener(e -> stopWatching());
        botonDetener.setEnabled(false);

        JTable tabla = new JTable(modeloTabla);
        tabla.setAutoCreateRowSorter(true);
        tabla.getColumnModel().getColumn(COLUMNA_ESTADO_XML).setCellRenderer(new EstadoRenderer());
        tabla.getColumnModel().getColumn(COLUMNA_ESTADO_PDF).setCellRenderer(new EstadoRenderer());

        JPanel panelEstado = new JPanel(new BorderLayout());
        panelEstado.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
        panelEstado.add(etiquetaEstado, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(createDirectoriesPanel(), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(panelEstado, BorderLayout.SOUTH);

        // Cada XML procesado llega desde el hilo de vigilancia; la tabla solo se puede tocar desde el hilo de Swing.
        LeerXML.setResultadoListener(resultado -> SwingUtilities.invokeLater(() -> addResultToTable(resultado)));

        setSize(900, 500);
        setLocationRelativeTo(null);
    }

    // Arma el panel de arriba: las dos carpetas con su botón "Elegir..." y los botones Iniciar/Detener.
    private JPanel createDirectoriesPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridy = 0;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Carpeta de XML:"), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campoCarpetaXml, c);
        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        panel.add(botonElegirXml, c);

        c.gridy = 1;
        c.gridx = 0;
        panel.add(new JLabel("Carpeta de proveedores:"), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campoCarpetaProveedores, c);
        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        panel.add(botonElegirProveedores, c);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panelBotones.add(botonIniciar);
        panelBotones.add(botonDetener);
        c.gridy = 2;
        c.gridx = 1;
        panel.add(panelBotones, c);

        return panel;
    }

    // Abre un diálogo para elegir una carpeta y la pone en el campo indicado.
    private void chooseDirectory(JTextField campo, String titulo) {
        JFileChooser selector = new JFileChooser(campo.getText());
        selector.setDialogTitle(titulo);
        selector.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            campo.setText(selector.getSelectedFile().getAbsolutePath());
        }
    }

    // Aplica las carpetas elegidas y arranca LeerXML.processAndWatch() en otro hilo para que la ventana no se congele.
    private void startWatching() {
        String carpetaXml = campoCarpetaXml.getText();
        String carpetaProveedores = campoCarpetaProveedores.getText();
        if (!new File(carpetaProveedores).isDirectory()) {
            etiquetaEstado.setText("No se encuentra la carpeta de proveedores: " + carpetaProveedores);
            return;
        }

        PREFERENCIAS.put(PREF_CARPETA_XML, carpetaXml);
        PREFERENCIAS.put(PREF_CARPETA_PROVEEDORES, carpetaProveedores);
        LeerXML.setRutaDirArchivosXml(carpetaXml);
        LeerXML.setRutaDirProveedores(carpetaProveedores);

        // Se limpia la tabla porque al iniciar se vuelven a revisar todos los XML de la carpeta.
        modeloTabla.setRowCount(0);
        filaPorArchivo.clear();

        setWatchingControls(true);
        etiquetaEstado.setText("Vigilando: " + carpetaXml);

        hiloVigilancia = new Thread(() -> {
            String estadoFinal;
            try {
                LeerXML.processAndWatch();
                estadoFinal = "La carpeta ya no es accesible: " + carpetaXml;   // processAndWatch solo termina sola si la carpeta desaparece.
            } catch (InterruptedException e) {
                estadoFinal = "Detenido";
            } catch (IllegalStateException e) {
                estadoFinal = e.getMessage();
            } catch (Exception e) {
                e.printStackTrace();
                estadoFinal = "Error: " + e.getMessage();
            }
            String mensaje = estadoFinal;
            SwingUtilities.invokeLater(() -> {
                hiloVigilancia = null;
                setWatchingControls(false);
                etiquetaEstado.setText(mensaje);
            });
        }, "vigilancia-xml");
        hiloVigilancia.start();
    }

    // Pide detener la vigilancia. El hilo termina en cuanto ve la interrupción y entonces se reactivan los controles.
    private void stopWatching() {
        if (hiloVigilancia == null) return;
        botonDetener.setEnabled(false);
        etiquetaEstado.setText("Deteniendo...");
        hiloVigilancia.interrupt();
    }

    // Mientras se vigila no se pueden cambiar las carpetas ni volver a iniciar.
    private void setWatchingControls(boolean vigilando) {
        botonIniciar.setEnabled(!vigilando);
        botonDetener.setEnabled(vigilando);
        botonElegirXml.setEnabled(!vigilando);
        botonElegirProveedores.setEnabled(!vigilando);
    }

    // Agrega el resultado a la tabla, o actualiza la fila si ese archivo ya estaba.
    private void addResultToTable(LeerXML.ResultadoXml resultado) {
        Object[] fila = {
                LocalTime.now().format(FORMATO_HORA),
                resultado.archivo(),
                resultado.rfc(),
                resultado.proveedor(),
                resultado.estadoXml(),
                resultado.estadoPdf()
        };

        Integer indice = filaPorArchivo.get(resultado.archivo());
        if (indice == null) {
            modeloTabla.addRow(fila);
            filaPorArchivo.put(resultado.archivo(), modeloTabla.getRowCount() - 1);
        } else {
            for (int columna = 0; columna < fila.length; columna++) {
                modeloTabla.setValueAt(fila[columna], indice, columna);
            }
        }
    }

    // Pinta de verde lo que se copió y de rojo los errores en las columnas XML y PDF.
    private static class EstadoRenderer extends DefaultTableCellRenderer {
        private static final Color VERDE = new Color(0x1B7F3B);
        private static final Color ROJO = new Color(0xC62828);

        @Override
        public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada, boolean foco, int fila, int columna) {
            Component celda = super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
            if (!seleccionada) {
                if ("Copiado".equals(valor)) celda.setForeground(VERDE);
                else if (ESTADOS_CON_ERROR.contains(valor)) celda.setForeground(ROJO);
                else celda.setForeground(tabla.getForeground());
            }
            return celda;
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());   // Se ve como una ventana normal de macOS/Windows.
        } catch (Exception e) {
            System.err.println("No se pudo aplicar el estilo del sistema: " + e.getMessage());
        }
        SwingUtilities.invokeLater(() -> new VentanaLeerXML().setVisible(true));
    }
}
