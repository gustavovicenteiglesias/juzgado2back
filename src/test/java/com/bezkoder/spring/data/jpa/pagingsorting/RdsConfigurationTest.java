package com.bezkoder.spring.data.jpa.pagingsorting;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import static org.junit.jupiter.api.Assertions.*;

class RdsConfigurationTest {
    private static final String URL = "jdbc:mysql://mysql.invalid:3306/test"
            + "?sslMode=VERIFY_IDENTITY&connectionTimeZone=UTC&fallbackToSystemTrustStore=false";
    private final RdsConfiguration config = new RdsConfiguration();

    @Test
    void driverReceivesExactKeysWithoutPuttingSecretsInUrlOrPoolProperties(@TempDir Path dir) throws Exception {
        var store = Files.createFile(dir.resolve("test.p12"));
        var secret = java.util.UUID.randomUUID() + "+&%?#=";
        try (var pool = config.dataSource(config.rdsPoolConfig(), URL, "fixture", "synthetic", store, secret)) {
            var source = assertInstanceOf(DriverManagerDataSource.class, pool.getDataSource());
            assertNull(pool.getJdbcUrl());
            assertTrue(pool.getDataSourceProperties().isEmpty());
            assertEquals(URL, source.getUrl());
            var properties = source.getConnectionProperties();
            assertEquals(store.toUri().toASCIIString(), properties.getProperty("trustCertificateKeyStoreUrl"));
            assertEquals("PKCS12", properties.getProperty("trustCertificateKeyStoreType"));
            assertTrue(secret.equals(properties.getProperty("trustCertificateKeyStorePassword")));
            assertFalse(pool.toString().contains(secret) || source.toString().contains(secret));
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"CONNECTIONTIMEOUT", "CONNECTION_TIMEOUT"})
    void bindingComposeLimitsCannotOpenAnEarlyConnection(String timeoutKey, @TempDir Path dir) throws Exception {
        var env = new StandardEnvironment();
        env.getPropertySources().remove("systemEnvironment");
        env.getPropertySources().remove("systemProperties");
        env.getPropertySources().addFirst(new SystemEnvironmentPropertySource("systemEnvironment", java.util.Map.of(
                "SPRING_DATASOURCE_HIKARI_" + timeoutKey, "15000",
                "SPRING_DATASOURCE_HIKARI_MAXIMUMPOOLSIZE", "6",
                "SPRING_DATASOURCE_HIKARI_MINIMUMIDLE", "1",
                "SPRING_DATASOURCE_HIKARI_VALIDATIONTIMEOUT", "2000",
                "SPRING_DATASOURCE_HIKARI_MAXLIFETIME", "1500000")));
        var settings = config.rdsPoolConfig();
        Binder.get(env).bind("spring.datasource.hikari", Bindable.ofInstance(settings));
        try (var pool = config.dataSource(settings, URL, "fixture", "synthetic",
                Files.createFile(dir.resolve("store.p12")), "synthetic")) {
            assertNull(pool.getHikariPoolMXBean());
            assertEquals(6, pool.getMaximumPoolSize());
            assertEquals(1, pool.getMinimumIdle());
            assertEquals(15000, pool.getConnectionTimeout());
            assertEquals(2000, pool.getValidationTimeout());
            assertEquals(1500000, pool.getMaxLifetime());
        }
    }

    @Test
    void rejectsUnsafeAndLegacySettingsBeforeConnecting(@TempDir Path dir) throws Exception {
        var store = Files.createFile(dir.resolve("test.p12"));
        for (String url : new String[] {URL.replace("VERIFY_IDENTITY", "REQUIRED"),
                URL.replace("false", "true"), URL + "&trustCertificateKeyStorePassword=marker",
                URL + "&sslMode=DISABLED", URL.replace("mysql.invalid", "name:marker@mysql.invalid")}) {
            var error = assertThrows(IllegalStateException.class,
                    () -> config.dataSource(config.rdsPoolConfig(), url, "fixture", "synthetic", store, "synthetic"));
            assertFalse(error.getMessage().contains("marker"));
        }
        assertThrows(IllegalStateException.class,
                () -> config.dataSource(config.rdsPoolConfig(), URL, "fixture", "synthetic", store, " "));
        assertThrows(IllegalStateException.class,
                () -> config.dataSource(config.rdsPoolConfig(), URL, "fixture", "synthetic", dir.resolve("missing"), "synthetic"));
    }
}
