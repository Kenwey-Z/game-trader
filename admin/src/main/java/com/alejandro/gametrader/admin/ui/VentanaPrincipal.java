package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Panel único del administrador: un menú lateral con botones grandes para cada sección (Servidor, Tickets,
 * Desbloqueos y Administración) y, a la derecha, la sección elegida. Administración tiene las pestañas de siempre: usuarios,
 * anuncios e informes.
 */
public class VentanaPrincipal extends JFrame {

    private static final Dimension TAMANO_BOTON = new Dimension(190, 56);

    private final CardLayout tarjetas = new CardLayout();
    private final JPanel secciones = new JPanel(tarjetas);
    private final ButtonGroup grupoMenu = new ButtonGroup();
    private final JPanel menu = new JPanel();

    public VentanaPrincipal(ConexionBD conexion, Usuario admin) {
        super(Textos.t("app.titulo"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Menú lateral: el título, una sección por botón y, abajo, quién ha entrado y cerrar sesión
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
        menu.setBackground(UIManager.getColor("Panel.background").darker());
        JLabel titulo = new JLabel(Textos.t("app.titulo.corto"));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(titulo);
        menu.add(Box.createVerticalStrut(20));

        JTabbedPane administracion = new JTabbedPane();
        administracion.addTab(Textos.t("pestana.usuarios"), new PanelUsuarios(conexion, admin));
        administracion.addTab(Textos.t("pestana.anuncios"), new PanelAnuncios(conexion, admin));
        administracion.addTab(Textos.t("pestana.informes"), new PanelInformes(conexion));

        anadirSeccion("servidor", "menu.servidor", new PanelServidor(conexion.configuracion()));
        anadirSeccion("tickets", "menu.tickets", new PanelTickets(conexion, admin));
        anadirSeccion("desbloqueos", "menu.desbloqueos", new PanelDesbloqueos(conexion, admin));
        anadirSeccion("registro", "menu.registro", new PanelRegistro(conexion, admin));
        anadirSeccion("administracion", "menu.administracion", administracion);

        menu.add(Box.createVerticalGlue());
        JLabel sesion = new JLabel("<html>" + admin.nombre() + "<br>" + admin.email() + "</html>");
        sesion.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(sesion);
        menu.add(Box.createVerticalStrut(8));
        JButton cerrar = new JButton(Textos.t("comun.cerrar.sesion"));
        cerrar.setAlignmentX(Component.LEFT_ALIGNMENT);
        cerrar.addActionListener(e -> {
            new VentanaLogin(conexion).setVisible(true);
            dispose();
        });
        menu.add(cerrar);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(menu, BorderLayout.WEST);
        contenido.add(secciones, BorderLayout.CENTER);
        setContentPane(contenido);
        setMinimumSize(new Dimension(1100, 640));
        setSize(1280, 760);
        setLocationRelativeTo(null);
    }

    // Un botón grande del menú que enseña su sección. El primero que se añade es el que se ve al entrar
    private void anadirSeccion(String nombre, String claveTexto, Component panel) {
        secciones.add(panel, nombre);
        JToggleButton boton = new JToggleButton(Textos.t(claveTexto));
        boton.setFont(boton.getFont().deriveFont(Font.BOLD, 15f));
        boton.setHorizontalAlignment(JToggleButton.LEFT);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(TAMANO_BOTON);
        boton.setPreferredSize(TAMANO_BOTON);
        boton.addActionListener(e -> tarjetas.show(secciones, nombre));
        grupoMenu.add(boton);
        if (grupoMenu.getButtonCount() == 1) boton.setSelected(true);
        menu.add(boton);
        menu.add(Box.createVerticalStrut(8));
    }
}
