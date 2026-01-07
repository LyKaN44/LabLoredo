package sl;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class MenuPrincipal extends JFrame {
    public MenuPrincipal() {
        setTitle("Sistema de Laboratorio Clínico");
        //setSize(400, 300);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        
        JButton btnPanel = new JButton("Panel de Administracion");
        JButton btnInventario = new JButton("Inventario");
        JButton btnAnalisis = new JButton("Analisis");
        JButton btnSalir = new JButton("Salir");

       
       btnPanel.addActionListener(e -> {
            dispose(); 
            new PanelA("admin").setVisible(true); 
        });
        
        btnInventario.addActionListener(e -> {
            dispose(); 
            new Inventario().setVisible(true); 
        });
        
        btnAnalisis.addActionListener(e-> {
            dispose(); 
            new Analisis().setVisible(true); 
        });
        
        btnSalir.addActionListener(e -> {
            dispose(); 
            new Login().setVisible(true); 
        });
        

        setLayout(new GridLayout(4, 1, 10, 10));       
        add(btnPanel);
        add(btnInventario);
        add(btnAnalisis);
        add(btnSalir);
        
    }
}
