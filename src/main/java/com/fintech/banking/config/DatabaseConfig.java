package com.fintech.banking.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConfig {
    private static final DataSource DATA_SOURCE;
    static {
        HikariConfig config = new HikariConfig("db/db.properties");
        config.setJdbcUrl(getEnvValue(config.getJdbcUrl()));
        config.setUsername(getEnvValue(config.getUsername()));
        config.setPassword(getEnvValue(config.getPassword()));
        config.setMaximumPoolSize(10);
        DATA_SOURCE = new HikariDataSource(config);
    }
    private static String getEnvValue(String value) {
        if (value != null && value.startsWith("${") && value.endsWith("}")) {
            String envName = value.substring(2, value.length() - 1);
            String envValue = System.getenv(envName);
            if (envValue == null || envValue.isBlank()) {
                throw new IllegalStateException("Не задана переменная окружения: " + envName);
            }
            return envValue;
        }
        return value;
    }

    public static void migrate(){
         Flyway.configure()
                 .dataSource(DATA_SOURCE)
                 .schemas("public")
                 .locations("classpath:db/migration")
                 .load()
                 .migrate();
    }

    public static DataSource getDataSource(){
        return DATA_SOURCE;
    }

    public static Connection connection()throws SQLException {
        return DATA_SOURCE.getConnection();
    }
}
