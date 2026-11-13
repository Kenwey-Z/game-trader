package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Utilidades de la interfaz: mensajes, confirmaciones, fechas y trabajos en segundo plano. */
public final class Avisos {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Avisos() {
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, Textos.t("error.titulo"), JOptionPane.ERROR_MESSAGE);
    }

    public static void informacion(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, Textos.t("app.titulo"), JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, Textos.t("app.titulo"),
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Mensaje claro para el administrador: si es un problema de conexión, se le dice que revise MySQL */
    public static String mensajeDe(Exception e) {
        Throwable causa = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
        boolean sinConexion = causa instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("08");
        return Textos.t(sinConexion ? "error.conexion" : "error.generico", causa.getMessage());
    }

    public static String fecha(LocalDateTime fecha) {
        return fecha == null ? "" : FORMATO_FECHA.format(fecha);
    }

    /**
     * Hace [trabajo] fuera del hilo de la interfaz (las consultas a MySQL pueden tardar) y después, ya en el hilo
     * de la interfaz, llama a [alTerminar] con el resultado o a [alFallar] con el error
     */
    public static <T> void enSegundoPlano(Callable<T> trabajo, Consumer<T> alTerminar, Consumer<Exception> alFallar) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return trabajo.call();
            }

            @Override
            protected void done() {
                try {
                    alTerminar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    alFallar.accept(e.getCause() instanceof Exception causa ? causa : e);
                }
            }
        }.execute();
    }
}
