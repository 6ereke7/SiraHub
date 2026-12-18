package com.sirahub.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBConnection {

    private static final String CONFIG_FILE = "db.properties";
    private static final String URL_KEY = "db.url";
    private static final String USER_KEY = "db.user";
    private static final String PASSWORD_KEY = "db.password";

    private static DbConfig config;

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        DbConfig currentConfig = getConfig();
        return DriverManager.getConnection(currentConfig.url(), currentConfig.user(), currentConfig.password());
    }

    private static synchronized DbConfig getConfig() throws SQLException {
        if (config != null) {
            return config;
        }

        Properties properties = new Properties();
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                throw new SQLException("Database settings were not found. Copy src/main/resources/"
                        + "db.properties.example to src/main/resources/db.properties and rebuild the WAR.");
            }
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new SQLException("Could not read db.properties.", e);
        }

        String url = required(properties, URL_KEY);
        String user = required(properties, USER_KEY);
        String password = properties.getProperty(PASSWORD_KEY, "");

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("The MySQL JDBC driver was not found in the WAR. Check pom.xml.", e);
        }

        config = new DbConfig(url, user, password);
        return config;
    }

    private static String required(Properties properties, String key) throws SQLException {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new SQLException("db.properties is missing or empty: " + key);
        }
        return value.strip();
    }

    private record DbConfig(String url, String user, String password) {
    }
}
