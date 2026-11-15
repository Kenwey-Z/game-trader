package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Configuracion;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.servidor.ServidorApi;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

/**
 * Sección "Servidor": un piloto verde o rojo según responda la API (se comprueba cada 5 segundos), los botones
 * para arrancarla y pararla, y las últimas líneas de su log, que se actualizan solas.
 */
public class PanelServidor extends JPanel {

    private static final int CADA_COMPROBACION_MS = 5_000;
    private static final int CADA_LOG_MS = 3_000;
    private static final int LINEAS_LOG = 300;
    private static final Color VERDE = new Color(0x2E7D32);
    private static final Color ROJO = new Color(0xC62828);

    private final ServidorApi servidor;
    private final JLabel piloto = new JLabel("●");
    private final JLabel estadoTexto = new JLabel(Textos.t("servidor.comprobando"));
    private final JButton botonArrancar = new JButton(Textos.t("servidor.arrancar"));
    private final JButton botonParar = new JButton(Textos.t("servidor.parar"));
    private final JTextArea log = new JTextArea();
    private boolean leyendoLog;

    public PanelServidor(Configuracion configuracion) {
        super(new BorderLayout(0, 12));
        this.servidor = new ServidorApi(configuracion);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // Cabecera: el piloto con el estado, a qué dirección se pregunta y cómo se arranca
        JPanel cabecera = new JPanel(new BorderLayout(12, 4));
        piloto.setFont(piloto.getFont().deriveFont(36f));
        piloto.setForeground(Color.GRAY);
        estadoTexto.setFont(estadoTexto.getFont().deriveFont(Font.BOLD, 20f));
        JPanel textos = new JPanel(new BorderLayout());
        textos.add(estadoTexto, BorderLayout.NORTH);
        String modo = Textos.t(servidor.esDocker() ? "servidor.modo.docker" : "servidor.modo.jar");
        textos.add(new JLabel(Textos.t("servidor.detalle", configuracion.urlApi(), modo)), BorderLayout.SOUTH);
        cabecera.add(piloto, BorderLayout.WEST);
        cabecera.add(textos, BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botonArrancar.setFont(botonArrancar.getFont().deriveFont(15f));
        botonParar.setFont(botonParar.getFont().deriveFont(15f));
        botones.add(botonArrancar);
        botones.add(botonParar);
        cabecera.add(botones, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        // El log, en letra de ancho fijo para que las columnas cuadren
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JPanel zonaLog = new JPanel(new BorderLayout(0, 6));
        JLabel tituloLog = new JLabel(Textos.t("servidor.log"), SwingConstants.LEFT);
        tituloLog.setFont(tituloLog.getFont().deriveFont(Font.BOLD));
        zonaLog.add(tituloLog, BorderLayout.NORTH);
        zonaLog.add(new JScrollPane(log), BorderLayout.CENTER);
        add(zonaLog, BorderLayout.CENTER);

        botonArrancar.addActionListener(e -> arrancar());
        botonParar.addActionListener(e -> parar());

        comprobar();
        leerLog();
        new Timer(CADA_COMPROBACION_MS, e -> comprobar()).start();
        new Timer(CADA_LOG_MS, e -> { if (isShowing()) leerLog(); }).start();
    }

    private void comprobar() {
        Avisos.enSegundoPlano(servidor::responde, this::mostrarEstado, e -> mostrarEstado(false));
    }

    private void mostrarEstado(boolean encendido) {
        piloto.setForeground(encendido ? VERDE : ROJO);
        estadoTexto.setText(Textos.t(encendido ? "servidor.encendido" : "servidor.apagado"));
        botonArrancar.setEnabled(!encendido);
        botonParar.setEnabled(encendido);
    }

    private void arrancar() {
        botonArrancar.setEnabled(false);
        estadoTexto.setText(Textos.t("servidor.arrancando"));
        Avisos.enSegundoPlano(() -> {
            servidor.arrancar();
            return null;
        }, nada -> comprobar(), this::mostrarError);
    }

    private void parar() {
        if (!Avisos.confirmar(this, Textos.t("servidor.confirmar.parar"))) return;
        botonParar.setEnabled(false);
        estadoTexto.setText(Textos.t("servidor.parando"));
        Avisos.enSegundoPlano(servidor::parar, parada -> {
            if (!parada) Avisos.informacion(this, Textos.t("servidor.no.arrancada.aqui"));
            comprobar();
        }, this::mostrarError);
    }

    // Lee el log en segundo plano; si sigue leyendo el anterior, no empieza otro
    private void leerLog() {
        if (leyendoLog) return;
        leyendoLog = true;
        Avisos.enSegundoPlano(() -> servidor.ultimasLineas(LINEAS_LOG), this::mostrarLog, e -> {
            leyendoLog = false;
            log.setText(Avisos.mensajeDe(e));
        });
    }

    private void mostrarLog(List<String> lineas) {
        leyendoLog = false;
        String texto = lineas.isEmpty() ? Textos.t("servidor.log.vacio") : String.join("\n", lineas);
        if (!texto.equals(log.getText())) {
            log.setText(texto);
            log.setCaretPosition(log.getDocument().getLength());
        }
    }

    private void mostrarError(Exception e) {
        Avisos.error(this, Avisos.mensajeDe(e));
        comprobar();
    }
}
