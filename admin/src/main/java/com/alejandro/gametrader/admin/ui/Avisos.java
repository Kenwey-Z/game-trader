package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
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
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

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

    public static String fechaHora(LocalDateTime fecha) {
        return fecha == null ? "" : FORMATO_FECHA_HORA.format(fecha);
    }

    /**
     * Confirma una acción de moderación pidiendo un motivo, que es opcional y queda en el registro. Devuelve el
     * motivo (vacío si no se escribe nada) o null si se cancela.
     */
    public static String pedirMotivo(Component padre, String pregunta) {
        return pedirMotivo(padre, pregunta, Textos.t("motivo.pregunta"));
    }

    /** Igual, pero con otra explicación encima del motivo (por ejemplo, que lo verá el vendedor). */
    public static String pedirMotivo(Component padre, String pregunta, String explicacion) {
        JTextArea motivo = new JTextArea(3, 36);
        motivo.setLineWrap(true);
        motivo.setWrapStyleWord(true);
        Object[] contenido = {pregunta, " ", explicacion, new JScrollPane(motivo)};
        int opcion = JOptionPane.showConfirmDialog(padre, contenido, Textos.t("app.titulo"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        return opcion == JOptionPane.OK_OPTION ? motivo.getText().trim() : null;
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
