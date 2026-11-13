package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Ventana de acceso: solo entra un usuario con rol ADMIN, con su email y su contraseña de la app */
public class VentanaLogin extends JFrame {

    private final ConexionBD conexion;
    private final JTextField campoEmail = new JTextField(24);
    private final JPasswordField campoContrasena = new JPasswordField(24);
    private final JButton botonEntrar = new JButton(Textos.t("login.entrar"));
    private final JLabel textoError = new JLabel(" ");

    public VentanaLogin(ConexionBD conexion) {
        super(Textos.t("app.titulo"));
        this.conexion = conexion;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 0, 4, 0);

        JLabel titulo = new JLabel(Textos.t("login.titulo"));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        panel.add(titulo, g);
        panel.add(new JLabel(Textos.t("login.explicacion")), g);
        g.insets = new Insets(14, 0, 2, 0);
        panel.add(new JLabel(Textos.t("login.email")), g);
        g.insets = new Insets(2, 0, 4, 0);
        panel.add(campoEmail, g);
        panel.add(new JLabel(Textos.t("login.contrasena")), g);
        panel.add(campoContrasena, g);
        textoError.setForeground(new Color(0xB3261E));
        panel.add(textoError, g);
        g.insets = new Insets(10, 0, 0, 0);
        panel.add(botonEntrar, g);

        botonEntrar.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(botonEntrar);
        setContentPane(panel);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void entrar() {
        String email = campoEmail.getText().trim();
        String contrasena = new String(campoContrasena.getPassword());
        if (email.isEmpty() || contrasena.isEmpty()) {
            textoError.setText(Textos.t("login.error.campos"));
            return;
        }
        botonEntrar.setEnabled(false);
        textoError.setText(Textos.t("comun.cargando"));
        Avisos.enSegundoPlano(
                () -> new UsuarioDAO(conexion).iniciarSesion(email, contrasena),
                admin -> {
                    botonEntrar.setEnabled(true);
                    if (admin.isEmpty()) {
                        textoError.setText(Textos.t("login.error.credenciales"));
                        campoContrasena.setText("");
                        return;
                    }
                    new VentanaPrincipal(conexion, admin.get()).setVisible(true);
                    dispose();
                },
                error -> {
                    botonEntrar.setEnabled(true);
                    textoError.setText(" ");
                    Avisos.error(this, Avisos.mensajeDe(error));
                });
    }
}
