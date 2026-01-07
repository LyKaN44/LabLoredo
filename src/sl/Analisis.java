package sl;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class Analisis extends JFrame {
    private JTable tablaAnalisis;
    private DefaultTableModel modelo;
    private JTextField txtNombre, txtPrecio;
    private JButton btnAgregar, btnEditar, btnEliminar, btnActualizar, btnRegresar;

    public Analisis() {
        setTitle("Gestión de Análisis");
        //setSize(700, 400);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        
        modelo = new DefaultTableModel(new String[]{"ID", "Nombre", "Precio"}, 0);
        tablaAnalisis = new JTable(modelo);
        JScrollPane scroll = new JScrollPane(tablaAnalisis);
        add(scroll, BorderLayout.CENTER);

        
        JPanel panelForm = new JPanel(new GridLayout(2, 2, 5, 5));
        txtNombre = new JTextField();
        txtPrecio = new JTextField();
        panelForm.add(new JLabel("Nombre:"));
        panelForm.add(txtNombre);
        panelForm.add(new JLabel("Precio:"));
        panelForm.add(txtPrecio);
        add(panelForm, BorderLayout.NORTH);

      
        JPanel panelBotones = new JPanel();
        btnAgregar = new JButton("Agregar");
        btnEditar = new JButton("Editar");
        btnEliminar = new JButton("Eliminar");
        btnActualizar = new JButton("Actualizar");
        btnRegresar = new JButton("Regresar");

        panelBotones.add(btnAgregar);
        panelBotones.add(btnEditar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnActualizar);
        panelBotones.add(btnRegresar);
        add(panelBotones, BorderLayout.SOUTH);

        
        btnAgregar.addActionListener(e -> agregarAnalisis());
        btnEditar.addActionListener(e -> editarAnalisis());
        btnEliminar.addActionListener(e -> eliminarAnalisis());
        btnActualizar.addActionListener(e -> cargarDatos());
        btnRegresar.addActionListener(e -> {
            dispose();
            new MenuPrincipal().setVisible(true); 
        });

 
        tablaAnalisis.getSelectionModel().addListSelectionListener(e -> {
            int fila = tablaAnalisis.getSelectedRow();
            if (fila >= 0) {
                txtNombre.setText(tablaAnalisis.getValueAt(fila, 1).toString());
                txtPrecio.setText(tablaAnalisis.getValueAt(fila, 2).toString());
            }
        });

        cargarDatos();
    }

    private Connection conectar() throws SQLException {
  
    String url = "jdbc:mysql://localhost:3306/laboratorio";
    String user = "root";
    String pass = "";

    return DriverManager.getConnection(url, user, pass); 
}

    private void cargarDatos() {
        modelo.setRowCount(0);
        try (Connection con = conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM analisis")) {
            while (rs.next()) {
                modelo.addRow(new Object[]{
                    rs.getInt("id"), rs.getString("nombre"), rs.getDouble("precio")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar: " + e.getMessage());
        }
    }

    private void agregarAnalisis() {
        String nombre = txtNombre.getText();
        String precio = txtPrecio.getText();
        if (nombre.isEmpty() || precio.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Completa todos los campos.");
            return;
        }
        try (Connection con = conectar();
             PreparedStatement ps = con.prepareStatement("INSERT INTO analisis (nombre, precio) VALUES (?, ?)")) {
            ps.setString(1, nombre);
            ps.setDouble(2, Double.parseDouble(precio));
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Análisis agregado correctamente.");
            cargarDatos();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al agregar: " + e.getMessage());
        }
    }

    private void editarAnalisis() {
        int fila = tablaAnalisis.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un análisis para editar.");
            return;
        }

        int id = (int) tablaAnalisis.getValueAt(fila, 0);
        String nombre = txtNombre.getText();
        String precio = txtPrecio.getText();

        try (Connection con = conectar();
             PreparedStatement ps = con.prepareStatement("UPDATE analisis SET nombre=?, precio=? WHERE id=?")) {
            ps.setString(1, nombre);
            ps.setDouble(2, Double.parseDouble(precio));
            ps.setInt(3, id);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Análisis actualizado correctamente.");
            cargarDatos();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al editar: " + e.getMessage());
        }
    }

    private void eliminarAnalisis() {
        int fila = tablaAnalisis.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un análisis para eliminar.");
            return;
        }

        int id = (int) tablaAnalisis.getValueAt(fila, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "¿Seguro que quieres eliminarlo?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = conectar();
             PreparedStatement ps = con.prepareStatement("DELETE FROM analisis WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Análisis eliminado correctamente.");
            cargarDatos();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al eliminar: " + e.getMessage());
        }
    }

   
}

