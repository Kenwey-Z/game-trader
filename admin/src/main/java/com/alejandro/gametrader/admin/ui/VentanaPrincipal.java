package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.SesionGuardada;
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
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Panel único del administrador: un menú lateral oscuro con un botón por sección (Servidor, Tickets, Desbloqueos,
 * Registro y Administración) y, a la derecha, la sección elegida. Administración tiene las pestañas de siempre:
 * usuarios, anuncios e informes.
 */
public class VentanaPrincipal extends JFrame {

    private static final Dimension TAMANO_BOTON = new Dimension(200, 46);
    private static final Color TEXTO_MENU = new Color(0xA4A4AC);

    private final CardLayout tarjetas = new CardLayout();
    private final JPanel secciones = new JPanel(tarjetas);
    private final ButtonGroup grupoMenu = new ButtonGroup();
    private final JPanel menu = new JPanel();

    public VentanaPrincipal(ConexionBD conexion, Usuario admin, SesionGuardada sesion) {
        super(Textos.t("app.titulo"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Menú lateral: el título, una sección por botón y, abajo, quién ha entrado y cerrar sesión
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));
        menu.setBackground(Estilo.NEGRO);
        JLabel titulo = new JLabel(Textos.t("app.titulo.corto"));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(Color.WHITE);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        menu.add(titulo);
        JLabel subtitulo = new JLabel(Textos.t("menu.subtitulo"));
        subtitulo.setForeground(TEXTO_MENU);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitulo.setBorder(BorderFactory.createEmptyBorder(2, 10, 0, 0));
        menu.add(subtitulo);
        menu.add(Box.createVerticalStrut(26));

        JTabbedPane administracion = new JTabbedPane();
        administracion.setBorder(BorderFactory.createEmptyBorder(6, 6, 0, 6));
        administracion.addTab(Textos.t("pestana.usuarios"), new PanelUsuarios(conexion, admin));
        administracion.addTab(Textos.t("pestana.anuncios"), new PanelAnuncios(conexion, admin));
        administracion.addTab(Textos.t("pestana.informes"), new PanelInformes(conexion));

        anadirSeccion("servidor", "menu.servidor", new PanelServidor(conexion.configuracion()));
        anadirSeccion("tickets", "menu.tickets", new PanelTickets(conexion, admin));
        anadirSeccion("desbloqueos", "menu.desbloqueos", new PanelDesbloqueos(conexion, admin));
        anadirSeccion("portadas", "menu.portadas", new PanelPortadas(conexion, admin));
        anadirSeccion("registro", "menu.registro", new PanelRegistro(conexion, admin));
        anadirSeccion("administracion", "menu.administracion", administracion);

        menu.add(Box.createVerticalGlue());
        JLabel nombre = new JLabel(admin.nombre());
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD));
        nombre.setForeground(Color.WHITE);
        JLabel email = new JLabel(admin.email());
        email.setForeground(TEXTO_MENU);
        for (JLabel etiqueta : new JLabel[]{nombre, email}) {
            etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
            etiqueta.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
            menu.add(etiqueta);
        }
        menu.add(Box.createVerticalStrut(10));
        JButton cerrar = new JButton(Textos.t("comun.cerrar.sesion"));
        cerrar.setAlignmentX(Component.LEFT_ALIGNMENT);
        cerrar.putClientProperty("FlatLaf.style",
                "background: #2A2A2F; foreground: #FFFFFF; hoverBackground: #34343A; borderColor: #34343A; arc: 10");
        cerrar.addActionListener(e -> {
            // Cerrar sesión también olvida la sesión guardada: la próxima vez pedirá la contraseña
            sesion.borrar();
            new VentanaLogin(conexion, sesion).setVisible(true);
            dispose();
        });
        menu.add(cerrar);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(menu, BorderLayout.WEST);
        contenido.add(secciones, BorderLayout.CENTER);
        setContentPane(contenido);
        setMinimumSize(new Dimension(1100, 660));
        setSize(1320, 800);
        setLocationRelativeTo(null);
    }

    // Un botón del menú que enseña su sección. El primero que se añade es el que se ve al entrar
    private void anadirSeccion(String nombre, String claveTexto, Component panel) {
        secciones.add(panel, nombre);
        JToggleButton boton = new JToggleButton(Textos.t(claveTexto));
        boton.setFont(boton.getFont().deriveFont(Font.BOLD, 14.5f));
        boton.setHorizontalAlignment(JToggleButton.LEFT);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(TAMANO_BOTON);
        boton.setPreferredSize(TAMANO_BOTON);
        boton.setFocusPainted(false);
        boton.putClientProperty("JButton.buttonType", "borderless");
        boton.putClientProperty("FlatLaf.style",
                "foreground: #A4A4AC; selectedForeground: #FFFFFF; toolbar.selectedBackground: #2A2A2F; "
                        + "toolbar.hoverBackground: #222227; toolbar.pressedBackground: #34343A; arc: 12; margin: 0,12,0,12");
        boton.addActionListener(e -> tarjetas.show(secciones, nombre));
        grupoMenu.add(boton);
        if (grupoMenu.getButtonCount() == 1) boton.setSelected(true);
        menu.add(boton);
        menu.add(Box.createVerticalStrut(4));
    }
}
