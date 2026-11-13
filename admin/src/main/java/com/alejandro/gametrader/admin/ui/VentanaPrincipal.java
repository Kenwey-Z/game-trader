package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

/** Ventana principal: una pestaña para los usuarios, otra para los anuncios y otra para los informes */
public class VentanaPrincipal extends JFrame {

    public VentanaPrincipal(ConexionBD conexion, Usuario admin) {
        super(Textos.t("app.titulo"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBorder(BorderFactory.createEmptyBorder(10, 14, 6, 14));
        JLabel titulo = new JLabel(Textos.t("app.titulo"));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));
        cabecera.add(titulo, BorderLayout.WEST);
        JPanel sesion = new JPanel();
        sesion.add(new JLabel(admin.nombre() + " · " + admin.email()));
        JButton cerrar = new JButton(Textos.t("comun.cerrar.sesion"));
        cerrar.addActionListener(e -> {
            new VentanaLogin(conexion).setVisible(true);
            dispose();
        });
        sesion.add(cerrar);
        cabecera.add(sesion, BorderLayout.EAST);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab(Textos.t("pestana.usuarios"), new PanelUsuarios(conexion));
        pestanas.addTab(Textos.t("pestana.anuncios"), new PanelAnuncios(conexion));
        pestanas.addTab(Textos.t("pestana.informes"), new PanelInformes(conexion));

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(pestanas, BorderLayout.CENTER);
        setContentPane(contenido);
        setMinimumSize(new Dimension(900, 560));
        setSize(1100, 680);
        setLocationRelativeTo(null);
    }
}
