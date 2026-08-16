package com.scopilot.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSourceConfigTest {

    @Test
    void jdbcUrlsPassThrough() {
        String url = "jdbc:postgresql://localhost:5432/scopilot";
        assertEquals(url, DataSourceConfig.toJdbcUrl(url));
    }

    @Test
    void neonStyleUrlsBecomeJdbc() {
        String converted = DataSourceConfig.toJdbcUrl(
                "postgresql://user:secret@ep-demo.neon.tech/scopilot?sslmode=require");
        assertTrue(converted.startsWith("jdbc:postgresql://ep-demo.neon.tech:5432/scopilot"));
        assertTrue(converted.contains("sslmode=require"));
    }
}
