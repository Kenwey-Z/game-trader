package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.modelo.Usuario;
import com.alejandro.gametrader.admin.datos.AnuncioDAO;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.ReporteDAO;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import com.alejandro.gametrader.admin.modelo.Reporte;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Sección "Tickets": los reportes de los usuarios con filtros por estado, tipo y texto. Al elegir uno se ve su
 * descripción y sus fotos, se cambia el estado con una nota interna y hay acciones rápidas: bloquear al usuario
 * (el reportado o el vendedor del anuncio) y retirar el anuncio reportado.
 */
public class PanelTickets extends JPanel {

    private static final int LADO_MINIATURA = 140;
    private static final int LADO_FOTO_GRANDE = 800;

    private final ConexionBD conexion;
    private final Usuario admin;
    private final ReporteDAO reportes;
    private final AnuncioDAO anuncios;
    private final UsuarioDAO usuarios;
    private final String directorioFotos;
    private final ModeloTabla<Reporte> modelo = new ModeloTabla<>(List.of(
            new ModeloTabla.Columna<>("columna.id", Long.class, Reporte::id),
            new ModeloTabla.Columna<>("columna.fecha", String.class, r -> Avisos.fecha(r.fecha())),
            new ModeloTabla.Columna<>("columna.tipo", String.class, r -> Textos.t("reporte.tipo." + r.tipo())),
            new ModeloTabla.Columna<>("columna.motivo", String.class, r -> Textos.t("reporte.categoria." + r.categoria())),
            new ModeloTabla.Columna<>("columna.asunto", String.class, Reporte::asunto),
            new ModeloTabla.Columna<>("columna.sobre", String.class, Reporte::sobre),
            new ModeloTabla.Columna<>("columna.autor", String.class, r -> "@" + r.autor()),
            new ModeloTabla.Columna<>("columna.estado", String.class, r -> Textos.t("reporte.estado." + r.estado())),
            new ModeloTabla.Columna<>("columna.fotos", Integer.class, Reporte::fotos)));
    private final JTable tabla = modelo.crearTabla();
    private final JComboBox<String> filtroEstado = combo(ReporteDAO.ESTADOS, "reporte.estado.", "tickets.estado.todos");
    private final JComboBox<String> filtroTipo = combo(ReporteDAO.TIPOS, "reporte.tipo.", "tickets.tipo.todos");
    private final JTextField campoBuscar = new JTextField(18);
    private final JLabel estado = new JLabel(" ");

    // Detalle del reporte elegido
    private final JLabel detalleTitulo = new JLabel(Textos.t("tickets.elige"));
    private final JLabel detalleDatos = new JLabel(" ");
    private final JTextArea detalleDescripcion = areaTexto(false);
    private final JPanel detalleFotos = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JComboBox<String> comboEstado = combo(ReporteDAO.ESTADOS, "reporte.estado.", null);
    private final JTextArea campoNota = areaTexto(true);
    private final JTextArea campoRespuesta = areaTexto(true);
    private final JButton botonGuardar = Estilo.principal(new JButton(Textos.t("tickets.guardar")));
    private final JButton botonBloquear = Estilo.peligro(new JButton(Textos.t("tickets.sancionar")));
    private final JButton botonRetirar = Estilo.peligro(new JButton(Textos.t("tickets.retirar")));
    private final JButton botonVerAnuncio = new JButton(Textos.t("anuncios.ver"));
    private final JButton botonVerUsuario = new JButton(Textos.t("usuarios.ver"));
    private Reporte elegido;

    public PanelTickets(ConexionBD conexion, Usuario admin) {
        super(new BorderLayout(0, 8));
        this.conexion = conexion;
        this.admin = admin;
        this.reportes = new ReporteDAO(conexion);
        this.anuncios = new AnuncioDAO(conexion);
        this.usuarios = new UsuarioDAO(conexion);
        this.directorioFotos = conexion.configuracion().directorioFotos();
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        campoBuscar.putClientProperty("JTextField.placeholderText", Textos.t("tickets.buscar"));
        JButton botonBuscar = new JButton(Textos.t("comun.buscar"));
        filtros.add(filtroEstado);
        filtros.add(filtroTipo);
        filtros.add(campoBuscar);
        filtros.add(botonBuscar);
        add(filtros, BorderLayout.NORTH);

        JPanel izquierda = new JPanel(new BorderLayout(0, 6));
        izquierda.add(new JScrollPane(tabla), BorderLayout.CENTER);
        izquierda.add(estado, BorderLayout.SOUTH);
        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, izquierda, crearDetalle());
        Estilo.dividir(division, 0.62);
        add(division, BorderLayout.CENTER);

        botonBuscar.addActionListener(e -> cargar());
        campoBuscar.addActionListener(e -> cargar());
        filtroEstado.addActionListener(e -> cargar());
        filtroTipo.addActionListener(e -> cargar());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) mostrarElegido();
        });
        botonGuardar.addActionListener(e -> guardar());
        botonBloquear.addActionListener(e -> bloquear());
        botonRetirar.addActionListener(e -> retirar());
        botonVerAnuncio.addActionListener(e -> verAnuncio());
        botonVerUsuario.addActionListener(e -> verUsuario());
        mostrar(null);
        cargar();
        RecargaAutomatica.activar(this, tabla, this::cargar);
    }

    private JPanel crearDetalle() {
        JPanel detalle = new JPanel();
        detalle.setLayout(new BoxLayout(detalle, BoxLayout.Y_AXIS));
        detalle.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        detalleTitulo.setFont(detalleTitulo.getFont().deriveFont(Font.BOLD, 16f));
        agregar(detalle, detalleTitulo);
        agregar(detalle, detalleDatos);
        agregar(detalle, new JScrollPane(detalleDescripcion));
        agregar(detalle, new JLabel(Textos.t("tickets.fotos")));
        agregar(detalle, detalleFotos);
        agregar(detalle, new JLabel(Textos.t("tickets.estado")));
        agregar(detalle, comboEstado);
        agregar(detalle, new JLabel(Textos.t("tickets.nota")));
        agregar(detalle, new JScrollPane(campoNota));
        agregar(detalle, new JLabel(Textos.t("tickets.respuesta")));
        agregar(detalle, new JScrollPane(campoRespuesta));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botones.add(botonGuardar);
        botones.add(botonVerAnuncio);
        botones.add(botonVerUsuario);
        botones.add(botonBloquear);
        botones.add(botonRetirar);
        agregar(detalle, botones);
        return detalle;
    }

    private void cargar() {
        estado.setText(Textos.t("comun.cargando"));
        String estadoElegido = (String) filtroEstado.getSelectedItem();
        String tipoElegido = (String) filtroTipo.getSelectedItem();
        String texto = campoBuscar.getText();
        Long antes = elegido == null ? null : elegido.id();
        Avisos.enSegundoPlano(() -> reportes.listar(estadoElegido, tipoElegido, texto), lista -> {
            modelo.cambiarFilas(lista);
            estado.setText(lista.isEmpty() ? Textos.t("comun.sin.resultados") : Textos.t("comun.resultados", lista.size()));
            // Si el que estaba elegido sigue en la lista, se vuelve a elegir (por ejemplo, después de guardar)
            for (int i = 0; antes != null && i < lista.size(); i++) {
                if (lista.get(i).id() == antes) {
                    int fila = tabla.convertRowIndexToView(i);
                    tabla.setRowSelectionInterval(fila, fila);
                    return;
                }
            }
            mostrar(null);
        }, this::mostrarError);
    }

    private void mostrarElegido() {
        int fila = tabla.getSelectedRow();
        mostrar(fila < 0 ? null : modelo.fila(tabla.convertRowIndexToModel(fila)));
    }

    private void mostrar(Reporte reporte) {
        elegido = reporte;
        boolean hay = reporte != null;
        detalleFotos.removeAll();
        detalleFotos.revalidate();
        detalleFotos.repaint();
        botonGuardar.setEnabled(hay);
        comboEstado.setEnabled(hay);
        campoNota.setEnabled(hay);
        campoRespuesta.setEnabled(hay);
        botonBloquear.setEnabled(hay && reporte.usuarioABloquear() != null);
        botonRetirar.setEnabled(hay && reporte.anuncioId() != null);
        botonVerAnuncio.setEnabled(hay && reporte.anuncioId() != null);
        botonVerUsuario.setEnabled(hay);
        if (!hay) {
            detalleTitulo.setText(Textos.t("tickets.elige"));
            detalleDatos.setText(" ");
            detalleDescripcion.setText("");
            campoNota.setText("");
            campoRespuesta.setText("");
            return;
        }
        detalleTitulo.setText("#" + reporte.id() + " · " + reporte.asunto());
        String sobre = reporte.sobre().isEmpty() ? "" : " · " + reporte.sobre();
        detalleDatos.setText(Textos.t("reporte.tipo." + reporte.tipo()) + " · " + Textos.t("reporte.categoria." + reporte.categoria())
                + sobre + " · @" + reporte.autor() + " · " + Avisos.fecha(reporte.fecha()));
        detalleDescripcion.setText(reporte.descripcion() == null ? Textos.t("tickets.sin.descripcion") : reporte.descripcion());
        detalleDescripcion.setCaretPosition(0);
        comboEstado.setSelectedItem(reporte.estado());
        campoNota.setText(reporte.notaInterna() == null ? "" : reporte.notaInterna());
        campoRespuesta.setText(reporte.respuesta() == null ? "" : reporte.respuesta());
        if (reporte.fotos() > 0) cargarFotos(reporte);
    }

    // Las fotos se leen del disco (la carpeta de fotos de la API) en segundo plano y se enseñan en miniatura
    private void cargarFotos(Reporte reporte) {
        if (directorioFotos == null || directorioFotos.isBlank()) {
            detalleFotos.add(new JLabel(Textos.t("tickets.fotos.sin.carpeta")));
            return;
        }
        Avisos.enSegundoPlano(() -> {
            List<BufferedImage> imagenes = new ArrayList<>();
            for (String archivo : reportes.fotos(reporte.id())) {
                Path ruta = Path.of(directorioFotos).resolve(archivo);
                BufferedImage imagen = Files.exists(ruta) ? leerImagen(ruta) : null;
                if (imagen != null) imagenes.add(imagen);
            }
            return imagenes;
        }, imagenes -> {
            if (elegido == null || elegido.id() != reporte.id()) return;
            if (imagenes.isEmpty()) detalleFotos.add(new JLabel(Textos.t("tickets.fotos.no.encontradas")));
            for (BufferedImage imagen : imagenes) detalleFotos.add(miniatura(imagen));
            detalleFotos.revalidate();
            detalleFotos.repaint();
        }, this::mostrarError);
    }

    private JLabel miniatura(BufferedImage imagen) {
        JLabel etiqueta = new JLabel(new ImageIcon(escalar(imagen, LADO_MINIATURA)));
        etiqueta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        etiqueta.setToolTipText(Textos.t("tickets.foto.ampliar"));
        etiqueta.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(PanelTickets.this), Textos.t("tickets.fotos"));
                dialogo.add(new JLabel(new ImageIcon(escalar(imagen, LADO_FOTO_GRANDE))));
                dialogo.pack();
                dialogo.setLocationRelativeTo(PanelTickets.this);
                dialogo.setVisible(true);
            }
        });
        return etiqueta;
    }

    private void guardar() {
        Reporte reporte = elegido;
        String estadoNuevo = (String) comboEstado.getSelectedItem();
        String nota = campoNota.getText();
        String respuesta = campoRespuesta.getText();
        botonGuardar.setEnabled(false);
        Avisos.enSegundoPlano(() -> {
            reportes.guardar(reporte, estadoNuevo, nota, respuesta, admin.id());
            return null;
        }, nada -> {
            estado.setText(Textos.t("tickets.guardado"));
            cargar();
        }, this::mostrarError);
    }

    private void bloquear() {
        Reporte reporte = elegido;
        Long id = reporte.usuarioABloquear();
        String quien = Reporte.TIPO_USUARIO.equals(reporte.tipo()) ? "@" + reporte.usuarioReportado() : Textos.t("tickets.vendedor");
        var sancion = DialogoSancion.pedir(this, quien);
        if (sancion.isEmpty()) return;
        var s = sancion.get();
        Avisos.enSegundoPlano(() -> {
            usuarios.sancionar(id, s.tipo(), s.hasta(), s.motivo(), admin.id());
            return null;
        }, nada -> Avisos.informacion(this, Textos.t("tickets.sancionado")), this::mostrarError);
    }

    private void retirar() {
        Reporte reporte = elegido;
        String motivo = Avisos.pedirMotivo(this, Textos.t("tickets.confirmar.retirar", reporte.anuncioTitulo()), Textos.t("motivo.vendedor"));
        if (motivo == null) return;
        Avisos.enSegundoPlano(() -> {
            anuncios.retirar(reporte.anuncioId(), admin.id(), motivo);
            return null;
        }, nada -> Avisos.informacion(this, Textos.t("tickets.retirado")), this::mostrarError);
    }

    // Abre la ficha del anuncio reportado, o la del usuario reportado (o la del autor, en los reportes de la app)
    private void verAnuncio() {
        new DialogoAnuncio(SwingUtilities.getWindowAncestor(this), conexion, admin, elegido.anuncioId(), this::cargar).setVisible(true);
    }

    private void verUsuario() {
        Long id = elegido.usuarioABloquear() != null ? elegido.usuarioABloquear() : elegido.autorId();
        new DialogoUsuario(SwingUtilities.getWindowAncestor(this), conexion, admin, id, this::cargar).setVisible(true);
    }

    private void mostrarError(Exception e) {
        estado.setText(" ");
        if (elegido != null) botonGuardar.setEnabled(true);
        Avisos.error(this, Avisos.mensajeDe(e));
    }

    // ---------- Ayudas de la interfaz ----------

    // Desplegable con valores de la base de datos que se ven traducidos. Con [claveTodos], la primera opción
    // (valor vacío) es "todos"
    private static JComboBox<String> combo(List<String> valores, String prefijo, String claveTodos) {
        JComboBox<String> combo = new JComboBox<>();
        if (claveTodos != null) combo.addItem("");
        valores.forEach(combo::addItem);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean elegido, boolean foco) {
                String texto = valor == null || valor.toString().isEmpty() ? Textos.t(claveTodos) : Textos.t(prefijo + valor);
                return super.getListCellRendererComponent(lista, texto, indice, elegido, foco);
            }
        });
        return combo;
    }

    private static JTextArea areaTexto(boolean editable) {
        JTextArea area = new JTextArea(4, 30);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(editable);
        return area;
    }

    private static void agregar(JPanel panel, Component componente) {
        if (componente instanceof JComponent c) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        // En un BoxLayout los desplegables se estiran a lo alto: se dejan con su altura normal
        if (componente instanceof JComboBox<?> combo) {
            combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, combo.getPreferredSize().height));
        }
        panel.add(componente);
        panel.add(Box.createVerticalStrut(6));
    }

    private static BufferedImage leerImagen(Path ruta) throws IOException {
        return ImageIO.read(ruta.toFile());
    }

    private static Image escalar(BufferedImage imagen, int lado) {
        double factor = Math.min(1.0, (double) lado / Math.max(imagen.getWidth(), imagen.getHeight()));
        return imagen.getScaledInstance((int) (imagen.getWidth() * factor), (int) (imagen.getHeight() * factor), Image.SCALE_SMOOTH);
    }
}
