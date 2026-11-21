package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.catalogo.Redimensionador;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.PortadaDAO;
import com.alejandro.gametrader.admin.datos.PortadaDAO.PortadaPendiente;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.nio.file.Files;
import java.util.List;

/**
 * Sección "Portadas": las portadas que han subido los usuarios para juegos del catálogo sin carátula, por orden de
 * llegada. Al elegir una se ven lado a lado la carátula que tiene el juego (si tiene) y la propuesta, y se puede
 * aprobar, rechazar con un motivo que ve el usuario, o sustituir por una imagen del ordenador.
 */
public class PanelPortadas extends JPanel {

    // Alto con el que se enseñan las dos carátulas, para compararlas
    private static final int ALTO_VISTA = 320;

    private final Usuario admin;
    private final PortadaDAO portadas;
    private final ModeloTabla<PortadaPendiente> modelo = new ModeloTabla<>(List.of(
            new ModeloTabla.Columna<>("columna.fecha", String.class, p -> Avisos.fecha(p.fecha())),
            new ModeloTabla.Columna<>("columna.juego", String.class, PortadaPendiente::titulo),
            new ModeloTabla.Columna<>("columna.plataforma", String.class, PortadaPendiente::plataforma),
            new ModeloTabla.Columna<>("columna.region", String.class, PortadaPendiente::region),
            new ModeloTabla.Columna<>("columna.usuario", String.class, p -> "@" + p.nombreUsuario())));
    private final JTable tabla = modelo.crearTabla();
    private final JLabel estado = new JLabel(" ");
    private final JLabel actual = vistaCaratula();
    private final JLabel propuesta = vistaCaratula();
    private final JButton botonAprobar = Estilo.principal(new JButton(Textos.t("portadas.aprobar")));
    private final JButton botonRechazar = Estilo.peligro(new JButton(Textos.t("portadas.rechazar")));
    private final JButton botonSustituir = new JButton(Textos.t("portadas.sustituir"));
    private PortadaPendiente elegida;

    public PanelPortadas(ConexionBD conexion, Usuario admin) {
        super(new BorderLayout(0, 8));
        this.admin = admin;
        this.portadas = new PortadaDAO(conexion);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JPanel izquierda = new JPanel(new BorderLayout(0, 6));
        izquierda.add(new JScrollPane(tabla), BorderLayout.CENTER);
        izquierda.add(estado, BorderLayout.SOUTH);

        JPanel vistas = new JPanel(new GridLayout(1, 2, 12, 0));
        vistas.add(conTitulo("portadas.actual", actual));
        vistas.add(conTitulo("portadas.propuesta", propuesta));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botones.add(botonAprobar);
        botones.add(botonRechazar);
        botones.add(botonSustituir);
        JPanel derecha = new JPanel(new BorderLayout(0, 10));
        derecha.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        derecha.add(vistas, BorderLayout.CENTER);
        derecha.add(botones, BorderLayout.SOUTH);

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, izquierda, derecha);
        Estilo.dividir(division, 0.45);
        add(division, BorderLayout.CENTER);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) mostrarElegida();
        });
        botonAprobar.addActionListener(e -> aprobar());
        botonRechazar.addActionListener(e -> rechazar());
        botonSustituir.addActionListener(e -> sustituir());
        mostrar(null);
        cargar();
        RecargaAutomatica.activar(this, tabla, this::cargar);
    }

    private static JLabel vistaCaratula() {
        JLabel vista = new JLabel(" ", SwingConstants.CENTER);
        vista.setVerticalAlignment(SwingConstants.CENTER);
        return vista;
    }

    private static JPanel conTitulo(String clave, JLabel vista) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JLabel(Textos.t(clave)), BorderLayout.NORTH);
        panel.add(vista, BorderLayout.CENTER);
        return panel;
    }

    private void cargar() {
        estado.setText(Textos.t("comun.cargando"));
        Avisos.enSegundoPlano(portadas::pendientes, lista -> {
            modelo.cambiarFilas(lista);
            mostrar(null);
            estado.setText(lista.isEmpty() ? Textos.t("comun.sin.resultados") : Textos.t("comun.resultados", lista.size()));
        }, this::mostrarError);
    }

    private void mostrarElegida() {
        int fila = tabla.getSelectedRow();
        mostrar(fila < 0 ? null : modelo.fila(tabla.convertRowIndexToModel(fila)));
    }

    // Las dos imágenes se leen de la base de datos fuera del hilo de la interfaz
    private void mostrar(PortadaPendiente portada) {
        elegida = portada;
        botonAprobar.setEnabled(portada != null);
        botonRechazar.setEnabled(portada != null);
        botonSustituir.setEnabled(portada != null);
        if (portada == null) {
            pintar(actual, null, Textos.t("portadas.elige"));
            pintar(propuesta, null, " ");
            return;
        }
        Avisos.enSegundoPlano(() -> new byte[][]{portadas.caratulaActual(portada.juegoId()), portadas.imagenPropuesta(portada.id())},
                imagenes -> {
                    if (elegida != portada) return;
                    pintar(actual, imagenes[0], Textos.t("portadas.sin.caratula"));
                    pintar(propuesta, imagenes[1], " ");
                }, this::mostrarError);
    }

    private static void pintar(JLabel vista, byte[] imagen, String sinImagen) {
        if (imagen == null) {
            vista.setIcon(null);
            vista.setText(sinImagen);
            return;
        }
        ImageIcon icono = new ImageIcon(imagen);
        int ancho = Math.max(1, icono.getIconWidth() * ALTO_VISTA / Math.max(1, icono.getIconHeight()));
        vista.setIcon(new ImageIcon(icono.getImage().getScaledInstance(ancho, ALTO_VISTA, Image.SCALE_SMOOTH)));
        vista.setText(null);
    }

    private void aprobar() {
        PortadaPendiente portada = elegida;
        if (!Avisos.confirmar(this, Textos.t("portadas.confirmar.aprobar", portada.nombreJuego()))) return;
        Avisos.enSegundoPlano(() -> {
            portadas.aprobar(portada, admin.id());
            return null;
        }, nada -> {
            Avisos.informacion(this, Textos.t("portadas.aprobada"));
            cargar();
        }, this::mostrarError);
    }

    private void rechazar() {
        PortadaPendiente portada = elegida;
        String motivo = Avisos.pedirMotivo(this, Textos.t("portadas.rechazar.pregunta", portada.nombreJuego()),
                Textos.t("portadas.rechazar.explicacion"));
        if (motivo == null) return;
        Avisos.enSegundoPlano(() -> {
            portadas.rechazar(portada, motivo, admin.id());
            return null;
        }, nada -> cargar(), this::mostrarError);
    }

    // Elige una imagen del ordenador, la reduce como las del catálogo (JPG de 300 px) y la pone en lugar de la propuesta
    private void sustituir() {
        PortadaPendiente portada = elegida;
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle(Textos.t("portadas.elegir.archivo"));
        selector.setFileFilter(new FileNameExtensionFilter("JPG, PNG", "jpg", "jpeg", "png"));
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Avisos.enSegundoPlano(() -> {
            byte[] jpg;
            try {
                jpg = Redimensionador.aJpg(Files.readAllBytes(selector.getSelectedFile().toPath()));
            } catch (java.io.IOException e) {
                throw new IllegalArgumentException(Textos.t("portadas.archivo.no.valido"), e);
            }
            portadas.sustituir(portada, jpg, admin.id());
            return null;
        }, nada -> {
            Avisos.informacion(this, Textos.t("portadas.sustituida"));
            cargar();
        }, this::mostrarError);
    }

    private void mostrarError(Exception e) {
        estado.setText(" ");
        Avisos.error(this, Avisos.mensajeDe(e));
        cargar();
    }
}
