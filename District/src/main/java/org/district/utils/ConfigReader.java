package org.district.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStream;
import java.util.Properties;

/**
 * Reads values from config.properties (src/main/resources/config.properties).
 * Use ConfigReader.get("key") anywhere in the project to get a config value.
 * Example: ConfigReader.get("base.url") returns "https://www.district.in"
 */
public class ConfigReader {

    private static final Logger log    = LogManager.getLogger(ConfigReader.class);
    private static final Properties props = new Properties();

    // This block runs once when the class is first used — it loads the properties file.
    static {
        try (InputStream is = ConfigReader.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (is == null) throw new RuntimeException("config.properties not found");
            props.load(is);
            log.info("config.properties loaded.");
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config.properties", e);
        }
    }

    // Private constructor — no one should create an instance of this class.
    private ConfigReader() {}

    /** Returns the value for the given key. Throws an error if the key does not exist. */
    public static String get(String key) {
        String value = props.getProperty(key);
        if (value == null) throw new RuntimeException("Missing config key: " + key);
        return value.trim();
    }
}
