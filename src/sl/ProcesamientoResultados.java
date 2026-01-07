package sl;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.table.DefaultTableModel;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.FileOutputStream;

public class ProcesamientoResultados extends JFrame {


    private static final String DB_URL = "jdbc:mysql://localhost:3306/laboratorio";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; 

    private JComboBox<String> cbPacientes;
    private JTextArea txtObservaciones;

 
    private JTable tablaAnalisis;
    private DefaultTableModel modeloAnalisis;

   
    private JComboBox<String> cbInsumos;
    private JTextField txtCantidadInsumo;
    private JTable tablaInsumos;
    private DefaultTableModel modeloInsumos;
    private JButton btnAgregarInsumo, btnQuitarInsumo;

    
    private JButton btnGuardar, btnPDF, btnRegresar;

    public ProcesamientoResultados() {

        setTitle("Gestión de Resultados - Laboratorio");
        setExtendedState(MAXIMIZED_BOTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        initUI();
        cargarPacientes();
        cargarInsumos();
        
       
    }

    private void initUI() {

        JPanel panel = new JPanel(new BorderLayout(10,10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

   
        JPanel cabecera = new JPanel(new GridLayout(2, 2, 10, 10));

        cabecera.add(new JLabel("Paciente:"));
        cbPacientes = new JComboBox<>();
        cbPacientes.addActionListener(e -> cargarAnalisisEnTabla());
        cabecera.add(cbPacientes);

        cabecera.add(new JLabel("Observaciones:"));
        txtObservaciones = new JTextArea(3, 20);
        cabecera.add(new JScrollPane(txtObservaciones));

        panel.add(cabecera, BorderLayout.NORTH);

      
        modeloAnalisis = new DefaultTableModel(
                new Object[]{"ID Solicitud", "Análisis", "Resultado"}, 0
        ) {
            public boolean isCellEditable(int row, int col) {
                return col == 2;
            }
        };

        tablaAnalisis = new JTable(modeloAnalisis);

        JPanel panelAnalisis = new JPanel(new BorderLayout());
        panelAnalisis.setBorder(BorderFactory.createTitledBorder("Análisis del Paciente"));
        panelAnalisis.add(new JScrollPane(tablaAnalisis), BorderLayout.CENTER);

        JPanel panelInsumos = new JPanel(new BorderLayout(5,5));
        panelInsumos.setBorder(BorderFactory.createTitledBorder("Insumos utilizados"));

        JPanel formInsumos = new JPanel(new FlowLayout(FlowLayout.LEFT));

        cbInsumos = new JComboBox<>();
        txtCantidadInsumo = new JTextField(5);

        btnAgregarInsumo = new JButton("Agregar");
        btnQuitarInsumo = new JButton("Quitar");

        formInsumos.add(new JLabel("Insumo:"));
        formInsumos.add(cbInsumos);
        formInsumos.add(new JLabel("Cantidad:"));
        formInsumos.add(txtCantidadInsumo);
        formInsumos.add(btnAgregarInsumo);
        formInsumos.add(btnQuitarInsumo);

        modeloInsumos = new DefaultTableModel(new Object[]{"ID", "Nombre", "Cantidad"}, 0);
        tablaInsumos = new JTable(modeloInsumos);

        panelInsumos.add(formInsumos, BorderLayout.NORTH);
        panelInsumos.add(new JScrollPane(tablaInsumos), BorderLayout.CENTER);


        
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panelAnalisis, panelInsumos);
      
        splitPane.setResizeWeight(0.66); 
        splitPane.setContinuousLayout(true);
        
       
        panel.add(splitPane, BorderLayout.CENTER);


    
        JPanel panelBotones = new JPanel();

        btnGuardar = new JButton("Guardar Resultados");
        btnPDF = new JButton("Generar PDF");
        btnRegresar = new JButton("Regresar");

        panelBotones.add(btnGuardar);
        panelBotones.add(btnPDF);
        panelBotones.add(btnRegresar);

        panel.add(panelBotones, BorderLayout.PAGE_END);

        add(panel);

    
        btnAgregarInsumo.addActionListener(e -> agregarInsumo());
        btnQuitarInsumo.addActionListener(e -> quitarInsumo());

        btnGuardar.addActionListener(e -> guardarResultados());
        btnPDF.addActionListener(e -> generarPDF());
         btnRegresar.addActionListener(e -> {
            dispose();
            new Login().setVisible(true); 
        });
    }

   
    private void cargarPacientes() {
        cbPacientes.removeAllItems();
        try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombre, apellido FROM pacientes ORDER BY nombre")) {

            while (rs.next()) {
                cbPacientes.addItem(rs.getInt("id") + " - " +
                        rs.getString("nombre") + " " +
                        rs.getString("apellido"));
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar pacientes: " + e.getMessage());
        }
    }

   

private void cargarAnalisisEnTabla() {

    modeloAnalisis.setRowCount(0);

    if (cbPacientes.getSelectedItem() == null) return;

    int idPaciente = Integer.parseInt(cbPacientes.getSelectedItem().toString().split(" - ")[0]);

    try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);

         PreparedStatement ps = c.prepareStatement("SELECT id, analisis FROM solicitudes WHERE id_paciente=? AND estado_resultado='PENDIENTE'")) {

        ps.setInt(1, idPaciente);
        ResultSet rs = ps.executeQuery();

        while (rs.next()) {
            int idSolicitud = rs.getInt("id");
            String analisisCompleto = rs.getString("analisis");

            String[] listaAnalisis = analisisCompleto.split(",\\s*"); 

            for (String analisis : listaAnalisis) {
                String nombreAnalisis = analisis.trim(); 
                
                if (!nombreAnalisis.isEmpty()) {
                    modeloAnalisis.addRow(new Object[]{
                        idSolicitud,          
                        nombreAnalisis,       
                        ""                   
                    });
                }
            }
        }

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(this, "Error al cargar análisis: " + e.getMessage());
    }
}

 
    private void cargarInsumos() {

        cbInsumos.removeAllItems();

        try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombre_item FROM inventario ORDER BY nombre_item")) {

            while (rs.next()) {
                cbInsumos.addItem(rs.getInt("id") + " - " + rs.getString("nombre_item"));
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error cargando insumos: " + e.getMessage());
        }
    }

    private void agregarInsumo() {
        if (cbInsumos.getSelectedItem() == null || txtCantidadInsumo.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona insumo y cantidad.");
            return;
        }

        String sel = cbInsumos.getSelectedItem().toString();
        int id = Integer.parseInt(sel.split(" - ")[0]);
        String nombre = sel.split(" - ")[1];

        int cantidad;
        try {
            cantidad = Integer.parseInt(txtCantidadInsumo.getText());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Cantidad inválida.");
            return;
        }

        modeloInsumos.addRow(new Object[]{id, nombre, cantidad});
        txtCantidadInsumo.setText("");
    }

    private void quitarInsumo() {
        int row = tablaInsumos.getSelectedRow();
        if (row >= 0) modeloInsumos.removeRow(row);
        else JOptionPane.showMessageDialog(this, "Selecciona un insumo.");
    }

   
    private void guardarResultados() {

    if (cbPacientes.getSelectedItem() == null) {
        JOptionPane.showMessageDialog(this, "Selecciona un paciente.");
        return;
    }

    int idPaciente = Integer.parseInt(cbPacientes.getSelectedItem().toString().split(" - ")[0]);
    String obs = txtObservaciones.getText();
    
    // Bandera para saber si se guardó al menos un resultado
    boolean resultadoGuardado = false;
    int idSolicitudActual = -1; // Para almacenar el ID de la solicitud que estamos procesando

    try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

        // --- Bucle 1: GUARDAR CADA RESULTADO INDIVIDUAL ---
        for (int i = 0; i < modeloAnalisis.getRowCount(); i++) {

            int idSolicitud = (int) modeloAnalisis.getValueAt(i, 0);
            String resultado = modeloAnalisis.getValueAt(i, 2).toString();

            if (resultado.trim().isEmpty()) continue; // Solo guardamos si hay un resultado

            // Guardamos el ID de la solicitud que estamos procesando
            if (idSolicitudActual == -1) {
                idSolicitudActual = idSolicitud;
            }
            resultadoGuardado = true;

            PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO resultados (paciente_id, id_solicitud, resultado, observaciones) VALUES (?,?,?,?)"
            );
            
            ps.setInt(1, idPaciente);
            ps.setInt(2, idSolicitud); 
            ps.setString(3, resultado);
            ps.setString(4, obs);
            ps.executeUpdate();
        }
        
   
        if (resultadoGuardado && idSolicitudActual != -1) {
            PreparedStatement psUpdate = c.prepareStatement(
                "UPDATE solicitudes SET estado_resultado = 'PROCESADO' WHERE id = ?");
            psUpdate.setInt(1, idSolicitudActual);
            psUpdate.executeUpdate();
        }

   
        for (int i = 0; i < modeloInsumos.getRowCount(); i++) {

            int id = (int) modeloInsumos.getValueAt(i, 0);
            int cantidad = (int) modeloInsumos.getValueAt(i, 2);
            String nombre = modeloInsumos.getValueAt(i, 1).toString(); 

            // 2.1 Actualizar el inventario (restar cantidad)
            PreparedStatement update = c.prepareStatement(
                    "UPDATE inventario SET cantidad = cantidad - ? WHERE id = ?"
            );
            update.setInt(1, cantidad);
            update.setInt(2, id);
            update.executeUpdate();

          
            PreparedStatement mov = c.prepareStatement(
                    "INSERT INTO inventario_movimientos (inventario_id, cantidad, tipo, motivo) VALUES (?, ?, 'SALIDA', ?)"
            );
            mov.setInt(1, id);
            mov.setInt(2, cantidad);
            mov.setString(3, "Usado en resultados clínicos: " + nombre);
            mov.executeUpdate();
        }

     
        if (resultadoGuardado) {
            JOptionPane.showMessageDialog(this, "Resultados guardados y solicitud procesada correctamente.");
            
            // modeloAnalisis.setRowCount(0); 
            // modeloInsumos.setRowCount(0); 
            // txtObservaciones.setText("");
        } else {
             JOptionPane.showMessageDialog(this, "No se ingresó ningún resultado nuevo.");
        }


    } catch (SQLException e) {
        JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
    }
}

    private void generarPDF() {
 if (cbPacientes.getSelectedItem() == null) {
        JOptionPane.showMessageDialog(this, "Selecciona un paciente.");
        return;
    }

    try {
        String pacienteSel = cbPacientes.getSelectedItem().toString();
        String pacienteNombre = pacienteSel.split(" - ")[1];

        String observaciones = txtObservaciones.getText();

        // Ruta del PDF (escritorio del usuario)
        String userHome = System.getProperty("user.home");
        String rutaPDF = userHome + "/Desktop/Resultados_" + pacienteNombre.replace(" ", "_") + ".pdf";

        Document doc = new Document();
        PdfWriter.getInstance(doc, new FileOutputStream(rutaPDF));
        doc.open();

        // TÍTULO
        Paragraph titulo = new Paragraph("Resultados de Laboratorio\n\n",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20));
        titulo.setAlignment(Element.ALIGN_CENTER);
        doc.add(titulo);

        // PACIENTE
        doc.add(new Paragraph("Paciente: " + pacienteNombre,
                FontFactory.getFont(FontFactory.HELVETICA, 14)));
        doc.add(new Paragraph("\n"));

        // TABLA DE RESULTADOS
        PdfPTable tabla = new PdfPTable(2);
        tabla.setWidthPercentage(100);

        tabla.addCell("Análisis");
        tabla.addCell("Resultado");

        for (int i = 0; i < modeloAnalisis.getRowCount(); i++) {
            String analisis = modeloAnalisis.getValueAt(i, 1).toString();
            String resultado = modeloAnalisis.getValueAt(i, 2).toString();

            if (resultado.trim().isEmpty()) resultado = "(sin resultado)";

            tabla.addCell(analisis);
            tabla.addCell(resultado);
        }

        doc.add(tabla);
        doc.add(new Paragraph("\n\n"));

        // OBSERVACIONES
        doc.add(new Paragraph("Observaciones:", 
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
        doc.add(new Paragraph(observaciones.isEmpty() ? "Ninguna" : observaciones));

        doc.close();

        JOptionPane.showMessageDialog(this, "PDF generado en:\n" + rutaPDF);

    } catch (Exception e) {
        JOptionPane.showMessageDialog(this, "Error al generar PDF: " + e.getMessage());
    }
    }
}