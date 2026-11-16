package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.AnuncioDAO;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import com.alejandro.gametrader.admin.modelo.AnuncioDetalle;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ficha de un anuncio, como lo ve el usuario: sus fotos (se pasan con las flechas), sus datos, su descripción y su
 * vendedor. Desde aquí se va al vendedor, se le bloquea o desbloquea, y se retira o se borra el anuncio. Al cerrarla,
 * [alCambiar] avisa a quien la abrió para que recargue su lista si algo ha cambiado.
 */
public class DialogoAnuncio extends JDialog {

    private static final Dimension TAMANO_FOTO = new Dimension(460, 345);

    private final ConexionBD conexion;
    private final Usuario admin;
    private final long anuncioId;
    private final AnuncioDAO anuncios;
    private final UsuarioDAO usuarios;
    private final Runnable alCambiar;
    private boolean cambiado;

    private final JLabel foto = new JLabel(Textos.t("comun.cargando"), SwingConstants.CENTER);
    private final JLabel contador = new JLabel(" ", SwingConstants.CENTER);
    private final JButton anterior = new JButton("‹");
    private final JButton siguiente = new JButton("›");
    private final JPanel datos = new JPanel(new GridBagLayout());
    private final JButton botonVendedor = Estilo.principal(new JButton(Textos.t("ficha.ver.vendedor")));
    private final JButton botonBloqueo = Estilo.peligro(new JButton(Textos.t("ficha.bloquear.vendedor")));
    private final JButton botonRetirar = Estilo.peligro(new JButton(Textos.t("ficha.retirar")));
    private final JButton botonBorrar = Estilo.peligro(new JButton(Textos.t("ficha.borrar")));
    private final List<BufferedImage> imagenes = new ArrayList<>();
    private int fotoActual;
    private AnuncioDetalle anuncio;

    public DialogoAnuncio(Window padre, ConexionBD conexion, Usuario admin, long anuncioId, Runnable alCambiar) {
        super(padre, Textos.t("ficha.anuncio.titulo", anuncioId), ModalityType.APPLICATION_MODAL);
        this.conexion = conexion;
        this.admin = admin;
        this.anuncioId = anuncioId;
        this.anuncios = new AnuncioDAO(conexion);
        this.usuarios = new UsuarioDAO(conexion);
        this.alCambiar = alCambiar;

        JPanel contenido = new JPanel(new BorderLayout(16, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // Fotos a la izquierda, con flechas para pasarlas y "2 de 5" debajo
        JPanel fotos = new JPanel(new BorderLayout(6, 6));
        foto.setPreferredSize(TAMANO_FOTO);
        foto.setBorder(BorderFactory.createLineBorder(getBackground().darker()));
        fotos.add(anterior, BorderLayout.WEST);
        fotos.add(foto, BorderLayout.CENTER);
        fotos.add(siguiente, BorderLayout.EAST);
        fotos.add(contador, BorderLayout.SOUTH);
        // Flechas grandes, fáciles de pulsar
        anterior.setFont(anterior.getFont().deriveFont(Font.BOLD, 22f));
        siguiente.setFont(siguiente.getFont().deriveFont(Font.BOLD, 22f));
        anterior.addActionListener(e -> mostrarFoto(fotoActual - 1));
        siguiente.addActionListener(e -> mostrarFoto(fotoActual + 1));
        contenido.add(fotos, BorderLayout.WEST);

        datos.setPreferredSize(new Dimension(380, TAMANO_FOTO.height));
        contenido.add(datos, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton cerrar = new JButton(Textos.t("ficha.cerrar"));
        botones.add(botonVendedor);
        botones.add(botonBloqueo);
        botones.add(botonRetirar);
        botones.add(botonBorrar);
        botones.add(cerrar);
        contenido.add(botones, BorderLayout.SOUTH);
        setContentPane(contenido);

        botonVendedor.addActionListener(e -> new DialogoUsuario(this, conexion, admin, anuncio.vendedorId(), this::cargar).setVisible(true));
        botonBloqueo.addActionListener(e -> cambiarBloqueoVendedor());
        botonRetirar.addActionListener(e -> retirar());
        botonBorrar.addActionListener(e -> borrar());
        cerrar.addActionListener(e -> dispose());
        activarAcciones(false);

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
        Avisos.enSegundoPlano(() -> anuncios.detalle(anuncioId).orElse(null), detalle -> {
            if (detalle == null) {
                Avisos.informacion(this, Textos.t("ficha.no.existe"));
                cambiado = true;
                dispose();
                return;
            }
            anuncio = detalle;
            mostrarDatos(detalle);
            cargarFotos(detalle.fotos());
            activarAcciones(true);
        }, this::mostrarError);
    }

    // Los datos del anuncio en dos columnas: el nombre de cada dato y su valor
    private void mostrarDatos(AnuncioDetalle a) {
        datos.removeAll();
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.NORTHWEST;
        g.insets = new Insets(2, 0, 2, 10);
        g.gridy = 0;

        JLabel titulo = new JLabel(a.titulo());
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));
        g.gridx = 0;
        g.gridwidth = 2;
        datos.add(titulo, g);
        g.gridy++;
        g.gridwidth = 1;

        NumberFormat precio = NumberFormat.getNumberInstance(Locale.getDefault());
        precio.setMinimumFractionDigits(2);
        precio.setMaximumFractionDigits(2);
        String incluye = a.incluyeCaja() && a.incluyeManual() ? Textos.t("ficha.caja.manual")
                : a.incluyeCaja() ? Textos.t("ficha.caja") : a.incluyeManual() ? Textos.t("ficha.manual") : Textos.t("ficha.nada");
        String vendedor = a.vendedor() + " · @" + a.vendedorUsuario() + (a.vendedorBloqueado() ? " " + Textos.t("ficha.bloqueado") : "");

        fila(g, "ficha.precio", precio.format(a.precio()) + " €");
        fila(g, "ficha.estado", Textos.t("estado." + a.estado()));
        fila(g, "ficha.tipo", Textos.t("tipo." + a.tipo()));
        fila(g, "ficha.plataforma", a.plataforma() + (a.modelo() == null ? "" : " · " + a.modelo()));
        fila(g, "ficha.conservacion", Textos.t("conservacion." + a.conservacion()));
        fila(g, "ficha.incluye", incluye);
        fila(g, "ficha.publicado", Avisos.fechaHora(a.fechaPublicacion()));
        fila(g, "ficha.vendedor", vendedor);

        JTextArea descripcion = new JTextArea(a.descripcion() == null || a.descripcion().isBlank()
                ? Textos.t("ficha.sin.descripcion") : a.descripcion());
        descripcion.setEditable(false);
        descripcion.setLineWrap(true);
        descripcion.setWrapStyleWord(true);
        g.gridx = 0;
        g.gridwidth = 2;
        g.weightx = 1;
        g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        g.insets = new Insets(10, 0, 0, 0);
        datos.add(new JScrollPane(descripcion), g);

        botonBloqueo.setText(Textos.t(a.vendedorBloqueado() ? "ficha.desbloquear.vendedor" : "ficha.bloquear.vendedor"));
        datos.revalidate();
        datos.repaint();
    }

    private void fila(GridBagConstraints g, String clave, String valor) {
        g.gridx = 0;
        JLabel nombre = new JLabel(Textos.t(clave));
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD));
        datos.add(nombre, g);
        g.gridx = 1;
        datos.add(new JLabel(valor), g);
        g.gridy++;
    }

    // Las fotos se leen del disco (la carpeta de fotos de la API) en segundo plano
    private void cargarFotos(List<String> archivos) {
        String carpeta = conexion.configuracion().directorioFotos();
        if (archivos.isEmpty() || carpeta == null || carpeta.isBlank()) {
            imagenes.clear();
            foto.setIcon(null);
            foto.setText(Textos.t(archivos.isEmpty() ? "ficha.sin.fotos" : "tickets.fotos.sin.carpeta"));
            actualizarFlechas();
            return;
        }
        Avisos.enSegundoPlano(() -> {
            List<BufferedImage> leidas = new ArrayList<>();
            for (String archivo : archivos) {
                Path ruta = Path.of(carpeta).resolve(archivo);
                BufferedImage imagen = Files.exists(ruta) ? ImageIO.read(ruta.toFile()) : null;
                if (imagen != null) leidas.add(imagen);
            }
            return leidas;
        }, leidas -> {
            imagenes.clear();
            imagenes.addAll(leidas);
            if (imagenes.isEmpty()) {
                foto.setIcon(null);
                foto.setText(Textos.t("tickets.fotos.no.encontradas"));
                actualizarFlechas();
            } else {
                mostrarFoto(0);
            }
        }, this::mostrarError);
    }

    private void mostrarFoto(int indice) {
        if (indice < 0 || indice >= imagenes.size()) return;
        fotoActual = indice;
        BufferedImage imagen = imagenes.get(indice);
        double factor = Math.min((double) TAMANO_FOTO.width / imagen.getWidth(), (double) TAMANO_FOTO.height / imagen.getHeight());
        foto.setText(null);
        foto.setIcon(new ImageIcon(imagen.getScaledInstance((int) (imagen.getWidth() * factor), (int) (imagen.getHeight() * factor), Image.SCALE_SMOOTH)));
        actualizarFlechas();
    }

    private void actualizarFlechas() {
        anterior.setEnabled(fotoActual > 0);
        siguiente.setEnabled(fotoActual < imagenes.size() - 1);
        contador.setText(imagenes.size() > 1 ? Textos.t("ficha.foto", fotoActual + 1, imagenes.size()) : " ");
    }

    private void cambiarBloqueoVendedor() {
        boolean bloquear = !anuncio.vendedorBloqueado();
        String clave = bloquear ? "usuarios.confirmar.bloquear" : "usuarios.confirmar.desbloquear";
        String motivo = Avisos.pedirMotivo(this, Textos.t(clave, "@" + anuncio.vendedorUsuario()));
        if (motivo == null) return;
        ejecutar(() -> usuarios.cambiarBloqueo(anuncio.vendedorId(), bloquear, admin.id(), motivo));
    }

    private void retirar() {
        String motivo = Avisos.pedirMotivo(this, Textos.t("tickets.confirmar.retirar", anuncio.titulo()));
        if (motivo == null) return;
        ejecutar(() -> anuncios.retirar(anuncioId, admin.id(), motivo));
    }

    private void borrar() {
        String motivo = Avisos.pedirMotivo(this, Textos.t("anuncios.confirmar.borrar", anuncio.titulo()));
        if (motivo == null) return;
        String carpeta = conexion.configuracion().directorioFotos();
        ejecutar(() -> anuncios.borrar(anuncioId, carpeta, admin.id(), motivo));
    }

    // Hace una acción en segundo plano y vuelve a cargar la ficha (si el anuncio se ha borrado, se cierra sola)
    private void ejecutar(AccionBD accion) {
        activarAcciones(false);
        Avisos.enSegundoPlano(() -> {
            accion.hacer();
            return null;
        }, nada -> {
            cambiado = true;
            cargar();
        }, this::mostrarError);
    }

    private void activarAcciones(boolean activas) {
        botonVendedor.setEnabled(activas);
        botonBloqueo.setEnabled(activas);
        botonRetirar.setEnabled(activas && anuncio != null && !"RETIRADO".equals(anuncio.estado()));
        botonBorrar.setEnabled(activas);
    }

    private void mostrarError(Exception e) {
        activarAcciones(anuncio != null);
        Avisos.error(this, Avisos.mensajeDe(e));
    }

    /** Una acción contra la base de datos que no devuelve nada, para pasarla a ejecutar(). */
    @FunctionalInterface
    interface AccionBD {
        void hacer() throws Exception;
    }
}
