
package sl;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.*;
import java.text.SimpleDateFormat;

public class PanelA extends JFrame {

 
    private static final String DB_URL = "jdbc:mysql://localhost:3306/laboratorio";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; 

    private JTable tabla;
    private DefaultTableModel modelo;
    private JTextField txtFiltro;


    private String rolUsuario;

   
    public PanelA(String rolUsuario) {
        this.rolUsuario = rolUsuario; 
        setTitle("Panel de Solicitudes - " + rolUsuario.toUpperCase());
        
        setExtendedState(MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        initUI();
        cargarDatos("");
    }

    private void initUI() {
        
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Filtro (nombre/apellido/análisis):"));
        txtFiltro = new JTextField(20);
        top.add(txtFiltro);
        JButton btnBuscar = new JButton("Buscar");
        top.add(btnBuscar);

        JButton btnRefrescar = new JButton("Refrescar");
        JButton btnEditar = new JButton("Editar seleccionado");
        JButton btnEliminar = new JButton("Eliminar seleccionado");
     
        JButton btnRegresar = new JButton("Regresar");

        top.add(btnRefrescar);
        top.add(btnEditar);
        top.add(btnEliminar);      
        top.add(btnRegresar);

        add(top, BorderLayout.NORTH);

        
        String[] columnas = {"SolicitudID", "Paciente", "Apellido", "Analisis", "Total", "Estado Pago", "Fecha", "PacienteID"};
        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        tabla = new JTable(modelo);
        tabla.setAutoCreateRowSorter(true);
        tabla.removeColumn(tabla.getColumnModel().getColumn(7)); 
        add(new JScrollPane(tabla), BorderLayout.CENTER);

   
        btnBuscar.addActionListener(e -> cargarDatos(txtFiltro.getText().trim()));
        btnRefrescar.addActionListener(e -> cargarDatos(""));
        btnEliminar.addActionListener(e -> eliminarSeleccionado());
        btnEditar.addActionListener(e -> editarSeleccionado());
        btnRegresar.addActionListener(e -> {
            dispose();
            if ("admin".equalsIgnoreCase(rolUsuario)) {
                new MenuPrincipal().setVisible(true); // o MenuAdmin
            } else if ("recepcionista".equalsIgnoreCase(rolUsuario)) {
                new Menu2().setVisible(true);
            } else {
               
                new MenuPrincipal().setVisible(true);
            }
        });

    }

    private Connection getConn() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

   
    private void cargarDatos(String filtro) {
        modelo.setRowCount(0);
     String sql =
    "SELECT s.id AS sid, p.nombre, p.apellido, s.analisis, s.total, s.estado_pago, s.fecha, p.id AS pid " +
    "FROM solicitudes s " +
    "LEFT JOIN pacientes p ON s.id_paciente = p.id ";

if (filtro != null && !filtro.isEmpty()) {
    
    sql += "WHERE p.nombre LIKE ? OR p.apellido LIKE ? OR s.analisis LIKE ? ";
}

sql += "ORDER BY s.fecha DESC";

        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {

            if (filtro != null && !filtro.isEmpty()) {
                String f = "%" + filtro + "%";
                ps.setString(1, f);
                ps.setString(2, f);
                ps.setString(3, f);
            }

            ResultSet rs = ps.executeQuery();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            while (rs.next()) {
                modelo.addRow(new Object[]{
                        rs.getInt("sid"),
                        rs.getString("nombre"),
                        rs.getString("apellido"),
                        rs.getString("analisis"),
                        rs.getDouble("total"),
                        rs.getString("estado_pago"),
                        rs.getTimestamp("fecha") == null ? "" : sdf.format(rs.getTimestamp("fecha")),
                        rs.getInt("pid")
                });
            }

        } catch (SQLException ex) {
            mostrarError("Error al cargar datos: " + ex.getMessage());
        }
    }

   
  
private void eliminarSeleccionado() {
    int fila = tabla.getSelectedRow();
    if (fila == -1) {
        JOptionPane.showMessageDialog(this, "Selecciona una solicitud para eliminar.");
        return;
    }
    int modelRow = tabla.convertRowIndexToModel(fila);
    int idSolicitud = (int) modelo.getValueAt(modelRow, 0); 

    int resp = JOptionPane.showConfirmDialog(this,
            "¿Seguro que quieres eliminar la solicitud #" + idSolicitud + "? (Se eliminarán resultados asociados)",
            "Confirmar eliminación", JOptionPane.YES_NO_OPTION);
    if (resp != JOptionPane.YES_OPTION) return;

    try (Connection c = getConn()) {
   
        c.setAutoCommit(false); 

        try (PreparedStatement psR = c.prepareStatement("DELETE FROM resultados WHERE id_solicitud = ?")) {
            psR.setInt(1, idSolicitud);
            psR.executeUpdate();
        }

        try (PreparedStatement psS = c.prepareStatement("DELETE FROM solicitudes WHERE id = ?")) {
            psS.setInt(1, idSolicitud);
            int r = psS.executeUpdate();
            
            if (r > 0) {
               
                c.commit(); 
                JOptionPane.showMessageDialog(this, "Solicitud y resultados asociados eliminados correctamente.");
                cargarDatos("");
            } else {
                
                c.rollback(); 
                mostrarError("No se pudo eliminar la solicitud.");
            }
        }

    } catch (SQLException ex) {
        
        mostrarError("Error al eliminar: " + ex.getMessage());
    }
}

    // --- EDITAR ---
    private void editarSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona una solicitud para editar.");
            return;
        }
        int modelRow = tabla.convertRowIndexToModel(fila);

        int idSolicitud = (int) modelo.getValueAt(modelRow, 0);
        int idPaciente = (int) modelo.getValueAt(modelRow, 7);
        String nombre = (String) modelo.getValueAt(modelRow, 1);
        String apellido = (String) modelo.getValueAt(modelRow, 2);
        String analisis = (String) modelo.getValueAt(modelRow, 3);
        double total = (double) modelo.getValueAt(modelRow, 4);
        String estado = (String) modelo.getValueAt(modelRow, 5);

        JTextField txtNombre = new JTextField(nombre);
        JTextField txtApellido = new JTextField(apellido);
        JTextArea txtAnalisis = new JTextArea(analisis, 5, 30);
        JTextField txtTotal = new JTextField(String.valueOf(total));
        JComboBox<String> cbEstado = new JComboBox<>(new String[]{"Pendiente", "Pagado"});
        cbEstado.setSelectedItem(estado);

        JPanel panel = new JPanel(new BorderLayout(5, 5));
        JPanel datos = new JPanel(new GridLayout(2, 2, 5, 5));
        datos.add(new JLabel("Nombre:"));
        datos.add(txtNombre);
        datos.add(new JLabel("Apellido:"));
        datos.add(txtApellido);
        panel.add(datos, BorderLayout.NORTH);

        JPanel analisisPanel = new JPanel(new BorderLayout());
        analisisPanel.add(new JLabel("Análisis:"), BorderLayout.NORTH);
        analisisPanel.add(new JScrollPane(txtAnalisis), BorderLayout.CENTER);
        panel.add(analisisPanel, BorderLayout.CENTER);

        JPanel totalPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        totalPanel.add(new JLabel("Total:"));
        totalPanel.add(txtTotal);
        totalPanel.add(new JLabel("Estado de pago:"));
        totalPanel.add(cbEstado);
        panel.add(totalPanel, BorderLayout.SOUTH);

        int op = JOptionPane.showConfirmDialog(this, panel, "Editar solicitud #" + idSolicitud,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (op != JOptionPane.OK_OPTION) return;

        try (Connection c = getConn()) {
            c.setAutoCommit(false);

            try (PreparedStatement psP = c.prepareStatement(
                    "UPDATE pacientes SET nombre = ?, apellido = ? WHERE id = ?")) {
                psP.setString(1, txtNombre.getText().trim());
                psP.setString(2, txtApellido.getText().trim());
                psP.setInt(3, idPaciente);
                psP.executeUpdate();
            }

            try (PreparedStatement psS = c.prepareStatement(
                    "UPDATE solicitudes SET analisis = ?, total = ?, estado_pago = ? WHERE id = ?")) {
                psS.setString(1, txtAnalisis.getText().trim());
                psS.setDouble(2, Double.parseDouble(txtTotal.getText().trim()));
                psS.setString(3, (String) cbEstado.getSelectedItem());
                psS.setInt(4, idSolicitud);
                psS.executeUpdate();
            }

            c.commit();
            JOptionPane.showMessageDialog(this, "Solicitud actualizada correctamente.");
            cargarDatos("");

        } catch (SQLException ex) {
            mostrarError("Error al actualizar: " + ex.getMessage());
        } catch (NumberFormatException nfe) {
            mostrarError("El total ingresado no es válido.");
        }
    }

    
    private void mostrarError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
        System.err.println(msg);
    }
}

