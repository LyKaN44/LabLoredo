package sl;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.text.DecimalFormat; 

public class AperturaCaja extends JDialog {

private static final String DB_URL = "jdbc:mysql://localhost:3306/laboratorio";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; 
    
    private boolean cajaAbierta = false;
    private JTextField txtMontoInicial;
    private JButton btnConfirmar;

    public AperturaCaja(JFrame parent) {
        super(parent, "Apertura de Caja", true); 
        setTitle("Apertura de Caja - Ingrese Fondo Inicial");
        setSize(320, 150);
        setResizable(false);
        setLocationRelativeTo(parent);
        
        initComponents();
        
     
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }
    
    private void initComponents() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        txtMontoInicial = new JTextField("0.00");
        btnConfirmar = new JButton("Abrir Caja");
        
        panel.add(new JLabel("Monto Inicial ($):"));
        panel.add(txtMontoInicial);
        panel.add(new JLabel("")); 
        panel.add(btnConfirmar);
        
        btnConfirmar.addActionListener(e -> abrirCaja());
        
        add(panel);
    }

    private void abrirCaja() {
        double monto;
        try {
         
            monto = Double.parseDouble(txtMontoInicial.getText().trim());
            
            if (monto < 0) {
                 JOptionPane.showMessageDialog(this, "El monto inicial debe ser positivo.", "Error", JOptionPane.ERROR_MESSAGE);
                 return;
            }
            
      
            try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO caja_sesiones (usuario_id, fecha_apertura, monto_inicial, estado) VALUES (?, NOW(), ?, 'ABIERTA')")) {
                
              
                ps.setInt(1, CajaDAO.getUserIdFijo()); 
                ps.setDouble(2, monto);
                ps.executeUpdate();
                
                cajaAbierta = true;
                JOptionPane.showMessageDialog(this, "Caja abierta con éxito. Monto inicial: $" + new DecimalFormat("#,##0.00").format(monto), "Éxito", JOptionPane.INFORMATION_MESSAGE);
                dispose();
                
            } catch (SQLException ex) {
             
                JOptionPane.showMessageDialog(this, "Error al guardar en BD: " + ex.getMessage(), "Error SQL", JOptionPane.ERROR_MESSAGE);
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingrese un monto inicial válido.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isCajaAbierta() {
        return cajaAbierta;
    }
}