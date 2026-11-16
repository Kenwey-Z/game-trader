package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Configuracion;
import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.servidor.ServidorApi;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Sección "Servidor": dos tarjetas con el estado de la API en este ordenador y de su publicación en internet con
 * ngrok (se comprueban cada 5 segundos), los botones para arrancar y parar las dos cosas a la vez, y sus logs,
 * que se actualizan solos.
 */
public class PanelServidor extends JPanel {

    private static final int CADA_COMPROBACION_MS = 5_000;
    private static final int CADA_LOG_MS = 3_000;
    private static final int LINEAS_LOG = 300;

    /** Lo que se sabe del servidor en cada comprobación. */
    private record Estado(boolean api, boolean tunel, boolean internet) {
    }

    private final ServidorApi servidor;
    private final Tarjeta tarjetaApi;
    private final Tarjeta tarjetaInternet;
    private final JButton botonArrancar = Estilo.principal(new JButton(Textos.t("servidor.arrancar")));
    private final JButton botonParar = Estilo.peligro(new JButton(Textos.t("servidor.parar")));
    private final JTextArea logApi = consola();
    private final JTextArea logNgrok = consola();
    private boolean leyendoLog;
    private boolean ocupado;

    public PanelServidor(Configuracion configuracion) {
        super(new BorderLayout(0, 16));
        this.servidor = new ServidorApi(configuracion);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        // Cabecera: el título de la sección y los dos botones
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        JLabel titulo = new JLabel(Textos.t("servidor.titulo"));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        cabecera.add(titulo, BorderLayout.WEST);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botonArrancar.setFont(botonArrancar.getFont().deriveFont(Font.BOLD, 14f));
        botonParar.setFont(botonParar.getFont().deriveFont(14f));
        botones.add(botonArrancar);
        botones.add(botonParar);
        cabecera.add(botones, BorderLayout.EAST);

        // Las dos tarjetas de estado, una al lado de la otra
        String modo = Textos.t(servidor.esDocker() ? "servidor.modo.docker" : "servidor.modo.jar");
        tarjetaApi = new Tarjeta(Textos.t("servidor.api"), Textos.t("servidor.detalle", configuracion.urlApi(), modo));
        tarjetaInternet = new Tarjeta(Textos.t("servidor.internet"), servidor.usaNgrok()
                ? Textos.t("servidor.internet.detalle", configuracion.ngrokUrl())
                : Textos.t("servidor.internet.sin.configurar"));
        JPanel estados = new JPanel(new GridLayout(1, 2, 16, 0));
        estados.setOpaque(false);
        estados.add(tarjetaApi);
        estados.add(tarjetaInternet);

        JPanel arriba = new JPanel(new BorderLayout(0, 16));
        arriba.setOpaque(false);
        arriba.add(cabecera, BorderLayout.NORTH);
        arriba.add(estados, BorderLayout.CENTER);
        add(arriba, BorderLayout.NORTH);

        // Los logs, en pestañas, con aspecto de consola
        JTabbedPane logs = new JTabbedPane();
        logs.addTab(Textos.t("servidor.log.api"), new JScrollPane(logApi));
        if (servidor.usaNgrok()) logs.addTab(Textos.t("servidor.log.ngrok"), new JScrollPane(logNgrok));
        add(logs, BorderLayout.CENTER);

        botonArrancar.addActionListener(e -> arrancar());
        botonParar.addActionListener(e -> parar());

        comprobar();
        leerLogs();
        new Timer(CADA_COMPROBACION_MS, e -> comprobar()).start();
        new Timer(CADA_LOG_MS, e -> { if (isShowing()) leerLogs(); }).start();
    }

    private void comprobar() {
        Avisos.enSegundoPlano(
                () -> new Estado(servidor.responde(), servidor.tunelAbierto(), servidor.respondeDesdeInternet()),
                this::mostrarEstado,
                e -> mostrarEstado(new Estado(false, false, false)));
    }

    private void mostrarEstado(Estado estado) {
        tarjetaApi.mostrar(estado.api() ? Estilo.VERDE : Estilo.ROJO,
                Textos.t(estado.api() ? "servidor.encendido" : "servidor.apagado"));
        if (!servidor.usaNgrok()) {
            tarjetaInternet.mostrar(Estilo.GRIS_TEXTO, Textos.t("servidor.internet.no.usa"));
        } else if (estado.internet()) {
            tarjetaInternet.mostrar(Estilo.VERDE, Textos.t("servidor.internet.publicada"));
        } else if (estado.tunel()) {
            tarjetaInternet.mostrar(Estilo.AMBAR, Textos.t("servidor.internet.esperando"));
        } else {
            tarjetaInternet.mostrar(Estilo.ROJO, Textos.t("servidor.internet.cerrada"));
        }
        if (ocupado) return;
        boolean faltaAlgo = !estado.api() || (servidor.usaNgrok() && !estado.tunel());
        botonArrancar.setEnabled(faltaAlgo);
        botonParar.setEnabled(estado.api() || estado.tunel());
    }

    private void arrancar() {
        ejecutar("servidor.arrancando", () -> {
            servidor.arrancar();
            return true;
        });
    }

    private void parar() {
        if (!Avisos.confirmar(this, Textos.t("servidor.confirmar.parar"))) return;
        ejecutar("servidor.parando", servidor::parar);
    }

    // Arranca o para en segundo plano; mientras, los botones no responden y la tarjeta de la API dice qué pasa
    private void ejecutar(String claveMientras, Callable<Boolean> accion) {
        ocupado = true;
        botonArrancar.setEnabled(false);
        botonParar.setEnabled(false);
        tarjetaApi.mostrar(Estilo.AMBAR, Textos.t(claveMientras));
        Avisos.enSegundoPlano(accion, hecho -> {
            ocupado = false;
            if (!hecho) Avisos.informacion(this, Textos.t("servidor.no.arrancada.aqui"));
            comprobar();
        }, e -> {
            ocupado = false;
            Avisos.error(this, Avisos.mensajeDe(e));
            comprobar();
        });
    }

    // Lee los logs en segundo plano; si sigue leyendo los anteriores, no empieza otra lectura
    private void leerLogs() {
        if (leyendoLog) return;
        leyendoLog = true;
        Avisos.enSegundoPlano(
                () -> List.of(servidor.ultimasLineas(LINEAS_LOG), servidor.ultimasLineasNgrok(LINEAS_LOG)),
                lineas -> {
                    leyendoLog = false;
                    mostrarLog(logApi, lineas.get(0));
                    mostrarLog(logNgrok, lineas.get(1));
                },
                e -> {
                    leyendoLog = false;
                    logApi.setText(Avisos.mensajeDe(e));
                });
    }

    private static void mostrarLog(JTextArea area, List<String> lineas) {
        String texto = lineas.isEmpty() ? Textos.t("servidor.log.vacio") : String.join("\n", lineas);
        if (!texto.equals(area.getText())) {
            area.setText(texto);
            area.setCaretPosition(area.getDocument().getLength());
        }
    }

    private static JTextArea consola() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setBackground(Estilo.NEGRO);
        area.setForeground(new Color(0xE0E0E5));
        area.setCaretColor(Color.WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        return area;
    }

    /** Tarjeta de estado: un piloto de color, el nombre, cómo está y un detalle (la dirección). */
    private static class Tarjeta extends JPanel {
        private final JLabel piloto = new JLabel("●");
        private final JLabel estado = new JLabel(Textos.t("servidor.comprobando"));

        Tarjeta(String nombre, String detalle) {
            super(new BorderLayout(14, 0));
            Estilo.tarjeta(this, 18);
            piloto.setFont(piloto.getFont().deriveFont(30f));
            piloto.setForeground(Estilo.BORDE);
            add(piloto, BorderLayout.WEST);
            JPanel textos = new JPanel(new GridLayout(3, 1, 0, 2));
            textos.setOpaque(false);
            JLabel etiqueta = new JLabel(nombre.toUpperCase());
            etiqueta.setForeground(Estilo.GRIS_TEXTO);
            etiqueta.setFont(etiqueta.getFont().deriveFont(Font.BOLD, 11.5f));
            estado.setFont(estado.getFont().deriveFont(Font.BOLD, 17f));
            JLabel textoDetalle = new JLabel(detalle);
            textoDetalle.setForeground(Estilo.GRIS_TEXTO);
            textos.add(etiqueta);
            textos.add(estado);
            textos.add(textoDetalle);
            add(textos, BorderLayout.CENTER);
        }

        void mostrar(Color color, String texto) {
            piloto.setForeground(color);
            estado.setText(texto);
        }
    }
}
