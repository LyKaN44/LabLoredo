
package sl;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.FileOutputStream;
import java.sql.*;
import java.text.SimpleDateFormat;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

public class PanelResultados extends JFrame {

    private JTable tablaResultados;
    private JButton btnPDF, btnActualizar, btnRegresar;
    private DefaultTableModel modelo;

        private static final String DB_URL = "jdbc:mysql://localhost:3306/laboratorio";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; 

    public PanelResultados() {
        setTitle("Resultados de Pacientes - Recepción");
        //setSize(800, 500);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        initUI();
        cargarResultados();
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));

        modelo = new DefaultTableModel(new String[]{
                "ID", "Paciente", "Análisis", "Resultado", "Observaciones", "Fecha"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaResultados = new JTable(modelo);
        add(new JScrollPane(tablaResultados), BorderLayout.CENTER);

        JPanel panelBotones = new JPanel();
        btnPDF = new JButton("Generar PDF");
        btnActualizar = new JButton("Actualizar");
        btnRegresar = new JButton("Regresar");

        panelBotones.add(btnPDF);
        panelBotones.add(btnActualizar);
        panelBotones.add(btnRegresar);
        add(panelBotones, BorderLayout.SOUTH);

        btnActualizar.addActionListener(e -> cargarResultados());
        btnPDF.addActionListener(e -> generarPDF());
        btnRegresar.addActionListener(e -> {
            dispose();
            new Menu2().setVisible(true);
        });
    }

    private void cargarResultados() {
        modelo.setRowCount(0);
        String query = """
            SELECT r.id, CONCAT(p.nombre, ' ', p.apellido) AS paciente,
                   s.analisis, r.resultado, r.observaciones, r.fecha_resultado
            FROM resultados r
            JOIN pacientes p ON r.paciente_id = p.id
            JOIN solicitudes s ON r.id_solicitud = s.id
            ORDER BY r.fecha_resultado DESC
        """;

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                modelo.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("paciente"),
                        rs.getString("analisis"),
                        rs.getString("resultado"),
                        rs.getString("observaciones"),
                        rs.getTimestamp("fecha_resultado")
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar resultados: " + e.getMessage());
        }
    }

    private void generarPDF() {
        int fila = tablaResultados.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un resultado para generar el PDF.");
            return;
        }

        int id = (int) modelo.getValueAt(fila, 0);
        String paciente = (String) modelo.getValueAt(fila, 1);
        String analisis = (String) modelo.getValueAt(fila, 2);
        String resultado = (String) modelo.getValueAt(fila, 3);
        String observaciones = (String) modelo.getValueAt(fila, 4);
        String fecha = modelo.getValueAt(fila, 5).toString();

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar resultado en PDF");
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        String path = chooser.getSelectedFile().getAbsolutePath();
        if (!path.toLowerCase().endsWith(".pdf")) path += ".pdf";

        try {
            Document doc = new Document();
            PdfWriter.getInstance(doc, new FileOutputStream(path));
            doc.open();

            com.itextpdf.text.Font titulo = new com.itextpdf.text.Font(
                    com.itextpdf.text.Font.FontFamily.HELVETICA, 18, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Font texto = new com.itextpdf.text.Font(
                    com.itextpdf.text.Font.FontFamily.HELVETICA, 12, com.itextpdf.text.Font.NORMAL);

            doc.add(new Paragraph("Resultado de Análisis Clínico", titulo));
            doc.add(new Paragraph("\nFecha del resultado: " + fecha, texto));
            doc.add(new Paragraph("Paciente: " + paciente, texto));
            doc.add(new Paragraph("Análisis: " + analisis, texto));
            doc.add(new Paragraph("\nResultado:\n" + resultado, texto));
            if (observaciones != null && !observaciones.isEmpty()) {
                doc.add(new Paragraph("\nObservaciones:\n" + observaciones, texto));
            }

            doc.add(new Paragraph("\n\n____________________________"));
            doc.add(new Paragraph("Firma del Responsable", texto));

            doc.close();
            JOptionPane.showMessageDialog(this, "PDF generado correctamente:\n" + path);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al generar PDF: " + e.getMessage());
        }
    }
}



