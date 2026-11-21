package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.RegistroDAO;
import com.alejandro.gametrader.admin.modelo.EntradaRegistro;
import com.alejandro.gametrader.admin.modelo.Usuario;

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
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Sección "Registro": todo lo que se ha hecho desde el panel (bloquear, desbloquear, retirar o borrar anuncios,
 * cerrar tickets), quién lo hizo, cuándo, sobre qué y por qué. Doble clic abre el anuncio o el usuario afectado.
 * Se recarga cada vez que se entra en la sección, para ver lo último que se ha hecho.
 */
public class PanelRegistro extends JPanel {

    private final ConexionBD conexion;
    private final Usuario admin;
    private final RegistroDAO registro;
    private final ModeloTabla<EntradaRegistro> modelo = modeloTabla();
    private final JTable tabla = modelo.crearTabla();
    private final JComboBox<String> filtroAccion = new JComboBox<>();
    private final JTextField campoBuscar = new JTextField(22);
    private final JLabel estado = new JLabel(" ");

    /** Las columnas del registro. Las usa también el historial de la ficha de un usuario. */
    static ModeloTabla<EntradaRegistro> modeloTabla() {
        return new ModeloTabla<>(List.of(
                new ModeloTabla.Columna<>("columna.id", Long.class, EntradaRegistro::id),
                new ModeloTabla.Columna<>("columna.fecha", String.class, r -> Avisos.fechaHora(r.fecha())),
                new ModeloTabla.Columna<>("columna.admin", String.class, r -> r.admin() == null ? "—" : "@" + r.admin()),
                new ModeloTabla.Columna<>("columna.accion", String.class, r -> Textos.t("registro.accion." + r.accion())),
                new ModeloTabla.Columna<>("columna.sobre", String.class, EntradaRegistro::descripcion),
                new ModeloTabla.Columna<>("columna.motivo", String.class, r -> r.motivo() == null ? "" : r.motivo())));
    }

    public PanelRegistro(ConexionBD conexion, Usuario admin) {
        super(new BorderLayout(0, 8));
        this.conexion = conexion;
        this.admin = admin;
        this.registro = new RegistroDAO(conexion);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        filtroAccion.addItem("");
        RegistroDAO.ACCIONES.forEach(filtroAccion::addItem);
        filtroAccion.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean marcado, boolean foco) {
                String texto = valor == null || valor.toString().isEmpty() ? Textos.t("registro.accion.todas") : Textos.t("registro.accion." + valor);
                return super.getListCellRendererComponent(lista, texto, indice, marcado, foco);
            }
        });
        campoBuscar.putClientProperty("JTextField.placeholderText", Textos.t("registro.buscar"));
        JButton botonBuscar = new JButton(Textos.t("comun.buscar"));
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filtros.add(filtroAccion);
        filtros.add(campoBuscar);
        filtros.add(botonBuscar);
        add(filtros, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        JButton botonVer = Estilo.principal(new JButton(Textos.t("registro.ver")));
        pie.add(estado, BorderLayout.WEST);
        pie.add(botonVer, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        botonBuscar.addActionListener(e -> cargar());
        campoBuscar.addActionListener(e -> cargar());
        filtroAccion.addActionListener(e -> cargar());
        botonVer.addActionListener(e -> abrir());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) abrir();
            }
        });
        // Al entrar en la sección se recarga: así se ve lo que se acaba de hacer en otra
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) cargar();
        });
        cargar();
        RecargaAutomatica.activar(this, tabla, this::cargar);
    }

    private void cargar() {
        estado.setText(Textos.t("comun.cargando"));
        String accion = (String) filtroAccion.getSelectedItem();
        String texto = campoBuscar.getText();
        Avisos.enSegundoPlano(() -> registro.listar(accion, texto), lista -> {
            modelo.cambiarFilas(lista);
            estado.setText(lista.isEmpty() ? Textos.t("comun.sin.resultados") : Textos.t("comun.resultados", lista.size()));
        }, e -> {
            estado.setText(" ");
            Avisos.error(this, Avisos.mensajeDe(e));
        });
    }

    // Abre lo afectado: el anuncio si lo hay (aunque se haya borrado, la ficha lo dice), y si no, el usuario
    private void abrir() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Avisos.informacion(this, Textos.t("registro.elige"));
            return;
        }
        EntradaRegistro entrada = modelo.fila(tabla.convertRowIndexToModel(fila));
        var ventana = SwingUtilities.getWindowAncestor(this);
        if (entrada.anuncioId() != null) {
            new DialogoAnuncio(ventana, conexion, admin, entrada.anuncioId(), this::cargar).setVisible(true);
        } else if (entrada.usuarioId() != null) {
            new DialogoUsuario(ventana, conexion, admin, entrada.usuarioId(), this::cargar).setVisible(true);
        } else {
            Avisos.informacion(this, Textos.t("registro.sin.enlace"));
        }
    }
}
