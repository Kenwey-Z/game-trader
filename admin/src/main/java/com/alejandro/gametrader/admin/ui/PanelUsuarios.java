package com.alejandro.gametrader.admin.ui;

import java.time.LocalDateTime;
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
            new ModeloTabla.Columna<>("columna.sancion", String.class, u -> DialogoSancion.resumen(u, LocalDateTime.now()))));
    private final JTable tabla = modelo.crearTabla();
    private final JTextField campoBuscar = new JTextField(22);
    private final JButton botonSancionar = Estilo.peligro(new JButton(Textos.t("usuarios.sancionar")));
    private final JButton botonQuitar = new JButton(Textos.t("usuarios.quitar.sancion"));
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
        acciones.add(botonSancionar);
        acciones.add(botonQuitar);
        pie.add(estado, BorderLayout.WEST);
        pie.add(acciones, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        botonBuscar.addActionListener(e -> cargar());
        campoBuscar.addActionListener(e -> cargar());
        botonSancionar.addActionListener(e -> sancionar());
        botonQuitar.addActionListener(e -> quitarSancion());
        botonVer.addActionListener(e -> verUsuario());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) verUsuario();
            }
        });
        cargar();
        RecargaAutomatica.activar(this, tabla, this::cargar);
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

    // El usuario elegido en la tabla, o null (con un aviso) si no hay ninguno o es administrador
    private Usuario elegido() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("usuarios.elige"));
            return null;
        }
        Usuario usuario = modelo.fila(tabla.convertRowIndexToModel(fila));
        if (usuario.esAdmin()) {
            Avisos.informacion(this, Textos.t("usuarios.no.admin"));
            return null;
        }
        return usuario;
    }

    private void sancionar() {
        Usuario usuario = elegido();
        if (usuario == null) return;
        DialogoSancion.pedir(this, "@" + usuario.nombreUsuario()).ifPresent(s -> ejecutar(
                () -> usuarios.sancionar(usuario.id(), s.tipo(), s.hasta(), s.motivo(), admin.id())));
    }

    private void quitarSancion() {
        Usuario usuario = elegido();
        if (usuario == null) return;
        var tipo = DialogoSancion.elegirQuitar(this, usuario, LocalDateTime.now());
        if (tipo != null) ejecutar(() -> usuarios.quitarSancion(usuario.id(), tipo, admin.id()));
    }

    private void ejecutar(DialogoAnuncio.AccionBD accion) {
        ocupado(true);
        Avisos.enSegundoPlano(() -> {
            accion.hacer();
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
        botonSancionar.setEnabled(!siONo);
        botonQuitar.setEnabled(!siONo);
        if (siONo) estado.setText(Textos.t("comun.cargando"));
    }

    private void mostrarError(Exception e) {
        ocupado(false);
        estado.setText(" ");
        Avisos.error(this, Avisos.mensajeDe(e));
    }
}
