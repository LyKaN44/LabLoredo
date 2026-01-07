package sl;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.text.DecimalFormat;
import java.util.Date;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.awt.Desktop;
import java.text.SimpleDateFormat;


public class CierreCaja extends JFrame {

  
     private static final String DB_URL = "jdbc:mysql://localhost:3306/laboratorio";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";
    private static final DecimalFormat DF = new DecimalFormat("#,##0.00");

    private int cajaId;
    private double montoInicial;
    private double totalVentasCalculado;
    private Date fechaApertura;

    private JLabel lblInicial, lblVentas, lblEsperado;
    private JTextField txtMontoFinal;
    
 
    private boolean cerradoExitosamente = false; 
    
    public CierreCaja() {
    
        setTitle("Cierre de Caja");
        //setSize(400, 300);
         setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE); 
        
  
        int userId = CajaDAO.getUserIdFijo();
        
      
        if (!cargarDatosCajaAbierta(userId)) {
            JOptionPane.showMessageDialog(this, "Error: No se encontró una sesión de caja ABIERTA.", "Error", JOptionPane.ERROR_MESSAGE);
            dispose();
            return;
        }
        
        initUI();
        setTitle("Cierre de Caja - Sesión #" + cajaId + " (Abierta: " + new java.text.SimpleDateFormat("dd/MM HH:mm").format(fechaApertura) + ")");
        
  
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancelarCierre();
            }
        });
    }
    


    private boolean cargarDatosCajaAbierta(int userId) {
    try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
        
        // 1. Obtener la sesión ABIERTA (ID, MONTO INICIAL, FECHA APERTURA)
        PreparedStatement psCaja = c.prepareStatement(
            "SELECT id, fecha_apertura, monto_inicial FROM caja_sesiones WHERE usuario_id = ? AND estado = 'ABIERTA'");
        psCaja.setInt(1, userId);
        ResultSet rsCaja = psCaja.executeQuery();

        if (!rsCaja.next()) {
            return false;
        }
        
        this.cajaId = rsCaja.getInt("id");
        this.montoInicial = rsCaja.getDouble("monto_inicial");
        this.fechaApertura = rsCaja.getTimestamp("fecha_apertura"); // <-- Fecha de inicio de sesión

        // 2. Sumar las ventas (SOLICITUDES) SOLO desde la fecha de apertura
        // RESTAURAMOS EL FILTRO: AND s.fecha >= ?
        PreparedStatement psVentas = c.prepareStatement(
            "SELECT COALESCE(SUM(total), 0) AS total_ventas FROM solicitudes s WHERE s.id_usuario_recepcionista = ? AND s.estado_pago = 'Pagado' AND s.fecha >= ?");
        
        psVentas.setInt(1, userId);
        // AGREGAMOS EL PARÁMETRO DE FECHA DE APERTURA AQUÍ (POSICIÓN 2)
        psVentas.setTimestamp(2, new Timestamp(fechaApertura.getTime())); 
        
        ResultSet rsVentas = psVentas.executeQuery();
        
        if (rsVentas.next()) {
            this.totalVentasCalculado = rsVentas.getDouble("total_ventas");
        }

        return true;
    } catch (SQLException e) {
        System.err.println("Error SQL al cargar datos de caja: " + e.getMessage());
        return false;
    }
}

   private void cerrarCaja(double totalEsperado) {
 
    try {
        double montoDeclarado = Double.parseDouble(txtMontoFinal.getText().trim());
        double diferencia = montoDeclarado - totalEsperado;

      
        try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE caja_sesiones SET fecha_cierre=NOW(), monto_final_declarado=?, monto_total_ventas=?, diferencia=?, estado='CERRADA' WHERE id=?")) {
            
            ps.setDouble(1, montoDeclarado);
            ps.setDouble(2, totalVentasCalculado);
            ps.setDouble(3, diferencia);
            ps.setInt(4, cajaId);
            ps.executeUpdate();
            
            String estadoDiferencia = (diferencia == 0) ? "Exacta" : (diferencia > 0) ? "Sobrante" : "Faltante";
            String mensaje = String.format(
                "--- CIERRE DE CAJA EXITOSO ---\n" +
                "Sesión #%d\n" +
                "Monto Inicial:    $ %s\n" +
                "Ventas:           $ %s\n" +
                "Total Esperado:   $ %s\n" +
                "Total Declarado:  $ %s\n" +
                "------------------------------------\n" +
                "DIFERENCIA (Ganancia/Pérdida): $ %s (%s)",
                cajaId, DF.format(montoInicial), DF.format(totalVentasCalculado), DF.format(totalEsperado), DF.format(montoDeclarado), DF.format(diferencia), estadoDiferencia);
            
            JOptionPane.showMessageDialog(this, mensaje, "Cierre de Caja Finalizado", JOptionPane.INFORMATION_MESSAGE);

            this.cerradoExitosamente = true; 

            dispose(); 

            Login loginWindow = new Login();
            loginWindow.setVisible(true);

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al cerrar en BD: " + ex.getMessage(), "Error SQL", JOptionPane.ERROR_MESSAGE);
        }
    } catch (NumberFormatException ex) {
        JOptionPane.showMessageDialog(this, "Ingrese un monto físico válido y numérico.", "Error", JOptionPane.ERROR_MESSAGE);
    }
}
    
    private void cancelarCierre() {
    int confirm = JOptionPane.showConfirmDialog(this,
        "¿Desea CANCELAR el cierre de caja? La sesión permanecerá ABIERTA y podrá continuar operando.",
        "Confirmar Cancelación", JOptionPane.YES_NO_OPTION);
    
    if (confirm == JOptionPane.YES_OPTION) {
  
        dispose();
    }
  
}
    


private void generarDetalleVentasPDF() {
    
 
    int userId = CajaDAO.getUserIdFijo();
    String fechaReporte = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());

    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle("Guardar Reporte Detallado de Ventas");
    chooser.setSelectedFile(new File("Detalle_Ventas_Caja_" + new SimpleDateFormat("yyyyMMdd_HHmm").format(new Date()) + ".pdf"));

    if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    String path = chooser.getSelectedFile().getAbsolutePath();
    if (!path.toLowerCase().endsWith(".pdf")) path += ".pdf";


com.itextpdf.text.Font fontTitulo = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 14, com.itextpdf.text.Font.BOLD);
com.itextpdf.text.Font fontHeader = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10, com.itextpdf.text.Font.BOLD);
com.itextpdf.text.Font fontNormal = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10, com.itextpdf.text.Font.NORMAL);

    try {
        Document doc = new Document();
        PdfWriter.getInstance(doc, new FileOutputStream(path));
        doc.open();

        // --- CABECERA ---
        doc.add(new Paragraph("REPORTE DETALLADO DE VENTAS DE CAJA", fontTitulo));
        doc.add(new Paragraph("Sesión de Caja Iniciada: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(fechaApertura), fontNormal));
        doc.add(new Paragraph("Generado el: " + fechaReporte, fontNormal));
        doc.add(new Paragraph("\n"));

        // --- TABLA DE DETALLE DE SOLICITUDES ---
        // 5 columnas: ID, Paciente, Análisis, Total, Fecha
        PdfPTable tablaPDF = new PdfPTable(new float[]{1f, 3f, 4f, 1.5f, 2f});
        tablaPDF.setWidthPercentage(100);

        tablaPDF.addCell(new Phrase("ID Sol.", fontHeader));
        tablaPDF.addCell(new Phrase("Paciente", fontHeader));
        tablaPDF.addCell(new Phrase("Análisis", fontHeader));
        tablaPDF.addCell(new Phrase("Monto", fontHeader));
        tablaPDF.addCell(new Phrase("Fecha Venta", fontHeader));
        
        double totalGlobal = 0; // Para doble verificación

        // CONSULTA: Traer todas las solicitudes Pagadas por este recepcionista desde la apertura
        String sqlVentas = 
            "SELECT s.id, p.nombre, p.apellido, s.analisis, s.total, s.fecha " +
            "FROM solicitudes s " +
            "JOIN pacientes p ON s.id_paciente = p.id " +
            "WHERE s.id_usuario_recepcionista = ? AND s.estado_pago = 'Pagado' AND s.fecha >= ?" + 
            "ORDER BY s.fecha ASC";
            
        try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
     PreparedStatement ps = c.prepareStatement(sqlVentas) ) {
            
            ps.setInt(1, userId);
    ps.setTimestamp(2, new Timestamp(fechaApertura.getTime())); // <-- AÑADIR PARÁMETRO 2
    ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                // Suma para el pie de página
                totalGlobal += rs.getDouble("total");
                
                // Añadir fila
                tablaPDF.addCell(new Phrase(rs.getString("id"), fontNormal));
                tablaPDF.addCell(new Phrase(rs.getString("nombre") + " " + rs.getString("apellido"), fontNormal));
                tablaPDF.addCell(new Phrase(rs.getString("analisis"), fontNormal));
                tablaPDF.addCell(new Phrase(DF.format(rs.getDouble("total")), fontNormal));
                tablaPDF.addCell(new Phrase(rs.getString("fecha"), fontNormal));
            }
        }

        doc.add(tablaPDF);

        // --- PIE DE PÁGINA: TOTAL ---
        doc.add(new Paragraph("\n"));
        Paragraph pTotal = new Paragraph("TOTAL VENTA CALCULADO (Cierre Caja): $" + DF.format(totalGlobal), fontTitulo);
        pTotal.setAlignment(Element.ALIGN_RIGHT);
        doc.add(pTotal);
        
        doc.close();

        JOptionPane.showMessageDialog(this, "PDF del detalle de ventas generado correctamente en:\n" + path);

        // Abrir el PDF automáticamente
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(new File(path));
        }

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(this, "Error SQL al generar detalle: " + e.getMessage(), "Error SQL", JOptionPane.ERROR_MESSAGE);
    } catch (Exception e) {
        JOptionPane.showMessageDialog(this, "Error al generar PDF: " + e.getMessage(), "Error PDF", JOptionPane.ERROR_MESSAGE);
    }
}

    // --- Diseño de la Interfaz (UI) ---
    
    private void initUI() {
        setLayout(new BorderLayout(10, 10));
        JPanel panelInfo = new JPanel(new GridLayout(5, 2, 10, 10));
        panelInfo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        double totalEsperado = montoInicial + totalVentasCalculado;

        // Mostrar datos calculados
        panelInfo.add(new JLabel("Monto Inicial:"));
        lblInicial = new JLabel("$ " + DF.format(montoInicial));
        panelInfo.add(lblInicial);

        panelInfo.add(new JLabel("Ventas Recaudadas:"));
        lblVentas = new JLabel("$ " + DF.format(totalVentasCalculado));
       lblVentas.setFont(lblVentas.getFont().deriveFont(java.awt.Font.BOLD));
        panelInfo.add(lblVentas);

        panelInfo.add(new JLabel("TOTAL ESPERADO EN CAJA:"));
        lblEsperado = new JLabel("$ " + DF.format(totalEsperado));
       lblEsperado.setFont(lblEsperado.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        lblEsperado.setForeground(Color.BLUE);
        panelInfo.add(lblEsperado);
        
        panelInfo.add(new JSeparator());
        panelInfo.add(new JSeparator());
        
        panelInfo.add(new JLabel("MONTO FÍSICO DECLARADO:"));
        txtMontoFinal = new JTextField();
        txtMontoFinal.setHorizontalAlignment(JTextField.RIGHT);
        panelInfo.add(txtMontoFinal);

        // Panel de botones
        JButton btnDetallePDF = new JButton("Generar Detalle de Ventas del Turno");
btnDetallePDF.addActionListener(e -> generarDetalleVentasPDF());
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton btnCerrar = new JButton("Confirmar Cierre y Calcular Ganancia");
        JButton btnCancelar = new JButton("Cancelar");
        
        btnCerrar.addActionListener(e -> cerrarCaja(totalEsperado));
        btnCancelar.addActionListener(e -> cancelarCierre());
       
        
        panelBotones.add(btnDetallePDF);
        panelBotones.add(btnCerrar);
        panelBotones.add(btnCancelar);

        add(panelInfo, BorderLayout.CENTER);
        add(panelBotones, BorderLayout.SOUTH);
    }
    
    // Método para que la ventana principal sepa si el cierre fue exitoso
    public boolean isCerradoExitosamente() {
        return cerradoExitosamente;
    }
}