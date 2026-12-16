package com.bezkoder.spring.data.jpa.pagingsorting;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.sql.Date;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import net.sf.jasperreports.engine.*;

/** Standalone, no Spring or database. Run on the target OS with the packaged application classpath. */
public class ReportFontProbe {
    public static void main(String[] args) throws Exception {
        var families = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        if (!families.contains("Arial")) {
            throw new IllegalStateException("Arial is missing. Verify font availability and licensing.");
        }
        for (int style : List.of(Font.PLAIN, Font.BOLD, Font.ITALIC, Font.BOLD | Font.ITALIC)) {
            Font font = new Font("Arial", style, 10);
            if (font.canDisplayUpTo("Muñoz García • Córdoba $ 50,25") != -1) {
                throw new IllegalStateException("Missing glyphs in " + font.getFontName());
            }
            System.out.println(font.getFontName());
        }
        for (String name : List.of("Cedula", "Cedula2026", "Convenio", "oficio", "oficionuevo", "PortadaJuzgado2", "recibo")) {
            try (var input = ReportFontProbe.class.getResourceAsStream("/reports/" + name + ".jrxml")) {
                var report = JasperCompileManager.compileReport(input);
                var params = new HashMap<String, Object>();
                for (var parameter : report.getParameters()) {
                    if (parameter.isSystemDefined()) continue;
                    Object value = switch (parameter.getValueClassName()) {
                        case "java.lang.String" -> "Prueba Ñó";
                        case "java.sql.Date", "java.util.Date" -> Date.valueOf("2024-02-29");
                        case "java.lang.Float" -> 50.25f;
                        case "java.lang.Long" -> 1L;
                        case "java.lang.Integer" -> 2;
                        case "java.lang.Boolean" -> false;
                        default -> null;
                    };
                    params.put(parameter.getName(), value);
                }
                var print = JasperFillManager.fillReport(report, params, new JREmptyDataSource());
                if (print.getPages().isEmpty()) throw new IllegalStateException(name);
                System.out.println(name + " PDF bytes " + JasperExportManager.exportReportToPdf(print).length);
            }
        }
    }
}
