package com.alejandro.gametrader.admin.ui;

import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import javax.swing.SwingUtilities;
import com.alejandro.gametrader.admin.modelo.Usuario;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.AnuncioDAO;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.modelo.Anuncio;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pestaña de anuncios: buscarlos por título, vendedor o @usuario, filtrarlos por estado, verlos enteros y borrar los que no deben estar */
public class PanelAnuncios extends JPanel {

    private final ConexionBD conexion;
    private final Usuario admin;
    private final AnuncioDAO anuncios;
    private final JButton botonVer = Estilo.principal(new JButton(Textos.t("anuncios.ver")));
    private final String directorioFotos;
    private final ModeloTabla<Anuncio> modelo = new ModeloTabla<>(List.of(
            new ModeloTabla.Columna<>("columna.id", Long.class, Anuncio::id),
            new ModeloTabla.Columna<>("columna.titulo", String.class, Anuncio::titulo),
            new ModeloTabla.Columna<>("columna.plataforma", String.class, Anuncio::plataforma),
            new ModeloTabla.Columna<>("columna.precio", BigDecimal.class, Anuncio::precio),
            new ModeloTabla.Columna<>("columna.estado", String.class, a -> Textos.t("estado." + a.estado())),
            new ModeloTabla.Columna<>("columna.vendedor", String.class, Anuncio::vendedor),
            new ModeloTabla.Columna<>("columna.usuario", String.class, a -> "@" + a.vendedorUsuario()),
            new ModeloTabla.Columna<>("columna.publicado", String.class, a -> Avisos.fecha(a.fechaPublicacion()))));
    private final JTable tabla = modelo.crearTabla();
    private final JTextField campoBuscar = new JTextField(22);
    // null es "todos los estados"
    private final JComboBox<String> filtroEstado;
    private final JButton botonBorrar = Estilo.peligro(new JButton(Textos.t("anuncios.borrar")));
    private final JLabel estado = new JLabel(" ");

    public PanelAnuncios(ConexionBD conexion, Usuario admin) {
        super(new BorderLayout(0, 8));
        this.conexion = conexion;
        this.admin = admin;
        this.anuncios = new AnuncioDAO(conexion);
        this.directorioFotos = conexion.configuracion().directorioFotos();
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        List<String> estados = new ArrayList<>();
        estados.add(null);
        estados.addAll(AnuncioDAO.ESTADOS);
        filtroEstado = new JComboBox<>(estados.toArray(new String[0]));
        filtroEstado.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean elegido, boolean foco) {
                String texto = valor == null ? Textos.t("anuncios.estado.todos") : Textos.t("estado." + valor);
                return super.getListCellRendererComponent(lista, texto, indice, elegido, foco);
            }
        });

        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        campoBuscar.putClientProperty("JTextField.placeholderText", Textos.t("anuncios.buscar"));
        JButton botonBuscar = new JButton(Textos.t("comun.buscar"));
        busqueda.add(campoBuscar);
        busqueda.add(filtroEstado);
        busqueda.add(botonBuscar);
        add(busqueda, BorderLayout.NORTH);

        add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acciones.add(botonVer);
        acciones.add(botonBorrar);
        pie.add(estado, BorderLayout.WEST);
        pie.add(acciones, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        botonBuscar.addActionListener(e -> cargar());
        campoBuscar.addActionListener(e -> cargar());
        filtroEstado.addActionListener(e -> cargar());
        botonBorrar.addActionListener(e -> borrar());
        botonVer.addActionListener(e -> verAnuncio());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) verAnuncio();
            }
        });
        cargar();
        RecargaAutomatica.activar(this, tabla, this::cargar);
    }

    private void cargar() {
        String texto = campoBuscar.getText();
        String estadoElegido = (String) filtroEstado.getSelectedItem();
        ocupado(true);
        Avisos.enSegundoPlano(() -> anuncios.listar(texto, estadoElegido, null), lista -> {
            modelo.cambiarFilas(lista);
            ocupado(false);
            estado.setText(lista.isEmpty() ? Textos.t("comun.sin.resultados") : Textos.t("comun.resultados", lista.size()));
        }, this::mostrarError);
    }

    private void borrar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("anuncios.elige"));
            return;
        }
        Anuncio anuncio = modelo.fila(tabla.convertRowIndexToModel(fila));
        String motivo = Avisos.pedirMotivo(this, Textos.t("anuncios.confirmar.borrar", anuncio.titulo()), Textos.t("motivo.vendedor"));
        if (motivo == null) return;
        ocupado(true);
        Avisos.enSegundoPlano(() -> {
            anuncios.borrar(anuncio.id(), directorioFotos, admin.id(), motivo);
            return null;
        }, nada -> cargar(), this::mostrarError);
    }

    // Abre la ficha del anuncio elegido: sus fotos, sus datos y su vendedor
    private void verAnuncio() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("anuncios.elige"));
            return;
        }
        Anuncio anuncio = modelo.fila(tabla.convertRowIndexToModel(fila));
        new DialogoAnuncio(SwingUtilities.getWindowAncestor(this), conexion, admin, anuncio.id(), this::cargar).setVisible(true);
    }

    private void ocupado(boolean siONo) {
        botonBorrar.setEnabled(!siONo);
        if (siONo) estado.setText(Textos.t("comun.cargando"));
    }

    private void mostrarError(Exception e) {
        ocupado(false);
        estado.setText(" ");
        Avisos.error(this, Avisos.mensajeDe(e));
    }
}
