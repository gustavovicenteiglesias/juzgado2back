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
            assertFalse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8).contains("https://"));
            assertNotNull(JasperCompileManager.compileReport(new java.io.ByteArrayInputStream(bytes)));
        }
    }
}
