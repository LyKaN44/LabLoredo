package sl;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.util.*;

public class GestionSolicitudes extends JFrame {

    private JTextField txtNombre, txtApellido, txtTelefono, txtDireccion;

    private JButton btnBuscarPaciente, btnGuardar, btnNuevo, btnSalir;
    private JTable tablaAnalisis, tablaHistorial;
    private JLabel lblTotal;
    private DefaultTableModel modeloAnalisis;
    

    private int idPacienteActual = -1;

    public GestionSolicitudes() {
        setTitle("Gestión de Solicitudes (Recepción / Admin)");
       // setSize(900, 700);
       setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

       
       
        JPanel panelPaciente = new JPanel(new GridLayout(5, 2, 5, 5));
        panelPaciente.setBorder(BorderFactory.createTitledBorder("Datos del Paciente"));

        txtNombre = new JTextField();
        txtApellido = new JTextField();
        txtTelefono = new JTextField();
        txtDireccion = new JTextField();
      
        btnBuscarPaciente = new JButton("Buscar Paciente");

        panelPaciente.add(new JLabel("Nombre:"));
        panelPaciente.add(txtNombre);
        panelPaciente.add(new JLabel("Apellido:"));
        panelPaciente.add(txtApellido);
        panelPaciente.add(new JLabel("Teléfono:"));
        panelPaciente.add(txtTelefono);
        panelPaciente.add(new JLabel("Dirección:"));
        panelPaciente.add(txtDireccion);
        

        panelPaciente.add(new JLabel("")); 
        panelPaciente.add(btnBuscarPaciente);
      

        add(panelPaciente, BorderLayout.NORTH);

       
        JPanel panelAnalisis = new JPanel(new BorderLayout());
        panelAnalisis.setBorder(BorderFactory.createTitledBorder("Selección de Análisis"));

        modeloAnalisis = new DefaultTableModel(new String[]{"Seleccionar", "Nombre del Análisis", "Precio"}, 0) {
            @Override
            public Class<?> getColumnClass(int col) {
                return col == 0 ? Boolean.class : (col == 2 ? Double.class : String.class);
            }

            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 0; 
            }
        };

        tablaAnalisis = new JTable(modeloAnalisis);
        JScrollPane scrollAnalisis = new JScrollPane(tablaAnalisis);
        panelAnalisis.add(scrollAnalisis, BorderLayout.CENTER);

       
        JPanel panelTotal = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        lblTotal = new JLabel("Total: $0.00");
        panelTotal.add(lblTotal);
        panelAnalisis.add(panelTotal, BorderLayout.SOUTH);
        add(panelAnalisis, BorderLayout.CENTER);

        
        JPanel panelBotones = new JPanel();
        btnNuevo = new JButton("Nuevo");
        btnGuardar = new JButton("Guardar Solicitud");
        btnSalir = new JButton("Salir");
        panelBotones.add(btnNuevo);
        panelBotones.add(btnGuardar);
        panelBotones.add(btnSalir);
        add(panelBotones, BorderLayout.SOUTH);

        
        JPanel panelHistorial = new JPanel(new BorderLayout());
        panelHistorial.setBorder(BorderFactory.createTitledBorder("Historial de Solicitudes"));
        tablaHistorial = new JTable(new DefaultTableModel(
                new Object[]{"ID", "Fecha", "Análisis", "Total"}, 0
        ));
        panelHistorial.add(new JScrollPane(tablaHistorial), BorderLayout.CENTER);
        add(panelHistorial, BorderLayout.EAST);

      
        modeloAnalisis.addTableModelListener(e -> actualizarTotal());
        btnBuscarPaciente.addActionListener(e -> buscarPaciente());
        btnGuardar.addActionListener(e -> guardarSolicitud());
        btnNuevo.addActionListener(e -> limpiarCampos());
        btnSalir.addActionListener(e -> {
            dispose();
            new Menu2().setVisible(true); 
        });

        
        cargarAnalisisDesdeBD();
    }

   

    private void cargarAnalisisDesdeBD() {
        // ... (Tu código original)
        modeloAnalisis.setRowCount(0);
      try (Connection conn = DriverManager.getConnection(
    "jdbc:mysql://localhost:3306/laboratorio", 
    "root", 
    "");
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT nombre, precio FROM analisis")) {

            while (rs.next()) {
                modeloAnalisis.addRow(new Object[]{false, rs.getString("nombre"), rs.getDouble("precio")});
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar análisis: " + e.getMessage());
        }
    }

    private void actualizarTotal() {
        // ... (Tu código original)
        double total = 0;
        for (int i = 0; i < modeloAnalisis.getRowCount(); i++) {
            boolean seleccionado = (boolean) modeloAnalisis.getValueAt(i, 0);
            if (seleccionado)
                total += (double) modeloAnalisis.getValueAt(i, 2);
        }
        lblTotal.setText(String.format("Total: $%.2f", total));
    }

    private void buscarPaciente() {
        // ... (Tu código original)
        String nombre = JOptionPane.showInputDialog(this, "Ingrese el nombre o apellido:");
        if (nombre == null || nombre.trim().isEmpty()) return;

      try (Connection conn = DriverManager.getConnection(
    "jdbc:mysql://localhost:3306/laboratorio", 
    "root", 
    ""))  {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, nombre, apellido FROM pacientes WHERE nombre LIKE ? OR apellido LIKE ?");
            ps.setString(1, "%" + nombre + "%");
            ps.setString(2, "%" + nombre + "%");
            ResultSet rs = ps.executeQuery();

            java.util.List<String> resultados = new ArrayList<>();
            while (rs.next()) {
                resultados.add(rs.getInt("id") + " - " + rs.getString("nombre") + " " + rs.getString("apellido"));
            }

            if (resultados.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No se encontraron pacientes.");
                return;
            }

            Object seleccion = JOptionPane.showInputDialog(this, "Selecciona un paciente:",
                    "Pacientes encontrados", JOptionPane.PLAIN_MESSAGE, null,
                    resultados.toArray(), resultados.get(0));

            if (seleccion != null) {
                int idSeleccionado = Integer.parseInt(seleccion.toString().split(" - ")[0]);
                cargarPaciente(idSeleccionado);
                cargarHistorial(idSeleccionado);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al buscar: " + ex.getMessage());
        }
    }

    private void cargarPaciente(int id) {
      try (Connection conn = DriverManager.getConnection(
    "jdbc:mysql://localhost:3306/laboratorio", 
    "root", 
    ""))  {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM pacientes WHERE id=?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                txtNombre.setText(rs.getString("nombre"));
                txtApellido.setText(rs.getString("apellido"));
                txtTelefono.setText(rs.getString("telefono"));
                txtDireccion.setText(rs.getString("direccion"));
           
                idPacienteActual = id; 
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar paciente: " + e.getMessage());
        }
    }

    private void cargarHistorial(int idPaciente) {
        // ... (Tu código original)
        DefaultTableModel modeloHist = (DefaultTableModel) tablaHistorial.getModel();
        modeloHist.setRowCount(0);
        try (Connection conn = DriverManager.getConnection(
    "jdbc:mysql://localhost:3306/laboratorio", 
    "root", 
    ""))  {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM solicitudes WHERE id_paciente=?");
            ps.setInt(1, idPaciente);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                modeloHist.addRow(new Object[]{
                        rs.getInt("id"), rs.getTimestamp("fecha"),
                        rs.getString("analisis"), rs.getDouble("total")
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar historial: " + e.getMessage());
        }
    }


    private void guardarSolicitud() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese o seleccione un paciente primero.");
            return;
        }

     
        StringBuilder analisisSeleccionados = new StringBuilder();
        double total = 0;
        for (int i = 0; i < modeloAnalisis.getRowCount(); i++) {
            if ((boolean) modeloAnalisis.getValueAt(i, 0)) {
                analisisSeleccionados.append(modeloAnalisis.getValueAt(i, 1)).append(", ");
                total += (double) modeloAnalisis.getValueAt(i, 2);
            }
        }

        if (analisisSeleccionados.length() == 0) {
            JOptionPane.showMessageDialog(this, "Seleccione al menos un análisis.");
            return;
        }
      
      String nombreCompleto = txtNombre.getText() + " " + txtApellido.getText(); 
String analisisParaComprobante = analisisSeleccionados.toString().trim();


VentanaPago dialogoPago = new VentanaPago(this, total, nombreCompleto, analisisParaComprobante);
dialogoPago.setVisible(true);
        
       
        if (!dialogoPago.isPagoRealizado()) {
            JOptionPane.showMessageDialog(this, "La solicitud no se guardó. Pago cancelado.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String estadoPago = "Pagado";
    

      try (Connection conn = DriverManager.getConnection(
    "jdbc:mysql://localhost:3306/laboratorio", 
    "root", 
    ""))  {

            int idPaciente;
            if (idPacienteActual != -1) {
               
                idPaciente = idPacienteActual;
             
            } else {
              
                PreparedStatement psInsert = conn.prepareStatement(
                        "INSERT INTO pacientes (nombre, apellido, telefono, direccion, estado_pago) VALUES (?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS);
                psInsert.setString(1, txtNombre.getText());
                psInsert.setString(2, txtApellido.getText());
                psInsert.setString(3, txtTelefono.getText());
                psInsert.setString(4, txtDireccion.getText());
                psInsert.setString(5, estadoPago); 
                psInsert.executeUpdate();

                ResultSet generatedKeys = psInsert.getGeneratedKeys();
                generatedKeys.next();
                idPaciente = generatedKeys.getInt(1);
            }
            
            int userIdFijo = CajaDAO.getUserIdFijo();
        
            PreparedStatement psSolicitud = conn.prepareStatement(
    "INSERT INTO solicitudes (id_paciente, analisis, total, estado_pago, estado_resultado, id_usuario_recepcionista) VALUES (?, ?, ?, ?, ?, ?)");
psSolicitud.setInt(1, idPaciente);
psSolicitud.setString(2, analisisSeleccionados.toString().trim()); 
psSolicitud.setDouble(3, total);
psSolicitud.setString(4, estadoPago); 
psSolicitud.setString(5, "PENDIENTE"); 
psSolicitud.setInt(6, userIdFijo);

psSolicitud.executeUpdate();

            JOptionPane.showMessageDialog(this, "Solicitud y Pago registrados correctamente.");
            cargarHistorial(idPaciente);
            limpiarCampos();
            idPacienteActual = -1; // Resetear el ID
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar: " + ex.getMessage());
        }
    }

    private void limpiarCampos() {
  
        txtNombre.setText("");
        txtApellido.setText("");
        txtTelefono.setText("");
        txtDireccion.setText("");
     
        ((DefaultTableModel) tablaHistorial.getModel()).setRowCount(0);
        for (int i = 0; i < modeloAnalisis.getRowCount(); i++) modeloAnalisis.setValueAt(false, i, 0);
        lblTotal.setText("Total: $0.00");
        cargarAnalisisDesdeBD();
        idPacienteActual = -1;
    }
}
