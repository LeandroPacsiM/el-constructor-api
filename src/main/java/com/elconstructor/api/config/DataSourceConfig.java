package com.elconstructor.api.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class DataSourceConfig {

    @Bean
    @Primary
    DataSource dataSource(Environment environment) {
        HikariConfig config = new HikariConfig();
        String databaseUrl = environment.getProperty("DATABASE_URL");

        if (databaseUrl != null && !databaseUrl.isBlank()) {
            configurarRenderPostgres(config, databaseUrl, environment);
        } else {
            config.setJdbcUrl(environment.getProperty("spring.datasource.url"));
            config.setUsername(environment.getProperty("spring.datasource.username"));
            config.setPassword(environment.getProperty("spring.datasource.password"));
        }

        config.setDriverClassName("org.postgresql.Driver");
        return new HikariDataSource(config);
    }

    private void configurarRenderPostgres(
            HikariConfig config,
            String databaseUrl,
            Environment environment) {
        URI uri = URI.create(databaseUrl);
        if (!"postgresql".equalsIgnoreCase(uri.getScheme())
                && !"postgres".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("DATABASE_URL debe ser una URL PostgreSQL");
        }
        if (uri.getHost() == null || uri.getRawPath() == null || uri.getRawPath().length() < 2) {
            throw new IllegalArgumentException("DATABASE_URL no contiene host y base de datos válidos");
        }

        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                .append(uri.getHost());
        if (uri.getPort() >= 0) {
            jdbcUrl.append(':').append(uri.getPort());
        }
        jdbcUrl.append(uri.getRawPath());
        if (uri.getRawQuery() != null) {
            jdbcUrl.append('?').append(uri.getRawQuery());
        }

        String[] userInfo = uri.getRawUserInfo() == null
                ? new String[0]
                : uri.getRawUserInfo().split(":", 2);
        config.setJdbcUrl(jdbcUrl.toString());
        config.setUsername(environment.getProperty(
                "SPRING_DATASOURCE_USERNAME",
                userInfo.length > 0 ? decode(userInfo[0]) : null));
        config.setPassword(environment.getProperty(
                "SPRING_DATASOURCE_PASSWORD",
                userInfo.length > 1 ? decode(userInfo[1]) : null));
    }

    private String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
