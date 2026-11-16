package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.SesionGuardada;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Instant;

/**
 * Ventana de acceso: solo entra un usuario con rol ADMIN, con su email y su contraseña de la app. Si se marca
 * "mantener la sesión", el panel no vuelve a pedirla durante 3 días.
 */
public class VentanaLogin extends JFrame {

    private final ConexionBD conexion;
    private final SesionGuardada sesion;
    private final JTextField campoEmail = new JTextField(26);
    private final JPasswordField campoContrasena = new JPasswordField(26);
    private final JCheckBox mantenerSesion = new JCheckBox(Textos.t("login.mantener"), true);
    private final JButton botonEntrar = Estilo.principal(new JButton(Textos.t("login.entrar")));
    private final JLabel textoError = new JLabel(" ");

    public VentanaLogin(ConexionBD conexion, SesionGuardada sesion) {
        super(Textos.t("app.titulo"));
        this.conexion = conexion;
        this.sesion = sesion;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Una tarjeta blanca centrada sobre el fondo gris, como las pantallas de la app
        JPanel tarjeta = Estilo.tarjeta(new JPanel(new GridBagLayout()), 28);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 4, 0);

        JLabel marca = new JLabel(Textos.t("app.titulo.corto"));
        marca.setForeground(Estilo.GRIS_TEXTO);
        marca.setFont(marca.getFont().deriveFont(Font.BOLD));
        tarjeta.add(marca, g);
        JLabel titulo = new JLabel(Textos.t("login.titulo"));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        tarjeta.add(titulo, g);
        JLabel explicacion = new JLabel(Textos.t("login.explicacion"));
        explicacion.setForeground(Estilo.GRIS_TEXTO);
        tarjeta.add(explicacion, g);
        g.insets = new Insets(18, 0, 4, 0);
        tarjeta.add(new JLabel(Textos.t("login.email")), g);
        g.insets = new Insets(0, 0, 4, 0);
        tarjeta.add(campoEmail, g);
        g.insets = new Insets(10, 0, 4, 0);
        tarjeta.add(new JLabel(Textos.t("login.contrasena")), g);
        g.insets = new Insets(0, 0, 4, 0);
        tarjeta.add(campoContrasena, g);
        campoContrasena.putClientProperty("JPasswordField.showRevealButton", true);
        g.insets = new Insets(8, 0, 0, 0);
        mantenerSesion.setOpaque(false);
        tarjeta.add(mantenerSesion, g);
        textoError.setForeground(Estilo.ROJO);
        tarjeta.add(textoError, g);
        g.insets = new Insets(10, 0, 0, 0);
        botonEntrar.setFont(botonEntrar.getFont().deriveFont(Font.BOLD, 14f));
        tarjeta.add(botonEntrar, g);

        JPanel fondo = new JPanel(new GridBagLayout());
        fondo.setBorder(BorderFactory.createEmptyBorder(36, 44, 36, 44));
        fondo.add(tarjeta);

        botonEntrar.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(botonEntrar);
        setContentPane(fondo);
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
        boolean recordar = mantenerSesion.isSelected();
        Avisos.enSegundoPlano(
                () -> new UsuarioDAO(conexion).iniciarSesion(email, contrasena),
                admin -> {
                    botonEntrar.setEnabled(true);
                    if (admin.isEmpty()) {
                        textoError.setText(Textos.t("login.error.credenciales"));
                        campoContrasena.setText("");
                        return;
                    }
                    if (recordar) sesion.guardar(admin.get().id(), Instant.now()); else sesion.borrar();
                    new VentanaPrincipal(conexion, admin.get(), sesion).setVisible(true);
                    dispose();
                },
                error -> {
                    botonEntrar.setEnabled(true);
                    textoError.setText(" ");
                    Avisos.error(this, Avisos.mensajeDe(error));
                });
    }
}
