package sl;


import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.sql.*;
import java.util.Date;
import java.text.SimpleDateFormat; 
import java.awt.Desktop; 


import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase; 
import com.itextpdf.text.Font;
import com.itextpdf.text.Element;
import com.itextpdf.text.BaseColor; 
import com.itextpdf.text.pdf.PdfWriter; 
import com.itextpdf.text.pdf.PdfPTable; 
import com.itextpdf.text.pdf.PdfPCell; //
import java.util.Vector;

public class Inventario extends JFrame {
    private JTable table;
    private DefaultTableModel model;
    private JTextField txtBuscar;
    private JButton btnAgregar, btnEditar, btnEliminar, btnBuscar, btnRegresar, btnReportePDF;
    private Connection conn;

    public Inventario() {
        setTitle("Gestión de Inventario");
        //setSize(1000, 600);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        conectarBD();

        JPanel panelTop = new JPanel(new FlowLayout(FlowLayout.LEFT));
        txtBuscar = new JTextField(15);
        btnBuscar = new JButton("Buscar");
        btnAgregar = new JButton("Agregar");
        btnEditar = new JButton("Editar");
        btnEliminar = new JButton("Eliminar");
        btnRegresar = new JButton("Regresar al Menú");
        btnReportePDF = new JButton("Generar Reporte PDF");

        panelTop.add(new JLabel("Buscar:"));
        panelTop.add(txtBuscar);
        panelTop.add(btnBuscar);
        panelTop.add(btnAgregar);
        panelTop.add(btnEditar);
        panelTop.add(btnEliminar);
        panelTop.add(btnReportePDF);
        panelTop.add(btnRegresar);
        add(panelTop, BorderLayout.NORTH);

        model = new DefaultTableModel(new Object[]{"ID", "Nombre", "Descripción", "Proveedor", "Teléfono", "Correo", "Detalles"}, 0);
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        cargarInventario();

        table.getColumn("Detalles").setCellRenderer(new ButtonRenderer());
        table.getColumn("Detalles").setCellEditor(new ButtonEditor(new JCheckBox()));

        btnBuscar.addActionListener(e -> buscarProducto());
        btnAgregar.addActionListener(e -> agregarProducto());
        btnEditar.addActionListener(e -> editarProducto());
        btnEliminar.addActionListener(e -> eliminarProducto());
        btnReportePDF.addActionListener(e -> generarReporteInventarioPDF());
        btnRegresar.addActionListener(e -> {
            dispose();
            new MenuPrincipal().setVisible(true);
        });
    }

    private void conectarBD() {
        try {
            conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/laboratorio", "root", ""); 
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al conectar BD: " + e.getMessage());
        }
    }

    private void cargarInventario() {
        try {
            model.setRowCount(0);
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM inventario");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("nombre_item"),
                    rs.getString("descripcion"),
                    rs.getString("proveedor"),
                    rs.getString("telefono_proveedor"),
                    rs.getString("correo_proveedor"),
                    "Ver detalles"
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar inventario: " + e.getMessage());
        }
    }

    private void buscarProducto() {
        String txt = txtBuscar.getText();
        if (txt.isEmpty()) {
            cargarInventario();
            return;
        }

        try {
            model.setRowCount(0);
            PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM inventario WHERE nombre_item LIKE ? OR proveedor LIKE ?");
            ps.setString(1, "%" + txt + "%");
            ps.setString(2, "%" + txt + "%");

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"), rs.getString("nombre_item"), rs.getString("descripcion"),
                    rs.getString("proveedor"), rs.getString("telefono_proveedor"),
                    rs.getString("correo_proveedor"), "Ver detalles"
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al buscar: " + e.getMessage());
        }
    }

    private void agregarProducto() {
        JTextField nombre = new JTextField();
        JTextField descripcion = new JTextField();
        JTextField cantidad = new JTextField();
        JTextField precio = new JTextField();
        JTextField proveedor = new JTextField();
        JTextField telefono = new JTextField();
        JTextField correo = new JTextField();

        Object[] campos = {
            "Nombre:", nombre,
            "Descripción:", descripcion,
            "Cantidad:", cantidad,
            "Precio:", precio,
            "Proveedor:", proveedor,
            "Teléfono:", telefono,
            "Correo:", correo
        };

        if (JOptionPane.showConfirmDialog(this, campos, "Agregar", JOptionPane.OK_CANCEL_OPTION) == 0) {
            try {
                PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO inventario (nombre_item, descripcion, cantidad, precio, proveedor, telefono_proveedor, correo_proveedor) VALUES (?,?,?,?,?,?,?)");
                ps.setString(1, nombre.getText());
                ps.setString(2, descripcion.getText());
                ps.setInt(3, Integer.parseInt(cantidad.getText()));
                ps.setDouble(4, Double.parseDouble(precio.getText()));
                ps.setString(5, proveedor.getText());
                ps.setString(6, telefono.getText());
                ps.setString(7, correo.getText());
                ps.executeUpdate();
                cargarInventario();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error al agregar: " + e.getMessage());
            }
        }
    }

    private void editarProducto() {
        int fila = table.getSelectedRow();
        if (fila == -1) return;

        int id = (int) model.getValueAt(fila, 0);

        try {
            ResultSet rs = conn.prepareStatement("SELECT * FROM inventario WHERE id=" + id).executeQuery();
            if (rs.next()) {
                JTextField nombre = new JTextField(rs.getString("nombre_item"));
                JTextField descripcion = new JTextField(rs.getString("descripcion"));
                JTextField cantidad = new JTextField(rs.getString("cantidad"));
                JTextField precio = new JTextField(rs.getString("precio"));
                JTextField proveedor = new JTextField(rs.getString("proveedor"));
                JTextField telefono = new JTextField(rs.getString("telefono_proveedor"));
                JTextField correo = new JTextField(rs.getString("correo_proveedor"));

                Object[] campos = {
                    "Nombre:", nombre,
                    "Descripción:", descripcion,
                    "Cantidad:", cantidad,
                    "Precio:", precio,
                    "Proveedor:", proveedor,
                    "Teléfono:", telefono,
                    "Correo:", correo
                };

                if (JOptionPane.showConfirmDialog(this, campos, "Editar", JOptionPane.OK_CANCEL_OPTION) == 0) {
                    PreparedStatement ps = conn.prepareStatement(
                        "UPDATE inventario SET nombre_item=?, descripcion=?, cantidad=?, precio=?, proveedor=?, telefono_proveedor=?, correo_proveedor=? WHERE id=?");

                    ps.setString(1, nombre.getText());
                    ps.setString(2, descripcion.getText());
                    ps.setInt(3, Integer.parseInt(cantidad.getText()));
                    ps.setDouble(4, Double.parseDouble(precio.getText()));
                    ps.setString(5, proveedor.getText());
                    ps.setString(6, telefono.getText());
                    ps.setString(7, correo.getText());
                    ps.setInt(8, id);
                    ps.executeUpdate();
                    cargarInventario();
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al editar: " + e.getMessage());
        }
    }

    private void eliminarProducto() {
        int fila = table.getSelectedRow();
        if (fila == -1) return;

        int id = (int) model.getValueAt(fila, 0);
        try {
            conn.prepareStatement("DELETE FROM inventario WHERE id=" + id).executeUpdate();
            cargarInventario();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al eliminar: " + e.getMessage());
        }
    }

    private void mostrarDetalles(int id) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT cantidad, precio, fecha_actualizacion FROM inventario WHERE id=?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            String msg = "";
            if (rs.next()) {
                msg = "Cantidad: " + rs.getInt("cantidad") +
                      "\nPrecio: $" + rs.getDouble("precio") +
                      "\nÚltima actualización: " + rs.getTimestamp("fecha_actualizacion");
            }

            PreparedStatement ph = conn.prepareStatement(
                "SELECT cantidad, tipo, motivo, fecha FROM inventario_movimientos WHERE inventario_id=? ORDER BY fecha DESC");
            ph.setInt(1, id);
            ResultSet rh = ph.executeQuery();

            msg += "\n\n--- HISTORIAL ---\n";
            boolean hay = false;
            while (rh.next()) {
                hay = true;
                msg += rh.getTimestamp("fecha") + " | " +
                       rh.getString("tipo") + " | Cant: " +
                       rh.getInt("cantidad") + " | " +
                       rh.getString("motivo") + "\n";
            }

            if (!hay) msg += "Sin movimientos.";
            JOptionPane.showMessageDialog(this, msg, "Detalles", JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error detalles: " + e.getMessage());
        }
    }
    
    
 private void generarReporteInventarioPDF() {
    // 1. OBTENER LA FECHA ACTUAL PARA EL REPORTE
    String fechaActual = new SimpleDateFormat("dd/MM/yyyy").format(new Date());

    // 2. CONFIGURACIÓN DE RUTA (Nombre de archivo simple, sin fecha)
    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle("Guardar Reporte de Inventario");
    // Nombre sugerido: "Reporte_Inventario.pdf"
    chooser.setSelectedFile(new File("Reporte_Inventario.pdf")); 

    if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    
    String path = chooser.getSelectedFile().getAbsolutePath();
    if (!path.toLowerCase().endsWith(".pdf")) path += ".pdf";

    // 3. Definición de colores y fuentes (iText 5)
    com.itextpdf.text.BaseColor ROJO = new com.itextpdf.text.BaseColor(255, 150, 150);
    com.itextpdf.text.BaseColor AMARILLO = new com.itextpdf.text.BaseColor(255, 255, 150);
    com.itextpdf.text.BaseColor VERDE = new com.itextpdf.text.BaseColor(150, 255, 150);
    
    Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
    Font fontHeader = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
    Font fontNormal = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
    Font fontNegrita = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);

    try {
        Document doc = new Document();
        PdfWriter.getInstance(doc, new FileOutputStream(path));
        doc.open();
        
        // --- CABECERA ---
        doc.add(new Paragraph("Reporte de Existencias de Inventario", fontTitulo));
        doc.add(new Paragraph("Fecha de Generación: " + fechaActual, fontNormal)); // <-- FECHA AÑADIDA AQUÍ
        doc.add(new Paragraph("\n"));
        
        // --- TABLA DE DATOS ---
        // 5 columnas: Nombre, Proveedor, Cantidad, Precio, Nivel de Riesgo
        PdfPTable tablaPDF = new PdfPTable(new float[]{3f, 2f, 1.5f, 1.5f, 1.5f}); 
        tablaPDF.setWidthPercentage(100);
        
        // Encabezados
        tablaPDF.addCell(new Phrase("Producto", fontHeader));
        tablaPDF.addCell(new Phrase("Proveedor", fontHeader));
        tablaPDF.addCell(new Phrase("Cantidad", fontHeader));
        tablaPDF.addCell(new Phrase("Precio ($)", fontHeader));
        tablaPDF.addCell(new Phrase("Nivel", fontHeader));
        
        // Cargar datos del inventario (Necesitas la columna 'cantidad' en la BD)
        PreparedStatement ps = conn.prepareStatement(
            "SELECT nombre_item, proveedor, cantidad, precio FROM inventario ORDER BY cantidad ASC");
        ResultSet rs = ps.executeQuery();
        
        while (rs.next()) {
            String nombre = rs.getString("nombre_item");
            String proveedor = rs.getString("proveedor");
            int cantidad = rs.getInt("cantidad");
            double precio = rs.getDouble("precio");
            
            PdfPCell nivelCell;
            
            // LÓGICA DE COLORES Y NIVELES
            if (cantidad <= 20) {
                nivelCell = new PdfPCell(new Phrase("CRÍTICO (Comprar)", fontNegrita));
                nivelCell.setBackgroundColor(ROJO);
            } else if (cantidad >= 21 && cantidad <= 79) {
                nivelCell = new PdfPCell(new Phrase("MEDIO", fontNegrita));
                nivelCell.setBackgroundColor(AMARILLO);
            } else { // >= 80
                nivelCell = new PdfPCell(new Phrase("SOBRANTE", fontNegrita));
                nivelCell.setBackgroundColor(VERDE);
            }
            nivelCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            
            // Añadir fila a la tabla
            tablaPDF.addCell(new Phrase(nombre, fontNormal));
            tablaPDF.addCell(new Phrase(proveedor, fontNormal));
            tablaPDF.addCell(new Phrase(String.valueOf(cantidad), fontNormal));
            tablaPDF.addCell(new Phrase(String.format("$%.2f", precio), fontNormal));
            tablaPDF.addCell(nivelCell); // Celda con color
        }
        
        doc.add(tablaPDF);
        doc.close();
        
        JOptionPane.showMessageDialog(this, "Reporte PDF generado correctamente en:\n" + path);
        
        // Abrir el PDF automáticamente
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(new File(path));
        }

    } catch (Exception e) {
        JOptionPane.showMessageDialog(this, "Error al generar PDF: " + e.getMessage());
    }
}

    class ButtonRenderer extends JButton implements TableCellRenderer {
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setText(v + "");
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        JButton btn = new JButton();
        int row;
        public ButtonEditor(JCheckBox c) {
            super(c);
            btn.addActionListener(e -> fireEditingStopped());
        }
        public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) {
            row = r;
            btn.setText(v + "");
            return btn;
        }
        public Object getCellEditorValue() {
            mostrarDetalles((int) model.getValueAt(row, 0));
            return "";
        }
    }
}

