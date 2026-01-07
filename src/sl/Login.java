package sl;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class Login extends JFrame {

    private JTextField txtUsuario;
    private JPasswordField txtPassword;
    private JButton btnLogin;
    private Connection conn;

    public Login() {
        setTitle("Inicio de Sesión - Laboratorio Clínico");
        //setSize(400, 300);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

       
        JLabel titulo = new JLabel("Sistema de Laboratorio", JLabel.CENTER);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(titulo, BorderLayout.NORTH);

        
        JPanel panelCentro = new JPanel(new GridLayout(3, 2, 10, 10));
        panelCentro.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        panelCentro.add(new JLabel("Usuario:"));
        txtUsuario = new JTextField();
        panelCentro.add(txtUsuario);
        panelCentro.add(new JLabel("Contraseña:"));
        txtPassword = new JPasswordField();
        panelCentro.add(txtPassword);
        add(panelCentro, BorderLayout.CENTER);
        JLabel versionLabel = new JLabel("LyKaNCorp Developments - Todos los derechos reservados", SwingConstants.CENTER);
        panelCentro.add(versionLabel, BorderLayout.SOUTH);

        
        btnLogin = new JButton("Iniciar sesión");
        add(btnLogin, BorderLayout.SOUTH);

       
        btnLogin.addActionListener(e -> autenticar());

       
        conectarDB();
    }

   private void conectarDB() {
    try {
        // --- DATOS DE CONEXIÓN LOCAL (Tu compu) ---
        String url = "jdbc:mysql://localhost:3306/laboratorio";
        String user = "root";
        String pass = ""; // <--- Si tu XAMPP tiene contraseña (ej. "1234"), ponla aquí.

        // Intentamos conectar
        conn = DriverManager.getConnection(url, user, pass);
        System.out.println("✅ Conectado a la base de datos LOCAL (localhost).");

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(this, "Error al conectar con Localhost:\n" + e.getMessage());
        e.printStackTrace();
    }
}

private void autenticar() {
    String usuarios = txtUsuario.getText();
    String contrasena = new String(txtPassword.getPassword());
    int userId = -1;
    

    boolean autenticacionExitosa = false;
    JFrame nextFrame = null;
    String rol = null;

    try {
 
        String sql = "SELECT id, rol FROM usuarios WHERE usuario=? AND contrasena=?";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, usuarios);
        ps.setString(2, contrasena);
        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            rol = rs.getString("rol");
            userId = rs.getInt("id");

          
            switch (rol.toLowerCase()) {
                case "admin":
                    nextFrame = new MenuPrincipal();
                    autenticacionExitosa = true;
                    break;
                    
                case "tecnico":
                    nextFrame = new ProcesamientoResultados();
                    autenticacionExitosa = true;
                    break;
                    
                case "recepcionista":
              
                    if (userId != CajaDAO.getUserIdFijo()) {
                        JOptionPane.showMessageDialog(this, "Acceso denegado: Este rol solo puede ser usado por la cuenta de Caja.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    
                   
                    if (CajaDAO.hayCajaAbierta()) {
                     
                        nextFrame = new Menu2();
                        autenticacionExitosa = true;
                    } else {
               
                        AperturaCaja dialogoApertura = new AperturaCaja(this);
                        dialogoApertura.setVisible(true); 

                        if (dialogoApertura.isCajaAbierta()) {
                          
                            nextFrame = new Menu2();
                            autenticacionExitosa = true;
                        } else {
             
                            JOptionPane.showMessageDialog(this, "Debe abrir caja para iniciar sesión.", "Requerido", JOptionPane.WARNING_MESSAGE);
                            return; 
                        }
                    }
                    break;
                    
                default:
                    JOptionPane.showMessageDialog(this, "Rol no reconocido.");
                    return; 
            }

            if (autenticacionExitosa) {
              
                JOptionPane.showMessageDialog(this, "Bienvenido " + usuarios + " (" + rol + ")", "Inicio Exitoso", JOptionPane.INFORMATION_MESSAGE);
                
                nextFrame.setVisible(true);
                this.dispose(); 
            }
            
        } else {
            JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos.");
        }
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(this, "Error al autenticar: " + e.getMessage());
    }
}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Login().setVisible(true));
    }
}

