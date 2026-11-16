package com.alejandro.gametrader.admin.ui;

import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import javax.swing.SwingUtilities;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Pestaña de usuarios: buscarlos, ver cuántos anuncios tienen y bloquearlos o desbloquearlos */
public class PanelUsuarios extends JPanel {

    private final ConexionBD conexion;
    private final Usuario admin;
    private final UsuarioDAO usuarios;
    private final JButton botonVer = Estilo.principal(new JButton(Textos.t("usuarios.ver")));
    private final ModeloTabla<Usuario> modelo = new ModeloTabla<>(List.of(
            new ModeloTabla.Columna<>("columna.id", Long.class, Usuario::id),
            new ModeloTabla.Columna<>("columna.nombre", String.class, Usuario::nombre),
            new ModeloTabla.Columna<>("columna.usuario", String.class, u -> "@" + u.nombreUsuario()),
            new ModeloTabla.Columna<>("columna.email", String.class, Usuario::email),
            new ModeloTabla.Columna<>("columna.ciudad", String.class, Usuario::ciudad),
            new ModeloTabla.Columna<>("columna.rol", String.class, Usuario::rol),
            new ModeloTabla.Columna<>("columna.anuncios", Integer.class, Usuario::anuncios),
            new ModeloTabla.Columna<>("columna.registro", String.class, u -> Avisos.fecha(u.fechaRegistro())),
            new ModeloTabla.Columna<>("columna.bloqueado", String.class, u -> Textos.t(u.bloqueado() ? "comun.si" : "comun.no"))));
    private final JTable tabla = modelo.crearTabla();
    private final JTextField campoBuscar = new JTextField(22);
    private final JButton botonBloquear = Estilo.peligro(new JButton(Textos.t("usuarios.bloquear")));
    private final JButton botonDesbloquear = new JButton(Textos.t("usuarios.desbloquear"));
    private final JLabel estado = new JLabel(" ");

    public PanelUsuarios(ConexionBD conexion, Usuario admin) {
        super(new BorderLayout(0, 8));
        this.conexion = conexion;
        this.admin = admin;
        this.usuarios = new UsuarioDAO(conexion);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        campoBuscar.putClientProperty("JTextField.placeholderText", Textos.t("usuarios.buscar"));
        JButton botonBuscar = new JButton(Textos.t("comun.buscar"));
        busqueda.add(campoBuscar);
        busqueda.add(botonBuscar);
        add(busqueda, BorderLayout.NORTH);

        add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acciones.add(botonVer);
        acciones.add(botonBloquear);
        acciones.add(botonDesbloquear);
        pie.add(estado, BorderLayout.WEST);
        pie.add(acciones, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        botonBuscar.addActionListener(e -> cargar());
        campoBuscar.addActionListener(e -> cargar());
        botonBloquear.addActionListener(e -> cambiarBloqueo(true));
        botonDesbloquear.addActionListener(e -> cambiarBloqueo(false));
        botonVer.addActionListener(e -> verUsuario());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) verUsuario();
            }
        });
        cargar();
    }

    private void cargar() {
        String texto = campoBuscar.getText();
        ocupado(true);
        Avisos.enSegundoPlano(() -> usuarios.listar(texto), lista -> {
            modelo.cambiarFilas(lista);
            ocupado(false);
            estado.setText(lista.isEmpty() ? Textos.t("comun.sin.resultados") : Textos.t("comun.resultados", lista.size()));
        }, this::mostrarError);
    }

    private void cambiarBloqueo(boolean bloquear) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("usuarios.elige"));
            return;
        }
        Usuario usuario = modelo.fila(tabla.convertRowIndexToModel(fila));
        if (usuario.esAdmin()) {
            Avisos.informacion(this, Textos.t("usuarios.no.admin"));
            return;
        }
        String pregunta = Textos.t(bloquear ? "usuarios.confirmar.bloquear" : "usuarios.confirmar.desbloquear", usuario.nombre());
        String motivo = Avisos.pedirMotivo(this, pregunta);
        if (motivo == null) return;
        ocupado(true);
        Avisos.enSegundoPlano(() -> {
            usuarios.cambiarBloqueo(usuario.id(), bloquear, admin.id(), motivo);
            return null;
        }, nada -> cargar(), this::mostrarError);
    }

    // Abre la ficha del usuario elegido: sus datos, sus anuncios y su historial de moderación
    private void verUsuario() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("usuarios.elige"));
            return;
        }
        Usuario usuario = modelo.fila(tabla.convertRowIndexToModel(fila));
        new DialogoUsuario(SwingUtilities.getWindowAncestor(this), conexion, admin, usuario.id(), this::cargar).setVisible(true);
    }

    private void ocupado(boolean siONo) {
        botonBloquear.setEnabled(!siONo);
        botonDesbloquear.setEnabled(!siONo);
        if (siONo) estado.setText(Textos.t("comun.cargando"));
    }

    private void mostrarError(Exception e) {
        ocupado(false);
        estado.setText(" ");
        Avisos.error(this, Avisos.mensajeDe(e));
    }
}
