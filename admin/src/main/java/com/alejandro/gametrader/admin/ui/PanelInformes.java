package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.informes.GeneradorInformes;
import com.alejandro.gametrader.admin.informes.TipoInforme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;

/** Pestaña de informes: un botón por informe, que genera el PDF, pide dónde guardarlo y lo abre */
public class PanelInformes extends JPanel {

    private final GeneradorInformes generador;
    private final JLabel estado = new JLabel(" ");

    public PanelInformes(ConexionBD conexion) {
        super(new BorderLayout());
        this.generador = new GeneradorInformes(conexion);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel lista = new JPanel();
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        JLabel explicacion = new JLabel(Textos.t("informes.explicacion"));
        explicacion.setAlignmentX(LEFT_ALIGNMENT);
        lista.add(explicacion);
        for (TipoInforme tipo : TipoInforme.values()) {
            JPanel fila = filaInforme(tipo);
            fila.setAlignmentX(LEFT_ALIGNMENT);
            lista.add(fila);
        }
        add(lista, BorderLayout.NORTH);
        add(estado, BorderLayout.SOUTH);
    }

    private JPanel filaInforme(TipoInforme tipo) {
        JPanel fila = new JPanel(new BorderLayout(12, 2));
        fila.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        JPanel textos = new JPanel(new BorderLayout());
        JLabel nombre = new JLabel(Textos.t(tipo.claveTexto()));
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 14f));
        textos.add(nombre, BorderLayout.NORTH);
        textos.add(new JLabel(Textos.t(tipo.claveTexto() + ".detalle")), BorderLayout.SOUTH);
        JButton generar = Estilo.principal(new JButton(Textos.t("informes.generar")));
        generar.addActionListener(e -> generar(tipo, generar));
        fila.add(textos, BorderLayout.CENTER);
        fila.add(generar, BorderLayout.EAST);
        return fila;
    }

    private void generar(TipoInforme tipo, JButton boton) {
        JFileChooser selector = new JFileChooser();
        selector.setSelectedFile(new File(tipo.archivo() + "-" + LocalDate.now() + ".pdf"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destino = selector.getSelectedFile().toPath();

        boton.setEnabled(false);
        estado.setText(Textos.t("informes.generando"));
        Avisos.enSegundoPlano(() -> {
            generador.generar(tipo, destino);
            return destino;
        }, guardado -> {
            boton.setEnabled(true);
            estado.setText(Textos.t("informes.guardado", guardado));
            abrir(guardado);
        }, error -> {
            boton.setEnabled(true);
            estado.setText(" ");
            Avisos.error(this, Avisos.mensajeDe(error));
        });
    }

    // Si el sistema no sabe abrir PDF, el informe se queda guardado igualmente
    private void abrir(Path pdf) {
        if (!Desktop.isDesktopSupported()) return;
        try {
            Desktop.getDesktop().open(pdf.toFile());
        } catch (IOException ignorado) {
            // El aviso con la ruta ya está en la barra de estado
        }
    }
}
