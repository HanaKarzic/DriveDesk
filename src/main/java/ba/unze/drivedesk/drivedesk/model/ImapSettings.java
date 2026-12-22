package ba.unze.drivedesk.drivedesk.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class ImapSettings {

    private String host;
    private int port;
    private String email;
    private String appPassword;
    private boolean useSsl;
    private boolean autoSyncEnabled;
    private int intervalMinutes;

    public ImapSettings() {
        this.host = envOrDefault("DRIVEDESK_IMAP_HOST", "imap.gmail.com");
        this.port = parseIntOrDefault(System.getenv("DRIVEDESK_IMAP_PORT"), 993);
        this.email = envOrDefault("DRIVEDESK_IMAP_USER", "");
        this.appPassword = envOrDefault("DRIVEDESK_IMAP_PASSWORD", "");
        this.useSsl = true;
        this.autoSyncEnabled = false;
        this.intervalMinutes = 5;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host == null ? "" : host.trim();
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port > 0 ? port : 993;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    public String getAppPassword() {
        return appPassword;
    }

    public void setAppPassword(String appPassword) {
        this.appPassword = appPassword == null ? "" : appPassword;
    }

    public boolean isUseSsl() {
        return useSsl;
    }

    public void setUseSsl(boolean useSsl) {
        this.useSsl = useSsl;
    }

    public boolean isAutoSyncEnabled() {
        return autoSyncEnabled;
    }

    public void setAutoSyncEnabled(boolean autoSyncEnabled) {
        this.autoSyncEnabled = autoSyncEnabled;
    }

    public int getIntervalMinutes() {
        return intervalMinutes;
    }

    public void setIntervalMinutes(int intervalMinutes) {
        this.intervalMinutes = Math.max(1, intervalMinutes);
    }

    public boolean isConfigured() {
        return host != null && !host.isBlank()
                && port > 0
                && email != null && !email.isBlank()
                && appPassword != null && !appPassword.isBlank();
    }

    public static Path getSettingsPath() {
        return Paths.get(System.getProperty("user.home"), ".drivedesk", "imap.properties")
                .toAbsolutePath().normalize();
    }

    public static ImapSettings load() {
        ImapSettings settings = new ImapSettings();
        Path path = getSettingsPath();
        if (Files.isRegularFile(path)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
                if (props.containsKey("host")) settings.setHost(props.getProperty("host"));
                if (props.containsKey("port")) settings.setPort(parseIntOrDefault(props.getProperty("port"), 993));
                if (props.containsKey("email")) settings.setEmail(props.getProperty("email"));
                if (props.containsKey("appPassword")) settings.setAppPassword(props.getProperty("appPassword"));
                if (props.containsKey("useSsl")) settings.setUseSsl(Boolean.parseBoolean(props.getProperty("useSsl")));
                if (props.containsKey("autoSyncEnabled")) {
                    settings.setAutoSyncEnabled(Boolean.parseBoolean(props.getProperty("autoSyncEnabled")));
                }
                if (props.containsKey("intervalMinutes")) {
                    settings.setIntervalMinutes(parseIntOrDefault(props.getProperty("intervalMinutes"), 5));
                }
            } catch (IOException ignored) {
            }
        }
        return settings;
    }

    public void save() throws IOException {
        Path path = getSettingsPath();
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Properties props = new Properties();
        props.setProperty("host", host != null ? host : "");
        props.setProperty("port", String.valueOf(port));
        props.setProperty("email", email != null ? email : "");
        props.setProperty("appPassword", appPassword != null ? appPassword : "");
        props.setProperty("useSsl", String.valueOf(useSsl));
        props.setProperty("autoSyncEnabled", String.valueOf(autoSyncEnabled));
        props.setProperty("intervalMinutes", String.valueOf(intervalMinutes));
        try (OutputStream out = Files.newOutputStream(path)) {
            props.store(out, "DriveDesk IMAP Configuration");
        }
    }

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private static int parseIntOrDefault(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
