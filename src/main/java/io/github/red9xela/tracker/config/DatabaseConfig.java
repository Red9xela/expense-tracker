package io.github.red9xela.tracker.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public class DatabaseConfig {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/expense_tracker";
    private static final String DEFAULT_USER = "tracker";
    private static final String DEFAULT_PASSWORD = "tracker_password";

    private final String url;
    private final String user;
    private final String password;

    public DatabaseConfig(String url, String user, String password) {
        this.url = Objects.requireNonNull(url, "url must not be null");
        this.user = Objects.requireNonNull(user, "user must not be null");
        this.password = Objects.requireNonNull(password, "password must not be null");
    }

    public static DatabaseConfig fromEnv() {
        return new DatabaseConfig(
                getEnvOrDefault("DB_URL", DEFAULT_URL),
                getEnvOrDefault("DB_USER", DEFAULT_USER),
                getEnvOrDefault("DB_PASSWORD", DEFAULT_PASSWORD)
        );
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static String getEnvOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }
}
