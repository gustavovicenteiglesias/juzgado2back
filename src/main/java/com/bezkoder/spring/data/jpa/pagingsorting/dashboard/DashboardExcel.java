package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.*;

// One worksheet with inline strings and numeric cells. No formulas or external resources.
final class DashboardExcel {
    private static void entry(ZipOutputStream zip, String path, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static void row(StringBuilder xml, Object... values) {
        xml.append("<row>");
        for (var value : values) {
            if (value instanceof Number) xml.append("<c><v>").append(value).append("</v></c>");
            else xml.append("<c t=\"inlineStr\"><is><t>").append(value == null ? "Todos" :
                    value.toString().replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"))
                    .append("</t></is></c>");
        }
        xml.append("</row>");
    }

    private static void section(StringBuilder xml, String name, Map<String,Long> data) {
        data.forEach((label,count) -> row(xml,name,label,count));
    }

    private static void series(StringBuilder xml, String name, Map<String,Long> data) {
        var annual = new java.util.TreeMap<String,Long>();
        data.forEach((period,count) -> annual.merge(period.substring(0,4),count,Long::sum));
        section(xml,name + " · anual",annual);
        section(xml,name + " · mensual",data);
    }

    static byte[] write(DashboardResult data) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            entry(zip,"[Content_Types].xml","""
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>""");
            String rel = """
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/%s" Target="%s"/>
                </Relationships>""";
            entry(zip,"_rels/.rels",rel.formatted("officeDocument","xl/workbook.xml"));
            entry(zip,"xl/_rels/workbook.xml.rels",rel.formatted("worksheet","worksheets/sheet1.xml"));
            entry(zip,"xl/workbook.xml","""
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                   xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                   <sheets><sheet name="Gestión" sheetId="1" r:id="rId1"/></sheets>
                </workbook>""");
            var xml = new StringBuilder("""
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <cols><col min="1" max="3" width="42" customWidth="1"/></cols><sheetData>
                """);
            var f = data.filters();
            row(xml,"Juzgado de Faltas II","Corte",data.corte());
            row(xml,"Período inclusivo", f.desde(), f.hasta());
            if (f.previous()!=null) row(xml,"Comparación",f.previous().desde(),f.previous().hasta());
            row(xml,"Organismo",f.organismo());
            row(xml,"Tipo",f.tipo());
            row(xml,"Acto",f.acto());
            row(xml,"Convenios y cuotas","Por fecha de infracción");
            row(xml,"Actos preliminares","Las marcas no acreditan cobros");
            row(xml,"Grupo","Indicador","Cantidad");
            section(xml,"Actual",data.metrics());
            long total = data.metrics().get("infracciones");
            if (total > 0) row(xml,"Actos preliminares","Cobertura (%)",100.0*data.metrics().get("clasificadas")/total);
            for (String key : java.util.List.of("infracciones","resoluciones","convenios","registradas")) {
                long before = data.previous().getOrDefault(key,0L);
                if (before>0) row(xml,"Variación interanual (%)",key,100.0*(data.metrics().get(key)-before)/before);
            }
            section(xml,"Año anterior",data.previous());
            series(xml,"Fecha de infracción",data.infractions());
            series(xml,"Fecha de resolución",data.resolutions());
            series(xml,"Vencimiento programado",data.scheduled());
            section(xml,"Acto preliminar",data.acts());
            section(xml,"Organismo",data.organisms());
            section(xml,"Norma y artículo",data.types());
            entry(zip,"xl/worksheets/sheet1.xml",xml.append("</sheetData></worksheet>").toString());
        }
        return bytes.toByteArray();
    }
}
