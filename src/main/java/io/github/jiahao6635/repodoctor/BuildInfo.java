package io.github.jiahao6635.repodoctor;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class BuildInfo {
    private static final String RESOURCE = "/io/github/jiahao6635/repodoctor/build.properties";
    private static final String VERSION = loadVersion();

    private BuildInfo() {
    }

    public static String version() {
        return VERSION;
    }

    private static String loadVersion() {
        try (InputStream input = BuildInfo.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                return "development";
            }
            Properties properties = new Properties();
            properties.load(input);
            String version = properties.getProperty("version", "").trim();
            if (version.isEmpty() || version.contains("${")) {
                return "development";
            }
            return version;
        } catch (IOException exception) {
            return "development";
        }
    }
}
