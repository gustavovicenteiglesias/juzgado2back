package com.bezkoder.spring.data.jpa.pagingsorting;

import com.bezkoder.spring.data.jpa.pagingsorting.model.*;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.*;
import com.bezkoder.spring.data.jpa.pagingsorting.security.WebSecurityConfig;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;

import javax.sql.DataSource;
import java.util.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(properties = {"app.google.client-id=mock", "app.google.client-secret=${random.uuid}",
        "app.public-url=https://localhost"})
@Import(WebSecurityConfig.class)
class EndpointSecurityTest {
    @MockitoBean com.bezkoder.spring.data.jpa.pagingsorting.security.LocalAccess users;
    @Autowired MockMvc mvc;
    @MockitoBean com.bezkoder.spring.data.jpa.pagingsorting.dashboard.DashboardService dashboard;
    @Autowired ObjectMapper json;
    @MockitoBean InfracionesRepository cases;
    @MockitoBean com.bezkoder.spring.data.jpa.pagingsorting.service.AltaInfraccion alta;
    @MockitoBean EntregaRepository deliveries;
    @MockitoBean PagosCuotasRepository payments;
    @MockitoBean DataSource dataSource;

    @Test
    void missingSessionIsDiagnosedWithoutExposingCallback() throws Exception {
        try (var capture = new AuditCapture()) {
            mvc.perform(get("https://localhost/login/oauth2/code/google").secure(true)
                            .param("state", "marker-state").param("code", "marker-code"))
                    .andExpect(redirectedUrl("/login?error=access"));
            var line = capture.text();
            org.junit.jupiter.api.Assertions.assertTrue(line.contains("phase=session_state")
                    && line.contains("oauth_error=authorization_request_not_found") && line.contains("session=false"));
            org.junit.jupiter.api.Assertions.assertFalse(line.contains("marker"));
            verifyNoInteractions(users);
        }
    }

    @Test
    void untrustedProviderErrorCannotInjectLogContent() throws Exception {
        var start = mvc.perform(get("https://localhost/oauth2/authorization/google").secure(true)).andReturn();
        var session = (org.springframework.mock.web.MockHttpSession) start.getRequest().getSession(false);
        var params = org.springframework.web.util.UriComponentsBuilder
                .fromUriString(start.getResponse().getRedirectedUrl()).build().getQueryParams();
        var state = java.net.URLDecoder.decode(params.getFirst("state"), java.nio.charset.StandardCharsets.UTF_8);
        try (var capture = new AuditCapture()) {
            mvc.perform(get("https://localhost/login/oauth2/code/google").secure(true).session(session)
                            .param("state", state).param("error", "marker@example.invalid\r\nforged")
                            .param("error_description", "marker-description"))
                    .andExpect(redirectedUrl("/login?error=access"));
            var line = capture.text();
            org.junit.jupiter.api.Assertions.assertTrue(line.contains("oauth_error=other"));
            org.junit.jupiter.api.Assertions.assertFalse(line.contains("marker") || line.contains(state)
                    || line.contains("forged"));
            org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
            verifyNoInteractions(users);
        }
    }

    @Test
    void userCredentialsAreNotSerializedOrLogged() throws Exception {
        String marker = UUID.randomUUID().toString();
        User account = new User("demo", "demo@example.invalid", marker);
        org.junit.jupiter.api.Assertions.assertFalse(account.toString().contains(marker));
        org.junit.jupiter.api.Assertions.assertFalse(json.writeValueAsString(account).contains(marker));
    }

    @Test
    void agreementCreationCannotImportExistingIdentifiers() throws Exception {
        Infraccione item = new Infraccione();
        item.setId(1L);
        when(cases.findById(1L)).thenReturn(Optional.of(item));
        String valid = "{\"id\":1,\"convenio\":{\"cant_cuotas\":1,\"cuotas\":[{}]}}";
        for (String payload : Arrays.asList(valid.replace("{}", "{\"id\":8}"),
                valid.replace("[{}]", "[],\"id\":4"), valid.replace("1,", "2,"))) {
            mvc.perform(post("/api/infraciones/1/convenio").with(csrf()).with(user("a").roles("ADMIN"))
                    .contentType("application/json").content(payload)).andExpect(status().isBadRequest());
        }
        verify(cases, never()).save(any());
        when(cases.save(item)).thenReturn(item);
        mvc.perform(post("/api/infraciones/1/convenio").with(csrf()).with(user("a").roles("ADMIN"))
                .contentType("application/json").content(valid)).andExpect(status().isCreated());
        verify(cases).save(item);
    }

    @Test
    void jackson3PreservesCalendarDaysAndMoneyTypes() throws Exception {
        var item = json.readValue("""
                {"fecha":"2024-02-29","fechaResolucion":"2025-01-01","valor":"100.50",
                "unidadValor":1.25,"convenio":{"valor_cuota":50.25,"cuotas":[{"fecha_pago":"2024-03-30"}]}}
                """, Infraccione.class);
        var body = json.readTree(json.writeValueAsBytes(item));
        org.junit.jupiter.api.Assertions.assertEquals("2024-02-29", body.required("fecha").asString());
        org.junit.jupiter.api.Assertions.assertEquals("2025-01-01", body.required("fechaResolucion").asString());
        org.junit.jupiter.api.Assertions.assertEquals("2024-03-30", body.at("/convenio/cuotas/0/fecha_pago").asString());
        org.junit.jupiter.api.Assertions.assertEquals("100.50", body.required("valor").asString());
        org.junit.jupiter.api.Assertions.assertTrue(body.required("unidadValor").isNumber());
        org.junit.jupiter.api.Assertions.assertTrue(body.at("/convenio/valor_cuota").isNumber());
    }

    @Test
    void publicAccessAndRegistration() throws Exception {
        mvc.perform(get("/api/test/all")).andExpect(status().isOk()).andExpect(content().string("Public Content."));
        mvc.perform(post("/api/auth/signup").contentType("application/json").content("{\"role\":[\"admin\"]}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/signup").with(csrf()).with(user("a").roles("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tutorials").with(user("a").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard/privado").with(user("a").roles("ADMIN"))).andExpect(status().isForbidden());
        verifyNoInteractions(users);
    }

    @Test
    void passwordAndBearerAreRetired() throws Exception {
        mvc.perform(post("/api/auth/signin").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/entregas").header("Authorization", "Bearer invalid")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/infraciones").with(user("a").roles("ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(cases);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST /infraciones", "PUT /infraciones/1", "DELETE /infraciones/1",
            "POST /infraciones/1/convenio", "DELETE /infraciones/1/convenio", "PUT /infraciones/1/entrega"})
    void writesAreAdminOnly(String operation) throws Exception {
        String[] parts = operation.split(" ");
        HttpMethod method = HttpMethod.valueOf(parts[0]);
        String path = "/api" + parts[1];
        mvc.perform(request(method, path)).andExpect(status().isUnauthorized());
        for (String role : Arrays.asList("USER", "PRENSA", "MODERATOR")) {
            mvc.perform(request(method, path).with(csrf()).with(user("demo").roles(role))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(cases, deliveries);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/infraciones", "/infraciones/1", "/entregas", "/entregas/1", "/portada/1",
            "/cedula/1", "/cedulatitular/1", "/oficio/1", "/convenio/1", "/recibo/1", "/recibocuotas/1",
            "/recibocuotas/1/2", "/reciboanticipo/1"})
    void protectedReads(String path) throws Exception {
        mvc.perform(get("/api" + path)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api" + path).with(user("u").roles("USER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api" + path).with(user("p").roles("PRENSA"))).andExpect(status().isForbidden());
        verifyNoInteractions(cases, payments, deliveries);
    }

    @Test
    void authorizedReadAndForeignReceipt() throws Exception {
        Infraccione item = new Infraccione();
        item.setId(1L);
        when(cases.findById(1L)).thenReturn(Optional.of(item));
        mvc.perform(get("/api/infraciones/1").with(user("m").roles("MODERATOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        Infraccione other = new Infraccione();
        other.setId(2L);
        Convenio agreement = new Convenio();
        agreement.setInfracciones(other);
        PagosCuotas payment = new PagosCuotas();
        payment.setConvenio(agreement);
        when(payments.findById(3L)).thenReturn(Optional.of(payment));
        mvc.perform(get("/api/recibocuotas/1/3").with(user("m").roles("MODERATOR")))
                .andExpect(status().isNotFound());
        verify(payments).findById(3L);
    }

    @Test
    void reportFailureClosesConnection() throws Exception {
        Infraccione item = new Infraccione();
        item.setId(1L);
        Convenio agreement = new Convenio();
        agreement.setId(4L);
        item.setConvenio(agreement);
        when(cases.findById(1L)).thenReturn(Optional.of(item));
        var metadata = mock(java.sql.DatabaseMetaData.class);
        when(metadata.getDatabaseProductName()).thenReturn("MySQL");
        when(metadata.getDriverName()).thenReturn("MySQL Connector/J");
        var connection = mock(java.sql.Connection.class, call -> {
            if (call.getMethod().getName().equals("prepareStatement")) {
                throw new java.sql.SQLException("synthetic failure");
            }
            return RETURNS_DEFAULTS.answer(call);
        });
        when(connection.getMetaData()).thenReturn(metadata);
        when(dataSource.getConnection()).thenReturn(connection);
        var failure = org.junit.jupiter.api.Assertions.assertThrows(jakarta.servlet.ServletException.class,
                () -> mvc.perform(get("/api/convenio/1").with(user("m").roles("MODERATOR"))));
        verify(connection).close();
        org.assertj.core.api.Assertions.assertThat(failure).hasRootCauseMessage("synthetic failure");
    }

    @Test
    void adminCannotRelinkOrDropInstallments() throws Exception {
        Infraccione item = new Infraccione();
        item.setId(1L);
        Convenio agreement = new Convenio();
        agreement.setId(2L);
        PagosCuotas payment = new PagosCuotas();
        payment.setId(3L);
        agreement.setCuotas(Collections.singletonList(payment));
        item.setConvenio(agreement);
        when(cases.findById(1L)).thenReturn(Optional.of(item));
        String valid = "{\"id\":1,\"convenio\":{\"id\":2,\"cuotas\":[{\"id\":3,\"estado\":true}]}}";
        for (String payload : Arrays.asList(valid.replace("2", "5"), valid.replace("3", "4"),
                valid.replace("[{", "[{\"id\":3},{"), "{}")) {
            mvc.perform(put("/api/infraciones/1").with(csrf()).with(user("a").roles("ADMIN"))
                    .contentType("application/json").content(payload)).andExpect(status().isForbidden());
        }
        mvc.perform(put("/api/infraciones/1").with(csrf()).with(user("a").roles("ADMIN"))
                .contentType("application/json").content(valid.replace("1", "9"))).andExpect(status().isBadRequest());
        mvc.perform(put("/api/infraciones/1/entrega").with(csrf()).with(user("a").roles("ADMIN"))
                .contentType("application/json").content("{\"entregaIds\":[41]}")).andExpect(status().isNotFound());
        verify(cases, never()).save(any());
        when(cases.save(item)).thenReturn(item);
        mvc.perform(put("/api/infraciones/1").with(csrf()).with(user("a").roles("ADMIN"))
                .contentType("application/json").content(valid)).andExpect(status().isOk());
        verify(cases).save(item);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/opciones", "/excel", "/expedientes"})
    void dashboardIsInternal(String suffix) throws Exception {
        String path = "/api/dashboard" + suffix;
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        for (String role : List.of("USER", "PRENSA"))
            mvc.perform(get(path).with(user("u").roles(role))).andExpect(status().isForbidden());
        verifyNoInteractions(dashboard);
    }
}
