package com.alejandro.gametrader.admin.ui;

import javax.swing.SwingUtilities;
import com.alejandro.gametrader.admin.modelo.Usuario;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.PeticionDesbloqueoDAO;
import com.alejandro.gametrader.admin.modelo.PeticionDesbloqueo;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Sección "Desbloqueos": las peticiones de los usuarios bloqueados, las pendientes primero. Al elegir una se lee
 * su mensaje y se puede desbloquear al usuario (acepta la petición) o rechazarla con una respuesta, que el usuario
 * ve en la app al intentar entrar.
 */
public class PanelDesbloqueos extends JPanel {

    private final ConexionBD conexion;
    private final Usuario admin;
    private final PeticionDesbloqueoDAO peticiones;
    private final JButton botonVerUsuario = new JButton(Textos.t("usuarios.ver"));
    private final ModeloTabla<PeticionDesbloqueo> modelo = new ModeloTabla<>(List.of(
            new ModeloTabla.Columna<>("columna.id", Long.class, PeticionDesbloqueo::id),
            new ModeloTabla.Columna<>("columna.fecha", String.class, p -> Avisos.fecha(p.fecha())),
            new ModeloTabla.Columna<>("columna.usuario", String.class, p -> "@" + p.nombreUsuario()),
            new ModeloTabla.Columna<>("columna.email", String.class, PeticionDesbloqueo::email),
            new ModeloTabla.Columna<>("columna.estado", String.class, p -> Textos.t("peticion.estado." + p.estado()))));
    private final JTable tabla = modelo.crearTabla();
    private final JComboBox<String> filtroEstado = new JComboBox<>();
    private final JLabel estado = new JLabel(" ");
    private final JTextArea mensaje = new JTextArea();
    private final JButton botonDesbloquear = Estilo.principal(new JButton(Textos.t("desbloqueos.desbloquear")));
    private final JButton botonRechazar = Estilo.peligro(new JButton(Textos.t("desbloqueos.rechazar")));
    private PeticionDesbloqueo elegida;

    public PanelDesbloqueos(ConexionBD conexion, Usuario admin) {
        super(new BorderLayout(0, 8));
        this.conexion = conexion;
        this.admin = admin;
        this.peticiones = new PeticionDesbloqueoDAO(conexion);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        // Filtro por estado; la primera opción (vacía) es "todas"
        filtroEstado.addItem("");
        PeticionDesbloqueoDAO.ESTADOS.forEach(filtroEstado::addItem);
        filtroEstado.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean marcado, boolean foco) {
                String texto = valor == null || valor.toString().isEmpty() ? Textos.t("desbloqueos.todas") : Textos.t("peticion.estado." + valor);
                return super.getListCellRendererComponent(lista, texto, indice, marcado, foco);
            }
        });
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filtros.add(filtroEstado);
        add(filtros, BorderLayout.NORTH);

        JPanel izquierda = new JPanel(new BorderLayout(0, 6));
        izquierda.add(new JScrollPane(tabla), BorderLayout.CENTER);
        izquierda.add(estado, BorderLayout.SOUTH);

        mensaje.setEditable(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        JPanel derecha = new JPanel(new BorderLayout(0, 6));
        derecha.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        derecha.add(new JLabel(Textos.t("desbloqueos.mensaje")), BorderLayout.NORTH);
        derecha.add(new JScrollPane(mensaje), BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botones.add(botonVerUsuario);
        botones.add(botonDesbloquear);
        botones.add(botonRechazar);
        derecha.add(botones, BorderLayout.SOUTH);

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, izquierda, derecha);
        Estilo.dividir(division, 0.6);
        add(division, BorderLayout.CENTER);

        filtroEstado.addActionListener(e -> cargar());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) mostrarElegida();
        });
        botonDesbloquear.addActionListener(e -> desbloquear());
        botonVerUsuario.addActionListener(e -> new DialogoUsuario(SwingUtilities.getWindowAncestor(this), conexion, admin, elegida.usuarioId(), this::cargar).setVisible(true));
        botonRechazar.addActionListener(e -> rechazar());
        mostrar(null);
        cargar();
        RecargaAutomatica.activar(this, tabla, this::cargar);
    }

    private void cargar() {
        estado.setText(Textos.t("comun.cargando"));
        String filtro = (String) filtroEstado.getSelectedItem();
        Avisos.enSegundoPlano(() -> peticiones.listar(filtro), lista -> {
            modelo.cambiarFilas(lista);
            mostrar(null);
            estado.setText(lista.isEmpty() ? Textos.t("comun.sin.resultados") : Textos.t("comun.resultados", lista.size()));
        }, this::mostrarError);
    }

    private void mostrarElegida() {
        int fila = tabla.getSelectedRow();
        mostrar(fila < 0 ? null : modelo.fila(tabla.convertRowIndexToModel(fila)));
    }

    // Solo se pueden responder las pendientes; de las respondidas se ve también la respuesta que se dio
    private void mostrar(PeticionDesbloqueo peticion) {
        elegida = peticion;
        boolean pendiente = peticion != null && peticion.pendiente();
        botonDesbloquear.setEnabled(pendiente);
        botonVerUsuario.setEnabled(peticion != null);
        botonRechazar.setEnabled(pendiente);
        if (peticion == null) {
            mensaje.setText(Textos.t("desbloqueos.elige"));
            return;
        }
        String respuesta = peticion.respuesta() == null ? "" : "\n\n" + Textos.t("desbloqueos.respuesta.dada", peticion.respuesta());
        mensaje.setText(peticion.mensaje() + respuesta);
        mensaje.setCaretPosition(0);
    }

    private void desbloquear() {
        PeticionDesbloqueo peticion = elegida;
        if (!Avisos.confirmar(this, Textos.t("desbloqueos.confirmar", "@" + peticion.nombreUsuario()))) return;
        Avisos.enSegundoPlano(() -> {
            peticiones.aceptar(peticion, admin.id());
            return null;
        }, nada -> {
            Avisos.informacion(this, Textos.t("desbloqueos.desbloqueado"));
            cargar();
        }, this::mostrarError);
    }

    // Pide la respuesta (opcional) en un cuadro de texto antes de rechazar
    private void rechazar() {
        PeticionDesbloqueo peticion = elegida;
        JTextArea respuesta = new JTextArea(4, 32);
        respuesta.setLineWrap(true);
        respuesta.setWrapStyleWord(true);
        Object[] contenido = {Textos.t("desbloqueos.respuesta"), new JScrollPane(respuesta)};
        int opcion = JOptionPane.showConfirmDialog(this, contenido, Textos.t("desbloqueos.rechazar"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) return;
        if (respuesta.getText().trim().length() > 500) {
            Avisos.informacion(this, Textos.t("desbloqueos.respuesta.larga"));
            return;
        }
        Avisos.enSegundoPlano(() -> {
            peticiones.rechazar(peticion, respuesta.getText());
            return null;
        }, nada -> cargar(), this::mostrarError);
    }

    private void mostrarError(Exception e) {
        estado.setText(" ");
        Avisos.error(this, Avisos.mensajeDe(e));
        cargar();
    }
}
