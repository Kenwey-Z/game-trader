package com.alejandro.gametrader.admin.informes;

import com.alejandro.gametrader.admin.Textos;
import com.alejandro.gametrader.admin.datos.ConexionBD;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Genera los informes en PDF con JasperReports. Cada plantilla (.jrxml) lleva su propia consulta SQL, así que
 * aquí solo se compila, se rellena con una conexión JDBC y se exporta. Los textos del informe salen del mismo
 * archivo de idiomas que la app, así que el PDF sale en castellano o en gallego.
 */
public class GeneradorInformes {

    private final ConexionBD conexion;

    public GeneradorInformes(ConexionBD conexion) {
        this.conexion = conexion;
    }

    public void generar(TipoInforme tipo, Path destino) throws JRException, SQLException, IOException {
        JasperReport informe = compilar(tipo);
        Map<String, Object> parametros = new HashMap<>();
        parametros.put(JRParameter.REPORT_RESOURCE_BUNDLE, Textos.recursos());
        parametros.put(JRParameter.REPORT_LOCALE, Locale.getDefault());
        try (Connection c = conexion.abrir()) {
            JasperPrint relleno = JasperFillManager.fillReport(informe, parametros, c);
            JasperExportManager.exportReportToPdfFile(relleno, destino.toString());
        }
    }

    /** Compila la plantilla. Es estático para que las pruebas puedan comprobar que todas compilan */
    static JasperReport compilar(TipoInforme tipo) throws JRException, IOException {
        String ruta = "/informes/" + tipo.archivo() + ".jrxml";
        try (InputStream plantilla = GeneradorInformes.class.getResourceAsStream(ruta)) {
            if (plantilla == null) throw new IOException("Falta la plantilla " + ruta);
            return JasperCompileManager.compileReport(plantilla);
        }
    }
}
