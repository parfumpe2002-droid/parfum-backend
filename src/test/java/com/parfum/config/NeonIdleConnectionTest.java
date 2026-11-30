package com.parfum.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class NeonIdleConnectionTest {

    @Test
    void releaseIdleConnectionsAndAvoidKeepaliveQueries() throws IOException {
        Properties settings = new Properties();
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            assertNotNull(stream, "Missing application.properties");
            settings.load(stream);
        }

        // No reabrir conexiones contra Neon mientras la tienda está inactiva.
        assertEquals("${DB_MIN_IDLE:0}", settings.getProperty("spring.datasource.hikari.minimum-idle"));
        assertEquals("60000", settings.getProperty("spring.datasource.hikari.idle-timeout"));
        assertEquals("0", settings.getProperty("spring.datasource.hikari.keepalive-time"));
        // Conservar el pool acotado para no aumentar conexiones simultáneas.
        assertEquals("${DB_POOL_SIZE:5}", settings.getProperty("spring.datasource.hikari.maximum-pool-size"));
    }
}
