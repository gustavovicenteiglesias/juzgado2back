package com.bezkoder.spring.data.jpa.pagingsorting;

import com.bezkoder.spring.data.jpa.pagingsorting.model.*;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.*;
import com.bezkoder.spring.data.jpa.pagingsorting.service.AltaInfraccion;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@EnabledIfEnvironmentVariable(named = "JUZGADO_TEST_PORT", matches = "[0-9]{4,5}")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "app.public-url=https://localhost",
        "app.google.client-id=mock", "app.google.client-secret=${random.uuid}",
        "spring.datasource.url=jdbc:mysql://127.0.0.1:${JUZGADO_TEST_PORT}/juzgado_test?connectionTimeZone=UTC&sslMode=REQUIRED",
        "spring.datasource.username=fixture", "spring.datasource.password=${JUZGADO_TEST_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.datasource.hikari.maximum-pool-size=3", "spring.datasource.hikari.connection-timeout=3000"
})
@AutoConfigureMockMvc(printOnlyOnFailure = false, print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@org.junit.jupiter.api.TestMethodOrder(org.junit.jupiter.api.MethodOrderer.OrderAnnotation.class)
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
            assertEquals(401, client.send(invalid, handler).statusCode());
        }
    }

    @org.springframework.boot.test.context.TestConfiguration
    static class SessionProbe {
        static volatile jakarta.servlet.http.HttpSession last;

        @org.springframework.context.annotation.Bean
        jakarta.servlet.http.HttpSessionListener observer() {
            return new jakarta.servlet.http.HttpSessionListener() {
                public void sessionCreated(jakarta.servlet.http.HttpSessionEvent event) {
                    last = event.getSession();
                }
            };
        }
    }

    @Test
    void realCookieRotationAndInactivity(@org.springframework.boot.test.web.server.LocalServerPort int port)
            throws Exception {
        authorize("timeout", ERole.ROLE_MODERATOR);
        try (var client = java.net.http.HttpClient.newHttpClient()) {
            String origin = "http://127.0.0.1:" + port;
            var handler = java.net.http.HttpResponse.BodyHandlers.ofString();
            var begin = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(
                    origin + "/oauth2/authorization/google")).header("X-Forwarded-Host", "invalid.example")
                    .header("X-Forwarded-Proto", "https").build(), handler);
            String cookie = begin.headers().firstValue("set-cookie").orElseThrow();
            assertTrue(cookie.contains("Secure") && cookie.contains("HttpOnly") && cookie.contains("SameSite=Lax"));
            assertFalse(cookie.toLowerCase().contains("domain="));
            var query = org.springframework.web.util.UriComponentsBuilder.fromUriString(
                    begin.headers().firstValue("location").orElseThrow()).build().getQueryParams();
            assertEquals("https://localhost/login/oauth2/code/google",
                    java.net.URLDecoder.decode(query.getFirst("redirect_uri"), StandardCharsets.UTF_8));
            provider.issue("timeout@example.invalid", "timeout-id", query.getFirst("nonce"), "");
            String old = cookie.split(";")[0];
            var callback = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(
                    origin + "/login/oauth2/code/google?code=test&state=" + query.getFirst("state")))
                    .header("Cookie", old).build(), handler);
            assertEquals(302, callback.statusCode());
            String fresh = callback.headers().firstValue("set-cookie").orElseThrow().split(";")[0];
            assertFalse(old.equals(fresh));
            var me = java.net.http.HttpRequest.newBuilder(java.net.URI.create(origin + "/api/auth/me"));
            assertEquals(401, client.send(me.setHeader("Cookie", old).build(), handler).statusCode());
            var read = me.setHeader("Cookie", fresh).build();
            assertEquals(200, client.send(read, handler).statusCode());
            assertEquals(1800, SessionProbe.last.getMaxInactiveInterval());
            SessionProbe.last.setMaxInactiveInterval(1);
            Thread.sleep(1300);
            assertEquals(401, client.send(read, handler).statusCode());
        }
    }

    static MockGoogle provider;

    @org.springframework.test.context.bean.override.convention.TestBean(methodName = "mockProvider")
    org.springframework.security.oauth2.client.registration.ClientRegistrationRepository registrations;

    static org.springframework.security.oauth2.client.registration.ClientRegistrationRepository mockProvider()
            throws Exception {
        provider = new MockGoogle();
        return provider.registration();
    }

    @org.junit.jupiter.api.AfterAll
    static void stopProvider() {
        if (provider != null) provider.close();
    }

    private User authorize(String name, ERole permission) {
        var role = roles.findByName(permission).orElseGet(() -> roles.saveAndFlush(new Role(null, permission)));
        var account = new User(name, name + "@example.invalid", java.util.UUID.randomUUID().toString());
        account.getRoles().add(role);
        accounts.saveAndFlush(account);
        sql.update("UPDATE users SET oidc_enabled=1 WHERE id=?", account.getId());
        return account;
    }

    private MockHttpSession login(String name, String sub, String variant, boolean success) throws Exception {
        var start = mvc.perform(get("https://localhost/oauth2/authorization/google").secure(true))
                .andExpect(status().is3xxRedirection()).andReturn();
        var session = (MockHttpSession) start.getRequest().getSession(false);
        String previous = session.getId();
        var query = org.springframework.web.util.UriComponentsBuilder.fromUriString(
                start.getResponse().getRedirectedUrl()).build().getQueryParams();
        assertEquals("code", query.getFirst("response_type"));
        assertEquals(java.util.Set.of("openid", "email", "profile"), java.util.Set.of(
                java.net.URLDecoder.decode(query.getFirst("scope"), StandardCharsets.UTF_8).split(" ")));
        assertNotNull(query.getFirst("nonce"));
        provider.issue(name + "@example.invalid", sub, query.getFirst("nonce"), variant);
        String state = java.net.URLDecoder.decode(query.getFirst("state"), StandardCharsets.UTF_8);
        mvc.perform(get("https://localhost/login/oauth2/code/google").secure(true).session(session)
                .with(request -> { request.setRequestedSessionId(previous); return request; })
                .param("code", "synthetic").param("state", variant.equals("state") ? "invalid" : state))
                .andExpect(redirectedUrl(success ? "/" : "/login?error=access"));
        if (success) assertNotEquals(previous, session.getId());
        else assertTrue(session.isInvalid());
        return session;
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"issuer", "audience", "expired", "nonce", "state",
            "signature", "unverified", "external", "unknown", "disabled"})
    void rejectsInvalidLogin(String reason) throws Exception {
        if (!reason.equals("unknown")) authorize(reason, ERole.ROLE_ADMIN);
        if (reason.equals("disabled")) sql.update("UPDATE users SET oidc_enabled=0 WHERE username=?", reason);
        long count = accounts.count();
        login(reason, "sub-" + reason, reason, false);
        assertEquals(count, accounts.count());
        assertEquals(0, sql.queryForObject("SELECT COUNT(*) FROM users WHERE username=? AND oidc_sub IS NOT NULL",
                Integer.class, reason));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "token_error,token_exchange,invalid_token_response",
            "grant_error,token_exchange,invalid_grant",
            "nonce,id_token,invalid_nonce",
            "signature,id_token,invalid_id_token",
            "state,session_state,authorization_request_not_found"
    })
    void diagnosesProviderFailureWithoutRecordingPayload(String variant, String phase, String code) throws Exception {
        try (var capture = new AuditCapture()) {
            login("sensitive-marker", "hidden-subject", variant, false);
            var line = capture.text();
            assertTrue(line.contains("oidc_denied phase=" + phase));
            assertTrue(line.contains("exception=OAuth2AuthenticationException"));
            assertTrue(line.contains("oauth_error=" + code));
            if (variant.equals("token_error")) {
                assertTrue(line.contains("http_status=401") && line.contains("nested_error=invalid_client"));
            }
            assertTrue(line.contains("session=true"));
            assertFalse(line.contains("sensitive-marker") || line.contains("hidden-subject")
                    || line.contains("synthetic") || line.contains("eyJ") || line.contains("example.invalid"));
        }
    }

    @Test
    void controlledLinkAndRevocation() throws Exception {
        var account = authorize("reader", ERole.ROLE_MODERATOR);
        var session = login("reader", "reader-id", "", true);
        var me = mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("ROLE_MODERATOR"))
                .andExpect(jsonPath("$.accessToken").doesNotExist()).andReturn();
        String token = json.readTree(me.getResponse().getContentAsByteArray()).required("csrfToken").asString();
        mvc.perform(get("/api/entregas").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/excel").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/infraciones").session(session).header("X-CSRF-TOKEN", token))
                .andExpect(status().isForbidden());
        login("reader", "substitute", "", false);
        authorize("duplicate", ERole.ROLE_ADMIN);
        login("duplicate", "reader-id", "", false);
        sql.update("DELETE FROM user_roles WHERE user_id=?", account.getId());
        mvc.perform(get("/api/entregas").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }

    @Test
    void prelinkedExternalAccountAndDisable() throws Exception {
        var account = authorize("externaluser", ERole.ROLE_USER);
        sql.update("UPDATE users SET oidc_issuer='https://accounts.google.com',oidc_sub=? WHERE id=?",
                "prelinked", account.getId());
        var session = login("externaluser", "prelinked", "external", true);
        mvc.perform(get("/api/infraciones").session(session)).andExpect(status().isForbidden());
        sql.update("UPDATE users SET oidc_enabled=0 WHERE id=?", account.getId());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }

    @Test
    void adminCsrfAndLogout() throws Exception {
        authorize("admin", ERole.ROLE_ADMIN);
        var session = login("admin", "admin-id", "", true);
        var me = mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk()).andReturn();
        String token = json.readTree(me.getResponse().getContentAsByteArray()).required("csrfToken").asString();
        mvc.perform(get("/api/test/admin").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/excel").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/infraciones").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/infraciones").session(session).header("X-CSRF-TOKEN", token)
                .contentType("application/json").content("{\"causa\":\"TEST-SESSION\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").session(session).header("X-CSRF-TOKEN", token))
                .andExpect(status().isNoContent());
        assertTrue(session.isInvalid());
        mvc.perform(get("/api/auth/me").cookie(new jakarta.servlet.http.Cookie("JSESSIONID", "expired")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void administrativeChangesAreAuditedAndInvalidateEvenRestoredAccess() throws Exception {
        var account = authorize("restore", ERole.ROLE_ADMIN);
        var session = login("restore", "restore-id", "", true);
        sql.update("UPDATE users SET oidc_enabled=0 WHERE id=?", account.getId());
        sql.update("UPDATE users SET oidc_enabled=1 WHERE id=?", account.getId());
        mvc.perform(get("/api/test/admin").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
        var events = sql.queryForList("SELECT event_type FROM access_events WHERE account_id=? ORDER BY id",
                String.class, account.getId());
        assertEquals(List.of("created_disabled", "granted", "enabled", "identity_changed", "disabled", "enabled"), events);
    }

    @Test
    void refusesInsecurePublicOrigin() {
        var config = new com.bezkoder.spring.data.jpa.pagingsorting.security.WebSecurityConfig();
        assertThrows(IllegalStateException.class, () -> config.registrations("mock", "test",
                java.net.URI.create("https://example.invalid"), false));
        assertThrows(IllegalStateException.class, () -> config.registrations("mock", "test",
                java.net.URI.create("http://example.invalid"), true));
    }

    @Test
    void passwordLoginUnavailable() throws Exception {
        mvc.perform(post("/api/auth/signin")).andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions alta(String body) throws Exception {
        return mvc.perform(post("/api/infraciones").with(user("alta").roles("ADMIN")).with(csrf())
                .contentType("application/json").content(body));
    }

    @Test
    @org.junit.jupiter.api.Order(1)
    @org.springframework.transaction.annotation.Transactional
    void primeraCausaIgnoraIdentificadoresDelCliente() throws Exception {
        assertEquals(0, cases.count());
        alta("""
                {"id":99999,"causa":"777","acta":"LAB-INICIAL"}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.causa").value("1"))
                .andExpect(jsonPath("$.acta").value("LAB-INICIAL"));
        assertEquals("1", sql.queryForObject("SELECT causa FROM infracciones", String.class));
        assertFalse(cases.existsById(99999L));
        alta("{}").andExpect(status().isCreated()).andExpect(jsonPath("$.causa").value("2"));
    }

    @Test
    @org.junit.jupiter.api.Order(2)
    @org.springframework.transaction.annotation.Transactional
    void ignoraHistoricasInvalidasSinReescribirlas() throws Exception {
        var originales = java.util.Arrays.asList(null, "", "   ", "0", "12/2025", "45A", "-10", "1.2", "9e8");
        for (String causa : originales) sql.update("INSERT INTO infracciones(causa) VALUES (?)", causa);
        alta("{}").andExpect(status().isCreated()).andExpect(jsonPath("$.causa").value("1"));
        assertEquals(originales, sql.queryForList("SELECT causa FROM infracciones ORDER BY id LIMIT 9", String.class));
    }

    @Test
    @org.junit.jupiter.api.Order(3)
    @org.springframework.transaction.annotation.Transactional
    void conservaDuplicadosYCerosYComparaPorValorNumerico() throws Exception {
        var originales = java.util.Arrays.asList("9", " 00100 ", "99", "99", "00000002", "7", "1000bis", null);
        for (String causa : originales) sql.update("INSERT INTO infracciones(causa) VALUES (?)", causa);
        alta("{}").andExpect(status().isCreated()).andExpect(jsonPath("$.causa").value("101"));
        assertEquals(originales, sql.queryForList("SELECT causa FROM infracciones ORDER BY id LIMIT 8", String.class));
        sql.update("INSERT INTO infracciones(causa) VALUES (?)", "9".repeat(80));
        alta("{}").andExpect(status().isCreated()).andExpect(jsonPath("$.causa").value("1" + "0".repeat(80)));
    }

    @Test
    @org.junit.jupiter.api.Order(4)
    @org.springframework.transaction.annotation.Transactional
    void noDesbordaLaColumnaNiReiniciaLaNumeracion() throws Exception {
        sql.update("INSERT INTO infracciones(causa) VALUES (?)", "9".repeat(255));
        alta("{}").andExpect(status().isConflict());
        assertEquals(1, cases.count());
    }

    @Test
    @org.junit.jupiter.api.Order(5)
    void errorDePersistenciaRevierteElAltaSinExponerDatos() throws Exception {
        long before = cases.count();
        alta(json.writeValueAsString(java.util.Map.of("acta", "X".repeat(256))))
                .andExpect(status().isInternalServerError()).andExpect(content().string(""));
        assertEquals(before, cases.count());
    }

    @Test
    @org.junit.jupiter.api.Order(6)
    void altasSimultaneasEnBaseVacia() throws Exception {
        assertEquals(0, cases.count());
        var salida = new java.util.concurrent.CyclicBarrier(8);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(8)) {
            var altas = new java.util.ArrayList<java.util.concurrent.Future<String>>();
            for (int i = 0; i < 8; i++) {
                altas.add(executor.submit(() -> {
                    salida.await(10, java.util.concurrent.TimeUnit.SECONDS);
                    var response = alta("{\"acta\":\"LAB-CONCURRENTE\"}").andExpect(status().isCreated())
                            .andReturn().getResponse();
                    return json.readTree(response.getContentAsByteArray()).required("causa").asString();
                }));
            }
            var numeros = new java.util.HashSet<String>();
            for (var result : altas) numeros.add(result.get(30, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(java.util.Set.of("1", "2", "3", "4", "5", "6", "7", "8"), numeros);
            assertEquals(8, sql.queryForObject("SELECT COUNT(DISTINCT causa) FROM infracciones", Integer.class));
        } finally {
            sql.update("DELETE FROM infracciones WHERE acta='LAB-CONCURRENTE'");
        }
    }

    @Test
    @org.junit.jupiter.api.Order(7)
    void dosServiciosIndependientesCoordinanPorInnoDb() throws Exception {
        assertEquals(0, cases.count());
        sql.update("INSERT INTO infracciones(causa, acta) VALUES ('41', 'LAB-BLOQUEO')");
        var uno = new AltaInfraccion(cases, transactions.getTransactionManager());
        var dos = new AltaInfraccion(cases, transactions.getTransactionManager());
        var inicio = new java.util.concurrent.CyclicBarrier(2);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 5; i++) {
                var resultados = new java.util.ArrayList<java.util.concurrent.Future<String>>();
                for (var servicio : List.of(uno, dos)) {
                    resultados.add(executor.submit(() -> {
                        var nueva = new Infraccione();
                        nueva.setActa("LAB-BLOQUEO");
                        inicio.await(10, java.util.concurrent.TimeUnit.SECONDS);
                        return servicio.guardar(nueva).getCausa();
                    }));
                }
                int esperado = 42 + i * 2;
                assertEquals(java.util.Set.of(String.valueOf(esperado), String.valueOf(esperado + 1)),
                        java.util.Set.of(resultados.get(0).get(), resultados.get(1).get()));
            }
            assertEquals(11, sql.queryForObject("SELECT COUNT(DISTINCT causa) FROM infracciones", Integer.class));
        } finally {
            sql.update("DELETE FROM infracciones WHERE acta='LAB-BLOQUEO'");
        }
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
        assertEquals(0, sql.queryForObject("""
                select count(*) from information_schema.tables where table_schema=database()
                and table_name='tutorials_seq'""", Integer.class));
        assertEquals("varchar", sql.queryForObject("""
                select data_type from information_schema.columns where table_schema=database()
                and table_name='roles' and column_name='name'""", String.class));
        long before = cases.count();
        transactions.executeWithoutResult(status -> {
            var item = fixture("100");
            assertTrue(item.getId() > 0);
            assertTrue(cases.existsById(item.getId()));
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
        mvc.perform(put("/api/infraciones/{id}/entrega", id).with(csrf()).with(user("a").roles("ADMIN"))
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
        mvc.perform(post("/api/infraciones/{id}/convenio", id).with(csrf()).with(user("a").roles("ADMIN"))
                .contentType("application/json").content("""
                        {"valor":"100.50","convenio":{"anticipo":0,"cant_cuotas":2,"valor_cuota":50.25,
                        "estado":false,"cuotas":[{"estado":false,"fecha_pago":"2024-03-30"},
                        {"estado":false,"fecha_pago":"2024-04-29"}]}}""")).andExpect(status().isCreated());
        return detail(id);
    }

    private ObjectNode detail(long id) throws Exception {
        return (ObjectNode) json.readTree(mvc.perform(get("/api/infraciones/{id}", id)
                .with(csrf()).with(user("a").roles("ADMIN"))).andExpect(status().isOk())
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
        mvc.perform(put("/api/infraciones/{id}", id).with(csrf()).with(user("a").roles("ADMIN"))
                .contentType("application/json").content(json.writeValueAsBytes(body))).andExpect(status().isOk());
        assertEquals(body.get("convenio"), detail(id).get("convenio"));
        assertEquals(51L, sql.queryForObject("select nro_recibo from pagos_cuotas where id=?", Long.class, installmentId));
    }

    @Test
    void allDocumentsAndRepeatedConnectionUse() throws Exception {
        authorize("reports", ERole.ROLE_MODERATOR);
        var session = login("reports", "reports-id", "", true);
        long id = fixture("401").getId();
        long cuota = agreement(id).at("/convenio/cuotas/0/id").asLong();
        for (String path : List.of("portada", "cedula", "cedulatitular", "oficio", "recibo", "recibocuotas",
                "recibocuotas/" + id + "/" + cuota, "reciboanticipo", "convenio", "convenio", "convenio", "convenio")) {
            var url = "/api/" + path + (path.contains("/") ? "" : "/" + id);
            var bytes = mvc.perform(get(url).session(session))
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

    private byte[] dashboard(String query, String role) throws Exception {
        return mvc.perform(get("/api/dashboard" + query).with(user("lab").roles(role)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void classificationPeriodsAndPrivacy() throws Exception {
        sql.update("""
                INSERT INTO infracciones(fecha,fecha_resolucion,intervino,acto_resolutorio,ley_ordenanza,articulo,nombre)
                VALUES ('2024-06-01','2024-05-31','TRANSITO',' pagado ','24449','10','PRIVADO'),
                       ('2024-06-30',NULL,'TRANSITO','NO PAGADO','24449','10','PRIVADO'),
                       ('2023-06-01','2024-06-12','TRANSITO','PAGO','24449','10','PRIVADO'),
                       (NULL,NULL,'TRANSITO',NULL,'24449','10','PRIVADO'),
                       ('0024-10-01','0024-01-01','TRANSITO','ACTA NULA','24449','10','PRIVADO'),
                       ('2024-06-09',NULL,'PRIVADO','PRIVADO','PRIVADO','12345678','PRIVADO')
                """);
        String dates = "?desde=2024-06-01&hasta=2024-06-30";
        var report = json.readTree(dashboard(dates + "&organismo=Tránsito", "MODERATOR"));
        assertEquals(2,report.at("/metrics/infracciones").asInt());
        assertEquals(1,report.at("/metrics/resoluciones").asInt());
        assertEquals(1,report.at("/metrics/anteriores").asInt());
        assertEquals(1,report.at("/previous/infracciones").asInt());
        assertEquals(1,report.at("/acts/Pago declarado").asInt());
        assertEquals(1,report.at("/acts/Sin clasificar").asInt());
        assertFalse(report.toString().contains("PRIVADO"));
        var all = json.readTree(dashboard("?organismo=Tránsito", "ADMIN"));
        assertEquals(2,all.at("/metrics/clasificadas").asInt());
        assertEquals(1,all.at("/metrics/sinFecha").asInt());
        assertEquals(1,all.at("/metrics/fechaInvalida").asInt());
        assertEquals(1,all.at("/metrics/resolucionInvalida").asInt());
        assertEquals(1,all.at("/acts/Ambiguo").asInt());
        assertEquals(1,all.at("/acts/Sin información").asInt());
        assertEquals(1,json.readTree(dashboard("/expedientes?acto=Nulidad&organismo=Tránsito","ADMIN")).size());
        assertFalse(json.readTree(dashboard("/opciones","ADMIN")).toString().contains("PRIVADO"));
        assertFalse(json.readTree(dashboard(dates,"ADMIN")).toString().contains("PRIVADO"));
        mvc.perform(get("/api/dashboard").param("tipo","24449 · Art. 10").with(user("u").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.metrics.infracciones").value(5));
    }

    @Test
    void dashboardValidatesFiltersAndEmptyResults() throws Exception {
        for (String query : List.of("?desde=2024-01-01","?desde=2024-01-02&hasta=2024-01-01",
                "?tipo=12345678","?organismo=DESCONOCIDO","?acto=PAG","/expedientes?page=-1")) {
            mvc.perform(get("/api/dashboard" + query).with(user("lab").roles("ADMIN")))
                    .andExpect(status().isBadRequest());
        }
        var empty = json.readTree(dashboard("?desde=2044-01-01&hasta=2044-02-02","ADMIN"));
        assertEquals(0,empty.at("/metrics/infracciones").asInt());
        assertTrue(empty.get("acts").isEmpty());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.test.context.jdbc.Sql("/dashboard-volume.sql")
    void dashboardVolumeAndExcel() throws Exception {
        String period = "?desde=2013-01-01&hasta=2026-12-16";
        var folder = java.nio.file.Files.createDirectories(java.nio.file.Path.of("target","dashboard"));
        for (String suffix : List.of("",period,"/opciones","/excel"+period)) {
            long start = System.nanoTime();
            byte[] response = dashboard(suffix,"MODERATOR");
            System.out.println("Dashboard aggregate " + suffix + " ms=" + (System.nanoTime()-start)/1000000);
            String file = suffix.isEmpty() ? "all.json" : suffix.startsWith("/excel") ? "gestion.xlsx" :
                    suffix.startsWith("/opciones") ? "options.json" : "range.json";
            java.nio.file.Files.write(folder.resolve(file),response);
        }
        var result = json.readTree(java.nio.file.Files.readAllBytes(folder.resolve("all.json")));
        var m = result.get("metrics");
        assertTrue(m.get("infracciones").asLong()>=15801);
        assertEquals(191,m.get("convenios").asInt());
        assertEquals(829,m.get("declaradas").asInt());
        assertEquals(820,m.get("registradas").asInt());
        assertEquals(165,m.get("marcadas").asInt());
        assertEquals(24,m.get("sinRecibo").asInt());
        assertEquals(2,m.get("reciboSinMarca").asInt());
        assertEquals(2,m.get("planesInconsistentes").asInt());
        assertEquals(20,json.readTree(dashboard("/expedientes","ADMIN")).size());
        try (var zip = new java.util.zip.ZipFile(folder.resolve("gestion.xlsx").toFile())) {
            var sheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"));
            String xml = new String(sheet.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(xml.contains("Fecha de infracción") && xml.contains("Vencimiento programado"));
            assertFalse(xml.contains("PRIVADO") || xml.contains("<f>"));
        }
        sql.update("INSERT INTO convenio(fk_infracciones,cant_cuotas) VALUES(100001,1)");
        var more = json.readTree(dashboard("","ADMIN"));
        assertEquals(m.get("infracciones"), more.at("/metrics/infracciones"));
        assertEquals(192,more.at("/metrics/convenios").asInt());
    }
}
