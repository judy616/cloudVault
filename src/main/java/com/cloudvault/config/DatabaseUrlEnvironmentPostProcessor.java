package com.cloudvault.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String PROPERTY_SOURCE_NAME = "cloudVaultDatabaseUrl";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (StringUtils.hasText(environment.getProperty("DB_URL"))) {
            return;
        }

        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (!StringUtils.hasText(databaseUrl)) {
            return;
        }

        URI uri = URI.create(databaseUrl);
        String[] credentials = parseCredentials(uri.getUserInfo());

        Map<String, Object> properties = new HashMap<>();
        properties.put("DB_URL", toJdbcUrl(uri));
        if (StringUtils.hasText(credentials[0])) {
            properties.put("DB_USERNAME", credentials[0]);
        }
        if (StringUtils.hasText(credentials[1])) {
            properties.put("DB_PASSWORD", credentials[1]);
        }

        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, properties));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private String toJdbcUrl(URI uri) {
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        String database = uri.getPath() == null ? "" : uri.getPath();
        return "jdbc:postgresql://" + uri.getHost() + ":" + port + database;
    }

    private String[] parseCredentials(String userInfo) {
        if (!StringUtils.hasText(userInfo)) {
            return new String[]{"", ""};
        }

        String[] parts = userInfo.split(":", 2);
        String username = decode(parts[0]);
        String password = parts.length > 1 ? decode(parts[1]) : "";
        return new String[]{username, password};
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
