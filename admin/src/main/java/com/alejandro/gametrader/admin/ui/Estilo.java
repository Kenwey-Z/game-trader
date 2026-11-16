package com.alejandro.gametrader.admin.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JSplitPane;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Map;

/**
 * Aspecto del panel, con la misma paleta que la app: blanco, negro y grises, y el rojo solo para lo peligroso.
 * Todo lo visual común está aquí, para que las ventanas solo digan qué botón es el principal o cuál es peligroso.
 */
public final class Estilo {

    public static final Color NEGRO = new Color(0x16161A);
    public static final Color FONDO = new Color(0xF4F4F6);
    public static final Color TARJETA = Color.WHITE;
    public static final Color BORDE = new Color(0xE0E0E5);
    public static final Color GRIS_TEXTO = new Color(0x6B6B72);
    public static final Color MENU_MARCADO = new Color(0x2A2A2F);
    public static final Color VERDE = new Color(0x2E7D32);
    public static final Color ROJO = new Color(0xB3261E);
    public static final Color AMBAR = new Color(0xB26A00);

    private Estilo() {
    }

    /** Pone FlatLaf con la paleta de Game Trader. Se llama una vez, al arrancar. */
    public static void aplicar() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#16161A"));
        FlatLightLaf.setup();
        UIManager.put("defaultFont", UIManager.getFont("defaultFont").deriveFont(13.5f));
        UIManager.put("Panel.background", FONDO);
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Button.margin", new Insets(6, 14, 6, 14));
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDE));
        UIManager.put("Table.rowHeight", 30);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", new Color(0xEDEDF0));
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
        UIManager.put("Table.selectionBackground", new Color(0xE4E4EA));
        UIManager.put("Table.selectionForeground", NEGRO);
        UIManager.put("Table.selectionInactiveBackground", new Color(0xECECF0));
        UIManager.put("Table.selectionInactiveForeground", NEGRO);
        UIManager.put("TableHeader.height", 32);
        UIManager.put("TableHeader.background", new Color(0xF7F7F9));
        UIManager.put("TableHeader.bottomSeparatorColor", BORDE);
        UIManager.put("TabbedPane.underlineColor", NEGRO);
        UIManager.put("TabbedPane.tabHeight", 36);
        UIManager.put("SplitPane.dividerSize", 10);
        UIManager.put("SplitPaneDivider.style", "plain");
    }

    /** El botón de la acción principal de la pantalla: negro con letra blanca. */
    public static <B extends AbstractButton> B principal(B boton) {
        boton.putClientProperty("FlatLaf.style",
                "background: #16161A; foreground: #FFFFFF; hoverBackground: #2A2A2F; pressedBackground: #34343A; "
                        + "borderColor: #16161A; focusedBorderColor: #16161A; disabledText: #A4A4AC");
        return boton;
    }

    /** Un botón de una acción que no se puede deshacer o que afecta a un usuario (borrar, bloquear): letra roja. */
    public static <B extends AbstractButton> B peligro(B boton) {
        boton.putClientProperty("FlatLaf.style", "foreground: #B3261E");
        return boton;
    }

    /** Una "tarjeta": fondo blanco con borde suave, como las de la app. */
    public static <C extends JComponent> C tarjeta(C componente, int margen) {
        componente.setOpaque(true);
        componente.setBackground(TARJETA);
        componente.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(margen, margen, margen, margen)));
        return componente;
    }

    /**
     * Pone la división de un JSplitPane en una proporción la primera vez que tiene tamaño. Antes no se puede, y Swing
     * la colocaría según el tamaño preferido de cada lado, que deja la tabla estrecha.
     */
    public static JSplitPane dividir(JSplitPane division, double proporcion) {
        division.setResizeWeight(proporcion);
        division.setBorder(null);
        division.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (division.getWidth() == 0 || Boolean.TRUE.equals(division.getClientProperty("gt.colocada"))) return;
                division.putClientProperty("gt.colocada", true);
                division.setDividerLocation(proporcion);
            }
        });
        return division;
    }
}
