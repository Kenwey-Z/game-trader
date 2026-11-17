package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import com.alejandro.gametrader.admin.modelo.TipoSancion;
import com.alejandro.gametrader.admin.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Diálogo para sancionar a un usuario: qué no puede hacer (entrar o publicar), durante cuánto tiempo (o sin fecha,
 * hasta que se le quite) y el motivo, que es obligatorio porque el usuario lo ve en la app. Debajo se ve hasta
 * cuándo durará. También tiene las ayudas para quitar una sanción y para describirlas en las tablas.
 */
public class DialogoSancion extends JDialog {

    /** Lo que se elige en el diálogo. "hasta" es null si la sanción no tiene fecha. */
    public record Sancion(TipoSancion tipo, LocalDateTime hasta, String motivo) {
    }

    // Duraciones del desplegable, en horas. OTRA deja elegir los días; SIN_FECHA, hasta que se quite
    static final long OTRA = -1;
    static final long SIN_FECHA = -2;
    private static final long[] DURACIONES = {24, 72, 168, 720, OTRA, SIN_FECHA};
    private static final int MAXIMO_MOTIVO = 500;

    private final JRadioButton sinEntrar = new JRadioButton(Textos.t("sancion.sin.entrar"), true);
    private final JRadioButton sinPublicar = new JRadioButton(Textos.t("sancion.sin.publicar"));
    private final JComboBox<Long> duracion = new JComboBox<>();
    private final JSpinner dias = new JSpinner(new SpinnerNumberModel(14, 1, 365, 1));
    private final JLabel resumen = new JLabel(" ");
    private final JTextArea motivo = new JTextArea(4, 40);
    private final JLabel error = new JLabel(" ");
    private Sancion elegida;

    private DialogoSancion(Window padre, String usuario) {
        super(padre, Textos.t("sancion.titulo", usuario), ModalityType.APPLICATION_MODAL);
        JPanel contenido = new JPanel(new GridBagLayout());
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 4, 0);

        contenido.add(negrita(Textos.t("sancion.que")), g);
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(sinEntrar);
        grupo.add(sinPublicar);
        contenido.add(sinEntrar, g);
        contenido.add(sinPublicar, g);

        g.insets = new Insets(12, 0, 4, 0);
        contenido.add(negrita(Textos.t("sancion.cuanto")), g);
        for (long horas : DURACIONES) duracion.addItem(horas);
        duracion.setRenderer((lista, valor, indice, marcado, foco) -> new javax.swing.DefaultListCellRenderer()
                .getListCellRendererComponent(lista, nombreDuracion(valor), indice, marcado, foco));
        JPanel filaDuracion = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filaDuracion.add(duracion);
        filaDuracion.add(new JLabel("   "));
        filaDuracion.add(dias);
        filaDuracion.add(new JLabel(" " + Textos.t("sancion.dias")));
        g.insets = new Insets(0, 0, 4, 0);
        contenido.add(filaDuracion, g);
        resumen.setForeground(Estilo.GRIS_TEXTO);
        contenido.add(resumen, g);

        g.insets = new Insets(12, 0, 4, 0);
        contenido.add(negrita(Textos.t("sancion.motivo")), g);
        motivo.setLineWrap(true);
        motivo.setWrapStyleWord(true);
        g.insets = new Insets(0, 0, 4, 0);
        contenido.add(new JScrollPane(motivo), g);
        error.setForeground(Estilo.ROJO);
        contenido.add(error, g);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton cancelar = new JButton(Textos.t("sancion.cancelar"));
        JButton aplicar = Estilo.principal(new JButton(Textos.t("sancion.aplicar")));
        botones.add(cancelar);
        botones.add(aplicar);
        g.insets = new Insets(10, 0, 0, 0);
        contenido.add(botones, g);

        duracion.addActionListener(e -> actualizarResumen());
        dias.addChangeListener(e -> actualizarResumen());
        cancelar.addActionListener(e -> dispose());
        aplicar.addActionListener(e -> aplicar());
        getRootPane().setDefaultButton(aplicar);
        setContentPane(contenido);
        actualizarResumen();
        pack();
        setLocationRelativeTo(padre);
    }

    /** Abre el diálogo y devuelve la sanción elegida, o vacío si se cancela. */
    public static Optional<Sancion> pedir(Component padre, String usuario) {
        Window ventana = padre instanceof Window w ? w : javax.swing.SwingUtilities.getWindowAncestor(padre);
        DialogoSancion dialogo = new DialogoSancion(ventana, usuario);
        dialogo.setVisible(true);
        return Optional.ofNullable(dialogo.elegida);
    }

    /**
     * Pregunta qué sanción quitar: si solo tiene una, se confirma; si tiene las dos, se elige cuál. Null si no tiene
     * ninguna o se cancela.
     */
    public static TipoSancion elegirQuitar(Component padre, Usuario usuario, LocalDateTime ahora) {
        List<TipoSancion> vigentes = new ArrayList<>();
        if (usuario.estaBloqueado(ahora)) vigentes.add(TipoSancion.SIN_ENTRAR);
        if (usuario.noPuedePublicar(ahora)) vigentes.add(TipoSancion.SIN_PUBLICAR);
        if (vigentes.isEmpty()) {
            Avisos.informacion(padre, Textos.t("sancion.ninguna"));
            return null;
        }
        String nombre = "@" + usuario.nombreUsuario();
        if (vigentes.size() == 1) {
            TipoSancion tipo = vigentes.get(0);
            return Avisos.confirmar(padre, Textos.t("sancion.confirmar.quitar." + tipo, nombre)) ? tipo : null;
        }
        Object[] opciones = vigentes.stream().map(t -> Textos.t("sancion.quitar." + t)).toArray();
        int opcion = JOptionPane.showOptionDialog(padre, Textos.t("sancion.cual", nombre), Textos.t("app.titulo"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);
        return opcion >= 0 ? vigentes.get(opcion) : null;
    }

    /** Las sanciones en vigor de un usuario en una frase, para las tablas y las fichas. Vacío si no tiene. */
    public static String resumen(Usuario u, LocalDateTime ahora) {
        List<String> partes = new ArrayList<>();
        if (u.estaBloqueado(ahora)) partes.add(Textos.t("sancion.resumen.SIN_ENTRAR", hastaTexto(u.bloqueadoHasta())));
        if (u.noPuedePublicar(ahora)) partes.add(Textos.t("sancion.resumen.SIN_PUBLICAR", hastaTexto(u.sinPublicarHasta())));
        return String.join(" · ", partes);
    }

    /**
     * Las horas que dura la duración elegida: las del desplegable, los días escritos si es "otra", o null si no tiene
     * fecha. Separado de la ventana para poder probarlo.
     */
    static Long horas(long elegida, int dias) {
        if (elegida == SIN_FECHA) return null;
        if (elegida == OTRA) return dias * 24L;
        return elegida;
    }

    private void aplicar() {
        String texto = motivo.getText().trim();
        if (texto.isEmpty()) {
            error.setText(Textos.t("sancion.error.motivo"));
            return;
        }
        if (texto.length() > MAXIMO_MOTIVO) {
            error.setText(Textos.t("sancion.error.largo", MAXIMO_MOTIVO));
            return;
        }
        TipoSancion tipo = sinEntrar.isSelected() ? TipoSancion.SIN_ENTRAR : TipoSancion.SIN_PUBLICAR;
        elegida = new Sancion(tipo, UsuarioDAO.hastaDentroDe(horasElegidas(), LocalDateTime.now()), texto);
        dispose();
    }

    private Long horasElegidas() {
        return horas((Long) duracion.getSelectedItem(), (Integer) dias.getValue());
    }

    private void actualizarResumen() {
        dias.setEnabled(duracion.getSelectedItem() != null && (Long) duracion.getSelectedItem() == OTRA);
        Long horas = horasElegidas();
        resumen.setText(horas == null ? Textos.t("sancion.hasta.quitar")
                : Textos.t("sancion.hasta", Avisos.fechaHora(UsuarioDAO.hastaDentroDe(horas, LocalDateTime.now()))));
    }

    private static String nombreDuracion(Object valor) {
        long horas = valor == null ? SIN_FECHA : (Long) valor;
        if (horas == OTRA) return Textos.t("sancion.duracion.otra");
        if (horas == SIN_FECHA) return Textos.t("sancion.duracion.sin.fecha");
        return Textos.t("sancion.duracion." + horas);
    }

    private static String hastaTexto(LocalDateTime hasta) {
        return hasta == null ? Textos.t("sancion.sin.fecha") : Textos.t("sancion.hasta.corto", Avisos.fechaHora(hasta));
    }

    private static JLabel negrita(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(etiqueta.getFont().deriveFont(Font.BOLD));
        return etiqueta;
    }
}
