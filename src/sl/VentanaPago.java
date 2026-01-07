package sl;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.DecimalFormat;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener; // Importación adicional para KeyListener
import javax.swing.JOptionPane;
import javax.swing.JDialog;
import java.text.DecimalFormat;
import javax.swing.JComboBox;
// Requeridas para iText 5:
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.Font;
import com.itextpdf.text.Element; 
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.awt.Desktop; 

// ...



public class VentanaPago extends JDialog {

    private boolean pagoRealizado = false;
    private final double totalPendiente;
    private final String nombrePaciente;
    private final String listaAnalisis; 

    private JTextField txtMonto;
    private JButton btnConfirmar, btnCancelar;
    private JLabel lblCambio;
    
  
    private static final DecimalFormat df = new DecimalFormat("#,##0.00");

  
    public VentanaPago(JFrame parent, double total, String nombrePaciente, String listaAnalisis) {
        super(parent, "Registrar Pago", true); 
        this.totalPendiente = total;
        this.nombrePaciente = nombrePaciente;
        this.listaAnalisis = listaAnalisis;

        
        setSize(400, 300);
        setLayout(new BorderLayout(10, 10));
        setLocationRelativeTo(parent);
        
      
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                pagoRealizado = false;
                dispose();
            }
        });

        initComponents();
        setupListeners();
    }

    private void initComponents() {
        JPanel panelFormulario = new JPanel(new GridLayout(5, 2, 10, 10));
        panelFormulario.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

     
        panelFormulario.add(new JLabel("Total Solicitud:"));
        panelFormulario.add(new JLabel("$ " + df.format(totalPendiente))); 

        panelFormulario.add(new JLabel("Método de Pago:"));
        JComboBox<String> cbMetodo = new JComboBox<>(new String[]{"Efectivo", "Tarjeta", "Transferencia"});
        panelFormulario.add(cbMetodo);

      
        panelFormulario.add(new JLabel("Monto Recibido (Efectivo):"));
        txtMonto = new JTextField();
        panelFormulario.add(txtMonto);
        
     
        panelFormulario.add(new JLabel("Cambio:"));
        lblCambio = new JLabel("$ 0.00");
     lblCambio.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        lblCambio.setForeground(Color.BLUE);
        panelFormulario.add(lblCambio);
        
      
        panelFormulario.add(new JLabel("")); 
        panelFormulario.add(new JLabel("")); 

        add(panelFormulario, BorderLayout.CENTER);

       
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnConfirmar = new JButton("Confirmar Pago");
        btnCancelar = new JButton("Cancelar");
        panelBotones.add(btnConfirmar);
        panelBotones.add(btnCancelar);
        add(panelBotones, BorderLayout.SOUTH);
    }
    
    private void setupListeners() {
        
        txtMonto.addActionListener(e -> calcularCambio());
        txtMonto.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                calcularCambio();
            }
        });

        btnConfirmar.addActionListener(e -> confirmarPago());
        btnCancelar.addActionListener(e -> {
            pagoRealizado = false;
            dispose(); 
        });
    }

    private void calcularCambio() {
        try {
            double montoRecibido = Double.parseDouble(txtMonto.getText().trim());
            double cambio = montoRecibido - totalPendiente;
            

            lblCambio.setText("$ " + df.format(cambio));
            
        
            if (cambio >= 0) {
                lblCambio.setForeground(Color.BLUE);
            } else {
                lblCambio.setForeground(Color.RED);
            }
            
        } catch (NumberFormatException ex) {
        
            lblCambio.setText("$ 0.00");
            lblCambio.setForeground(Color.BLACK);
        }
    }

    private void confirmarPago() {
        try {
            double montoRecibido = Double.parseDouble(txtMonto.getText().trim());
            
            if (montoRecibido < totalPendiente) {
                JOptionPane.showMessageDialog(this, "El monto recibido es insuficiente. Se requieren: $" + df.format(totalPendiente), "Error de Pago", JOptionPane.ERROR_MESSAGE);
                return;
            }

       
            pagoRealizado = true; 
            
            
            generarComprobante(montoRecibido); 
            
            dispose();
            
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Por favor, ingrese un monto válido.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
 

private void generarComprobante(double montoRecibido) {
    double cambio = montoRecibido - totalPendiente;
    
   
    String analisisFormateado = listaAnalisis.replace(", ", "\n- ");
    if (analisisFormateado.startsWith("\n- ")) {
        analisisFormateado = analisisFormateado.substring(1); 
    }
    
    String nombreArchivo = "Comprobante_" + nombrePaciente.replace(" ", "_") + "_" + System.currentTimeMillis() + ".pdf";
    String dest = System.getProperty("user.home") + File.separator + nombreArchivo;
    

    Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD);
    Font fontTexto = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
    Font fontNegrita = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);

    try {
       
        Document document = new Document();
        PdfWriter.getInstance(document, new FileOutputStream(dest));
        document.open();

    
        Paragraph titulo = new Paragraph("LABORATORIO LOREDO", fontTitulo);
        titulo.setAlignment(Element.ALIGN_CENTER);
        document.add(titulo);
        
        Paragraph subtitulo = new Paragraph("COMPROBANTE DE PAGO", fontNegrita);
        subtitulo.setAlignment(Element.ALIGN_CENTER);
        document.add(subtitulo);
        document.add(new Paragraph("---------------------------------------------------------", fontTexto));

      
        document.add(new Paragraph("PACIENTE: " + nombrePaciente.toUpperCase(), fontTexto));
        document.add(new Paragraph("Fecha: " + new java.util.Date(), fontTexto));
        document.add(new Paragraph("\n"));

        // Detalles de Análisis
        document.add(new Paragraph("Análisis Solicitados:", fontNegrita));
        document.add(new Paragraph("- " + analisisFormateado, fontTexto));
        document.add(new Paragraph("\n"));

        // Resumen de Pago
        document.add(new Paragraph("RESUMEN DE PAGO", fontNegrita));
        document.add(new Paragraph("Total a Pagar:  $" + df.format(totalPendiente), fontTexto));
        document.add(new Paragraph("Monto Recibido: $" + df.format(montoRecibido), fontTexto));
        document.add(new Paragraph("Cambio:         $" + df.format(cambio), fontTexto));
        document.add(new Paragraph("---------------------------------------------------------", fontTexto));
        
        Paragraph mensajeFinal = new Paragraph("¡Pago registrado con éxito!", fontNegrita);
        mensajeFinal.setAlignment(Element.ALIGN_CENTER);
        document.add(mensajeFinal);
        
        document.close();

       
        JOptionPane.showMessageDialog(this, 
            "PDF del comprobante generado en: \n" + dest + "\n\nSe abrirá para su impresión.", 
            "Comprobante Generado", 
            JOptionPane.INFORMATION_MESSAGE);

        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(new File(dest));
        }

    } catch (FileNotFoundException e) {
        JOptionPane.showMessageDialog(this, "Error: El archivo no se pudo crear. Verifica permisos o si está abierto.", "Error de Impresión", JOptionPane.ERROR_MESSAGE);
    } catch (IOException e) {
        JOptionPane.showMessageDialog(this, "Error al abrir el PDF. Guárdalo manualmente desde: " + dest, "Error de Sistema", JOptionPane.ERROR_MESSAGE);
    } catch (Exception e) {
        JOptionPane.showMessageDialog(this, "Ocurrió un error inesperado al generar el PDF: " + e.getMessage(), "Error General", JOptionPane.ERROR_MESSAGE);
    }
}

    public boolean isPagoRealizado() {
        return pagoRealizado;
    }
}