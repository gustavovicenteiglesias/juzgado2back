package com.bezkoder.spring.data.jpa.pagingsorting;

import net.sf.jasperreports.engine.JasperCompileManager;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class JasperTemplatesTest {
    @ParameterizedTest
    @ValueSource(strings = {"Cedula", "Cedula2026", "Convenio", "oficio", "oficionuevo", "PortadaJuzgado2", "recibo"})
    void compileLocalTemplate(String name) throws Exception {
        try (var source = getClass().getResourceAsStream("/reports/" + name + ".jrxml")) {
            assertNotNull(source);
            byte[] bytes = source.readAllBytes();
            var xml = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
            assertFalse(xml.contains("https://") || xml.contains("http://") || xml.contains("file:"));
            assertFalse(xml.contains("kind=\"subreport\"") || xml.contains("<template"));
            if (xml.contains("kind=\"image\"")) {
                assertTrue(xml.contains("<expression><![CDATA[\"reports/logo.png\"]]></expression>"));
                assertNotNull(getClass().getResource("/reports/logo.png"));
            }
            assertNotNull(JasperCompileManager.compileReport(new java.io.ByteArrayInputStream(bytes)));
        }
    }
}
