package com.scopilot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;

@Configuration
@Profile("!test")
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(
            @Value("${DB_URL:}") String dbUrl,
            @Value("${DATABASE_URL:}") String databaseUrl,
            @Value("${DB_USERNAME:${DB_USER:postgres}}") String username,
            @Value("${DB_PASSWORD:${DB_PASS:}}") String password
    ) {
        String url = StringUtils.hasText(dbUrl) ? dbUrl : databaseUrl;
        if (!StringUtils.hasText(url)) {
            url = "jdbc:postgresql://localhost:5432/scopilot";
        }

        String jdbcUrl = toJdbcUrl(url);
        String user = username;
        String pass = password;

        ParsedCredentials parsed = parseCredentials(url);
        if (parsed != null) {
            jdbcUrl = parsed.jdbcUrl();
            if (!StringUtils.hasText(user) || "postgres".equals(user)) {
                user = parsed.username();
            }
            if (!StringUtils.hasText(pass)) {
                pass = parsed.password();
            }
        }

        return DataSourceBuilder.create()
                .url(jdbcUrl)
                .username(user)
                .password(pass)
                .driverClassName("org.postgresql.Driver")
                .build();
    }

    static String toJdbcUrl(String url) {
        if (url == null || url.isBlank()) {
            return "jdbc:postgresql://localhost:5432/scopilot";
        }
        String value = url.trim();
        if (value.startsWith("jdbc:")) {
            return value;
        }
        if (value.startsWith("postgres://") || value.startsWith("postgresql://")) {
            ParsedCredentials parsed = parseCredentials(value);
            return parsed == null ? "jdbc:postgresql://localhost:5432/scopilot" : parsed.jdbcUrl();
        }
        return value;
    }

    private static ParsedCredentials parseCredentials(String url) {
        if (url == null) {
            return null;
        }
        String value = url.trim();
        if (value.startsWith("postgres://")) {
            value = "postgresql://" + value.substring("postgres://".length());
        }
        if (!value.startsWith("postgresql://")) {
            return null;
        }
        try {
            java.net.URI uri = java.net.URI.create(value);
            String userInfo = uri.getUserInfo();
            String user = "postgres";
            String pass = "";
            if (userInfo != null) {
                int idx = userInfo.indexOf(':');
                if (idx >= 0) {
                    user = java.net.URLDecoder.decode(userInfo.substring(0, idx), java.nio.charset.StandardCharsets.UTF_8);
                    pass = java.net.URLDecoder.decode(userInfo.substring(idx + 1), java.nio.charset.StandardCharsets.UTF_8);
                } else {
                    user = java.net.URLDecoder.decode(userInfo, java.nio.charset.StandardCharsets.UTF_8);
                }
            }
            String host = uri.getHost();
            int port = uri.getPort() == -1 ? 5432 : uri.getPort();
            String path = uri.getPath() == null ? "/scopilot" : uri.getPath();
            String query = uri.getQuery();
            String jdbc = "jdbc:postgresql://" + host + ":" + port + path;
            if (query != null && !query.isBlank()) {
                jdbc += "?" + query;
            }
            return new ParsedCredentials(jdbc, user, pass);
        } catch (Exception ex) {
            return null;
        }
    }

    private record ParsedCredentials(String jdbcUrl, String username, String password) {
    }
}
