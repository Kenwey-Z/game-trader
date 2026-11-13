package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.Textos;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Modelo de una JTable a partir de una lista de objetos: cada columna dice su título (clave de textos), su tipo
 * (para ordenar bien los números) y cómo sacar su valor de cada fila. Lo usan la tabla de usuarios y la de anuncios.
 */
public class ModeloTabla<T> extends AbstractTableModel {

    // La primera columna de las dos tablas es el Id: un número corto
    private static final int ANCHO_COLUMNA_ID = 60;

    public record Columna<T>(String claveTitulo, Class<?> tipo, Function<T, Object> valor) {
    }

    private final List<Columna<T>> columnas;
    private List<T> filas = new ArrayList<>();

    public ModeloTabla(List<Columna<T>> columnas) {
        this.columnas = columnas;
    }

    /**
     * Crea la tabla con lo común a todas: una fila elegida cada vez, ordenar al pulsar una cabecera, la columna Id
     * estrecha y los precios con coma decimal y el símbolo del euro
     */
    public JTable crearTabla() {
        JTable tabla = new JTable(this);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setRowHeight(26);
        tabla.getColumnModel().getColumn(0).setMaxWidth(ANCHO_COLUMNA_ID);
        NumberFormat formatoPrecio = NumberFormat.getNumberInstance(Locale.getDefault());
        formatoPrecio.setMinimumFractionDigits(2);
        formatoPrecio.setMaximumFractionDigits(2);
        tabla.setDefaultRenderer(BigDecimal.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setHorizontalAlignment(RIGHT);
                setText(valor == null ? "" : formatoPrecio.format(valor) + " €");
            }
        });
        return tabla;
    }

    public void cambiarFilas(List<T> nuevas) {
        filas = new ArrayList<>(nuevas);
        fireTableDataChanged();
    }

    public T fila(int indice) {
        return filas.get(indice);
    }

    @Override
    public int getRowCount() {
        return filas.size();
    }

    @Override
    public int getColumnCount() {
        return columnas.size();
    }

    @Override
    public String getColumnName(int columna) {
        return Textos.t(columnas.get(columna).claveTitulo());
    }

    @Override
    public Class<?> getColumnClass(int columna) {
        return columnas.get(columna).tipo();
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        return columnas.get(columna).valor().apply(filas.get(fila));
    }
}
