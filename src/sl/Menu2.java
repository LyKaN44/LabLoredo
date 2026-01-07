package sl;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;

public class Menu2 extends JFrame {
    public Menu2() {
        setTitle("Sistema de Laboratorio Clínico");
        //setSize(400, 300);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        
        JButton btnPanel = new JButton("Gestion de solicitudes");
        JButton btnInventario = new JButton("Panel de clientes");
        JButton btnResultados = new JButton("Resultados");
       JButton btnCierre = new JButton("Cierre de caja");
        JButton btnSalir = new JButton("Salir");

       
        btnPanel.addActionListener(e -> {
            dispose();
                    new GestionSolicitudes().setVisible(true);
                });
        btnInventario.addActionListener(e -> {
            dispose();
            new PanelA("recepcionista").setVisible(true);
                });
        btnResultados.addActionListener(e -> {
            dispose();
            new PanelResultados().setVisible(true);
                });
        btnCierre.addActionListener(e -> {
            dispose();
            new CierreCaja().setVisible(true);
                });
        btnSalir.addActionListener(e -> {
            dispose();
            new Login().setVisible(true);
                });
        this.dispose();

        setLayout(new GridLayout(4, 1, 10, 10));       
        add(btnPanel);
        add(btnInventario);
        add(btnResultados);
        add(btnCierre);
        add(btnSalir);
    }
}


