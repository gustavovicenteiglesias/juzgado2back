package com.bezkoder.spring.data.jpa.pagingsorting;

import com.bezkoder.spring.data.jpa.pagingsorting.model.*;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.*;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@EnabledIfEnvironmentVariable(named = "JUZGADO_TEST_PORT", matches = "[0-9]{4,5}")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "spring.datasource.url=jdbc:mysql://127.0.0.1:${JUZGADO_TEST_PORT}/juzgado_test?connectionTimeZone=UTC&sslMode=REQUIRED",
        "spring.datasource.username=fixture", "spring.datasource.password=${JUZGADO_TEST_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.datasource.hikari.maximum-pool-size=3", "spring.datasource.hikari.connection-timeout=3000"
})
@AutoConfigureMockMvc(printOnlyOnFailure = false, print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ContextConfiguration(initializers = EndpointSecurityTest.SyntheticKey.class)
class Mysql84Test {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired InfracionesRepository cases;
    @Autowired EntregaRepository deliveries;
    @Autowired HikariDataSource pool;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate sql;

    @Autowired UserRepository accounts;
    @Autowired RoleRepository roles;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test
    void loopbackHttpContract(@org.springframework.boot.test.web.server.LocalServerPort int port) throws Exception {
        try (var client = java.net.http.HttpClient.newHttpClient()) {
            String origin = "http://127.0.0.1:" + port;
            var handler = java.net.http.HttpResponse.BodyHandlers.ofString();
            var read = java.net.http.HttpRequest.newBuilder().GET();
            assertEquals("Public Content.", client.send(read.uri(java.net.URI.create(origin + "/api/test/all")).build(), handler).body());
            assertEquals(401, client.send(read.uri(java.net.URI.create(origin + "/api/infraciones")).build(), handler).statusCode());
            assertEquals(401, client.send(read.uri(java.net.URI.create(origin + "/error")).build(), handler).statusCode());
            var invalid = java.net.http.HttpRequest.newBuilder(java.net.URI.create(origin + "/api/auth/signin"))
                    .header("Content-Type", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString("{}")).build();
            assertEquals(400, client.send(invalid, handler).statusCode());
        }
    }

    @Test
    void tokenUsesCurrentDatabasePermissions() throws Exception {
        var role = new Role();
        role.setName(ERole.ROLE_MODERATOR);
        roles.saveAndFlush(role);
        String credential = java.util.UUID.randomUUID().toString();
        var account = new User("lectura", "lectura@example.invalid", encoder.encode(credential));
        account.getRoles().add(role);
        accounts.saveAndFlush(account);
        var login = mvc.perform(post("/api/auth/signin").contentType("application/json")
                .content(json.writeValueAsBytes(java.util.Map.of("username", "lectura", "password", credential))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("ROLE_MODERATOR"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsByteArray();
        String bearer = "Bearer " + json.readTree(login).required("accessToken").asString();
        mvc.perform(get("/api/entregas").header("Authorization", bearer)).andExpect(status().isOk());
        mvc.perform(post("/api/infraciones").header("Authorization", bearer)).andExpect(status().isForbidden());
        account.getRoles().clear();
        accounts.saveAndFlush(account);
        mvc.perform(get("/api/entregas").header("Authorization", bearer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/entregas").header("Authorization", bearer + "xx")).andExpect(status().isUnauthorized());
    }

    private Infraccione fixture(String cause) {
        var item = new Infraccione();
        item.setCausa(cause);
        item.setNombre("Muñoz Sintético");
        item.setNombreTitular("García Sintético");
        item.setDireccion("Calle de Prueba 123");
        item.setDireccionTitular("Calle de Prueba 456");
        item.setLocalidad("Localidad de prueba");
        item.setLocalidadTitular("Localidad de prueba");
        item.setProvincia("Buenos Aires");
        item.setProvinciaTitular("Buenos Aires");
        item.setCodigoPostal("2760");
        item.setArticulo("12");
        item.setLeyOrdenanza("ORD-PRUEBA");
        item.setInciso("A");
        item.setDescripcion("DATOS SINTÉTICOS - SIN VALIDEZ");
        item.setAgente("SIMULACIÓN");
        item.setVehiculo("Vehículo de prueba");
        item.setMotor("MOTOR-TEST");
        item.setChasis("CHASIS-TEST");
        item.setFecha(Date.valueOf("2024-02-29"));
        item.setFechaResolucion(Date.valueOf("2024-03-01"));
        item.setActa("F-123");
        item.setActoResolutorio("PRUEBA SIN VALIDEZ");
        item.setValor("100.50");
        item.setUnidadValor(1.25f);
        item.setDni("11111111");
        item.setDniTitular("22222222");
        item.setDominio("AA000XX");
        item.setCpTitular("2760");
        return cases.saveAndFlush(item);
    }

    @Test
    void engineKeysAndRollback() {
        assertEquals("8.4.5", sql.queryForObject("select version()", String.class));
        assertEquals("+00:00", sql.queryForObject("select @@session.time_zone", String.class));
        assertEquals(2, sql.queryForObject("""
                select count(*) from information_schema.key_column_usage where table_schema=database()
                and ((table_name='convenio' and referenced_table_name='infracciones')
                or (table_name='pagos_cuotas' and referenced_table_name='convenio'))""", Integer.class));
        assertEquals(1, sql.queryForObject("""
                select count(*) from information_schema.tables where table_schema=database()
                and table_name='tutorials_seq'""", Integer.class));
        assertEquals("varchar", sql.queryForObject("""
                select data_type from information_schema.columns where table_schema=database()
                and table_name='roles' and column_name='name'""", String.class));
        long before = cases.count();
        transactions.executeWithoutResult(status -> {
            var item = fixture("100");
            assertTrue(item.getId() > 0);
            assertEquals(item.getId(), cases.findByLastCausa().orElseThrow().getId());
            status.setRollbackOnly();
        });
        assertEquals(before, cases.count());
    }

    @Test
    void queriesAndDeliveryRoundTrip() throws Exception {
        long id = fixture("201").getId();
        var delivery = new Entrega();
        delivery.setNombre("DOMINIO");
        long option = deliveries.saveAndFlush(delivery).getId();
        mvc.perform(put("/api/infraciones/{id}/entrega", id).with(user("a").roles("ADMIN"))
                .contentType("application/json").content("{\"entregaIds\":[" + option + "]}"))
                .andExpect(status().isOk());
        assertEquals(1, cases.findWithEntregasById(id).orElseThrow().getEntregas().size());
        for (var filter : List.of("nombre:Muñoz", "acta:F-123", "causa:201", "dni:1111", "dominio:AA000",
                "nombreTitular:García", "dniTitular:2222")) {
            var pair = filter.split(":");
            mvc.perform(get("/api/infraciones").param("campo", pair[0]).param("title", pair[1])
                    .param("sort", "id,desc").with(user("m").roles("MODERATOR")))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.currentPage").value(0))
                    .andExpect(jsonPath("$.totalItems").isNumber())
                    .andExpect(jsonPath("$.infracciones[0].cpTitular").value("2760"))
                    .andExpect(jsonPath("$.infracciones[0].fecha").value("2024-02-29"))
                    .andExpect(jsonPath("$.infracciones[0].fechaResolucion").value("2024-03-01"))
                    .andExpect(jsonPath("$.infracciones[0].valor").value("100.50"))
                    .andExpect(jsonPath("$.infracciones[0].unidadValor").value(1.25));
        }
    }

    private ObjectNode agreement(long id) throws Exception {
        mvc.perform(post("/api/infraciones/{id}/convenio", id).with(user("a").roles("ADMIN"))
                .contentType("application/json").content("""
                        {"valor":"100.50","convenio":{"anticipo":0,"cant_cuotas":2,"valor_cuota":50.25,
                        "estado":false,"cuotas":[{"estado":false,"fecha_pago":"2024-03-30"},
                        {"estado":false,"fecha_pago":"2024-04-29"}]}}""")).andExpect(status().isCreated());
        return detail(id);
    }

    private ObjectNode detail(long id) throws Exception {
        return (ObjectNode) json.readTree(mvc.perform(get("/api/infraciones/{id}", id)
                .with(user("a").roles("ADMIN"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.convenio.id").isNumber())
                .andExpect(jsonPath("$.convenio.cuotas.length()").value(2))
                .andExpect(jsonPath("$.convenio.valor_cuota").value(50.25))
                .andReturn().getResponse().getContentAsByteArray());
    }

    @Test
    void savesExistingInstallmentWithoutReplacingIds() throws Exception {
        long id = fixture("301").getId();
        var body = agreement(id);
        var installment = (ObjectNode) body.at("/convenio/cuotas/0");
        assertTrue(installment.required("fecha_pago").asString().matches("2024-(03-30|04-29)"));
        long installmentId = installment.required("id").asLong();
        installment.put("estado", true).put("nro_recibo", 51);
        mvc.perform(put("/api/infraciones/{id}", id).with(user("a").roles("ADMIN"))
                .contentType("application/json").content(json.writeValueAsBytes(body))).andExpect(status().isOk());
        assertEquals(body.get("convenio"), detail(id).get("convenio"));
        assertEquals(51L, sql.queryForObject("select nro_recibo from pagos_cuotas where id=?", Long.class, installmentId));
    }

    @Test
    void allDocumentsAndRepeatedConnectionUse() throws Exception {
        long id = fixture("401").getId();
        long cuota = agreement(id).at("/convenio/cuotas/0/id").asLong();
        for (String path : List.of("portada", "cedula", "cedulatitular", "oficio", "recibo", "recibocuotas",
                "recibocuotas/" + id + "/" + cuota, "reciboanticipo", "convenio", "convenio", "convenio", "convenio")) {
            var url = "/api/" + path + (path.contains("/") ? "" : "/" + id);
            var bytes = mvc.perform(get(url).with(user("m").roles("MODERATOR")))
                    .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                    .andReturn().getResponse().getContentAsByteArray();
            assertTrue(new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"), path);
            assertTrue(new String(bytes, StandardCharsets.ISO_8859_1).trim().endsWith("%%EOF"), path);
            try (var reader = new com.lowagie.text.pdf.PdfReader(bytes)) {
                assertTrue(reader.getNumberOfPages() > 0, path);
                var resources = reader.getPageN(1).getAsDict(com.lowagie.text.pdf.PdfName.RESOURCES);
                assertNotNull(resources.getAsDict(com.lowagie.text.pdf.PdfName.FONT), path);
                if (!path.startsWith("recibo")) {
                    assertNotNull(resources.getAsDict(com.lowagie.text.pdf.PdfName.XOBJECT), path);
                }
                var extractor = new com.lowagie.text.pdf.parser.PdfTextExtractor(reader);
                assertFalse(extractor.getTextFromPage(1).isBlank(), path);
            }
            var samples = java.nio.file.Files.createDirectories(java.nio.file.Path.of("target", "pdf-samples"));
            String name = path.contains("/") ? "recibocuota-individual" : path;
            java.nio.file.Files.write(samples.resolve(name + ".pdf"), bytes);
            assertEquals(0, pool.getHikariPoolMXBean().getActiveConnections(), path);
        }
    }
}
