package com.alejandro.gametrader.admin.ui;

import java.time.LocalDateTime;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.AnuncioDAO;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.RegistroDAO;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import com.alejandro.gametrader.admin.modelo.Anuncio;
import com.alejandro.gametrader.admin.modelo.EntradaRegistro;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;

/**
 * Ficha de un usuario: sus datos, sus anuncios (doble clic para abrir uno) y su historial de moderación (bloqueos,
 * desbloqueos y lo que se ha hecho con sus anuncios). Desde aquí se le sanciona o se le quita la sanción.
 */
public class DialogoUsuario extends JDialog {

    private final ConexionBD conexion;
    private final Usuario admin;
    private final long usuarioId;
    private final UsuarioDAO usuarios;
    private final AnuncioDAO anuncios;
    private final RegistroDAO registro;
    private final Runnable alCambiar;
    private boolean cambiado;
    private Usuario usuario;

    private final JLabel cabecera = new JLabel(Textos.t("comun.cargando"));
    private final JPanel datos = new JPanel(new GridBagLayout());
    private final JButton botonSancionar = Estilo.peligro(new JButton(Textos.t("usuarios.sancionar")));
    private final JButton botonQuitar = new JButton(Textos.t("usuarios.quitar.sancion"));
    private final ModeloTabla<Anuncio> modeloAnuncios = new ModeloTabla<>(List.of(
            new ModeloTabla.Columna<>("columna.id", Long.class, Anuncio::id),
            new ModeloTabla.Columna<>("columna.titulo", String.class, Anuncio::titulo),
            new ModeloTabla.Columna<>("columna.plataforma", String.class, Anuncio::plataforma),
            new ModeloTabla.Columna<>("columna.precio", BigDecimal.class, Anuncio::precio),
            new ModeloTabla.Columna<>("columna.estado", String.class, a -> Textos.t("estado." + a.estado())),
            new ModeloTabla.Columna<>("columna.publicado", String.class, a -> Avisos.fecha(a.fechaPublicacion()))));
    private final ModeloTabla<EntradaRegistro> modeloHistorial = PanelRegistro.modeloTabla();
    private final JTable tablaAnuncios = modeloAnuncios.crearTabla();
    private final JTable tablaHistorial = modeloHistorial.crearTabla();

    public DialogoUsuario(Window padre, ConexionBD conexion, Usuario admin, long usuarioId, Runnable alCambiar) {
        super(padre, Textos.t("ficha.usuario.titulo"), ModalityType.APPLICATION_MODAL);
        this.conexion = conexion;
        this.admin = admin;
        this.usuarioId = usuarioId;
        this.usuarios = new UsuarioDAO(conexion);
        this.anuncios = new AnuncioDAO(conexion);
        this.registro = new RegistroDAO(conexion);
        this.alCambiar = alCambiar;

        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        cabecera.setFont(cabecera.getFont().deriveFont(Font.BOLD, 18f));
        arriba.add(cabecera, BorderLayout.NORTH);
        arriba.add(datos, BorderLayout.CENTER);
        contenido.add(arriba, BorderLayout.NORTH);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab(Textos.t("ficha.anuncios"), new JScrollPane(tablaAnuncios));
        pestanas.addTab(Textos.t("ficha.historial"), new JScrollPane(tablaHistorial));
        pestanas.setPreferredSize(new Dimension(760, 300));
        contenido.add(pestanas, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton verAnuncio = Estilo.principal(new JButton(Textos.t("anuncios.ver")));
        JButton cerrar = new JButton(Textos.t("ficha.cerrar"));
        botones.add(verAnuncio);
        botones.add(botonSancionar);
        botones.add(botonQuitar);
        botones.add(cerrar);
        contenido.add(botones, BorderLayout.SOUTH);
        setContentPane(contenido);

        verAnuncio.addActionListener(e -> abrirAnuncio());
        tablaAnuncios.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) abrirAnuncio();
            }
        });
        botonSancionar.addActionListener(e -> sancionar());
        botonQuitar.addActionListener(e -> quitarSancion());
        cerrar.addActionListener(e -> dispose());
        activar(false);

        pack();
        setLocationRelativeTo(padre);
        cargar();
    }

    @Override
    public void dispose() {
        super.dispose();
        if (cambiado && alCambiar != null) alCambiar.run();
    }

    private void cargar() {
        Avisos.enSegundoPlano(() -> usuarios.buscar(usuarioId).orElse(null), encontrado -> {
            if (encontrado == null) {
                Avisos.informacion(this, Textos.t("ficha.usuario.no.existe"));
                dispose();
                return;
            }
            usuario = encontrado;
            mostrarDatos(encontrado);
        }, this::mostrarError);
        Avisos.enSegundoPlano(() -> anuncios.listar("", null, usuarioId), modeloAnuncios::cambiarFilas, this::mostrarError);
        Avisos.enSegundoPlano(() -> registro.deUsuario(usuarioId), modeloHistorial::cambiarFilas, this::mostrarError);
    }

    private void mostrarDatos(Usuario u) {
        setTitle(Textos.t("ficha.usuario.titulo") + " · @" + u.nombreUsuario());
        cabecera.setText(u.nombre() + "  ·  @" + u.nombreUsuario());
        datos.removeAll();
        dato("columna.email", u.email());
        dato("columna.ciudad", u.ciudad() == null ? "—" : u.ciudad());
        dato("columna.rol", u.rol());
        dato("columna.registro", Avisos.fecha(u.fechaRegistro()));
        String sancion = DialogoSancion.resumen(u, LocalDateTime.now());
        dato("ficha.cuenta", sancion.isEmpty() ? Textos.t("ficha.cuenta.activa") : sancion);
        if (u.estaBloqueado(LocalDateTime.now()) && u.motivoBloqueo() != null) dato("ficha.motivo.bloqueo", u.motivoBloqueo());
        if (u.noPuedePublicar(LocalDateTime.now()) && u.motivoSinPublicar() != null) dato("ficha.motivo.sin.publicar", u.motivoSinPublicar());
        dato("columna.anuncios", String.valueOf(u.anuncios()));
        // A un administrador no se le puede sancionar
        activar(true);
        datos.revalidate();
        datos.repaint();
        pack();
    }

    private void dato(String clave, String valor) {
        JLabel nombre = new JLabel(Textos.t(clave));
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD));
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(2, 0, 2, 16);
        g.gridy = datos.getComponentCount() / 2;
        g.gridx = 0;
        datos.add(nombre, g);
        g.gridx = 1;
        g.weightx = 1;
        datos.add(new JLabel(valor), g);
    }

    private void abrirAnuncio() {
        int fila = tablaAnuncios.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("anuncios.elige"));
            return;
        }
        Anuncio anuncio = modeloAnuncios.fila(tablaAnuncios.convertRowIndexToModel(fila));
        new DialogoAnuncio(this, conexion, admin, anuncio.id(), () -> {
            cambiado = true;
            cargar();
        }).setVisible(true);
    }

    private void sancionar() {
        DialogoSancion.pedir(this, "@" + usuario.nombreUsuario()).ifPresent(s -> ejecutar(
                () -> usuarios.sancionar(usuarioId, s.tipo(), s.hasta(), s.motivo(), admin.id())));
    }

    private void quitarSancion() {
        var tipo = DialogoSancion.elegirQuitar(this, usuario, LocalDateTime.now());
        if (tipo != null) ejecutar(() -> usuarios.quitarSancion(usuarioId, tipo, admin.id()));
    }

    private void activar(boolean activos) {
        boolean sePuede = activos && usuario != null && !usuario.esAdmin();
        botonSancionar.setEnabled(sePuede);
        botonQuitar.setEnabled(sePuede && usuario.tieneSancion(LocalDateTime.now()));
    }

    private void ejecutar(DialogoAnuncio.AccionBD accion) {
        activar(false);
        Avisos.enSegundoPlano(() -> {
            accion.hacer();
            return null;
        }, nada -> {
            cambiado = true;
            cargar();
        }, this::mostrarError);
    }

    private void mostrarError(Exception e) {
        activar(true);
        Avisos.error(this, Avisos.mensajeDe(e));
    }
}
