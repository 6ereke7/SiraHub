package com.sirahub.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Optional private settings from src/main/resources/sirahub.properties, which
 * is not in Git: the mail server for password reset, the secret for
 * "Remember me" and the folder for CV files. See DOC/setup-database.md, step 5.
 *
 * SiraHub also runs without the file. A missing setting is an empty text.
 */
public final class AppSettings {

    private static final Logger LOG = Logger.getLogger(AppSettings.class.getName());
    private static final String CONFIG_FILE = "sirahub.properties";
    private static final Properties SETTINGS = load();

    private AppSettings() {
    }

    /** Returns the setting without spaces around it, or "" if it is not set. */
    public static String get(String key) {
        return SETTINGS.getProperty(key, "").strip();
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream input = AppSettings.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input != null) {
                properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            }
        } catch (IOException | IllegalArgumentException e) {
            // IllegalArgumentException: a wrong escape, for example from a path with backslashes.
            LOG.log(Level.WARNING, "Could not read " + CONFIG_FILE + ".", e);
        }
        return properties;
    }
}
