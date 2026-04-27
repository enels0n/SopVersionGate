package net.enelson.sopversiongate.velocity;

import com.velocitypowered.api.network.ProtocolVersion;
import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VelocityConfig {
    private final Path dataDirectory;
    private final Logger logger;

    private String channelName;
    private Map<String, VersionRule> rules;

    public VelocityConfig(Path dataDirectory, Logger logger) {
        this.dataDirectory = dataDirectory;
        this.logger = logger;
        this.channelName = "sopversiongate:notify";
        this.rules = new LinkedHashMap<String, VersionRule>();
    }

    public void reload() {
        Path file = this.dataDirectory.resolve("config.yml");
        try {
            if (!Files.exists(this.dataDirectory)) {
                Files.createDirectories(this.dataDirectory);
            }
            if (!Files.exists(file)) {
                try (InputStream input = VelocityConfig.class.getResourceAsStream("/config.yml")) {
                    if (input != null) {
                        Files.copy(input, file);
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to prepare velocity config.", exception);
        }

        Yaml yaml = new Yaml();
        Map<?, ?> root;
        try (Reader reader = new InputStreamReader(Files.newInputStream(file), "UTF-8")) {
            Object loaded = yaml.load(reader);
            root = loaded instanceof Map ? (Map<?, ?>) loaded : Collections.emptyMap();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read velocity config.", exception);
        }

        this.channelName = readString(readMap(root, "settings"), "plugin-message-channel", "sopversiongate:notify");
        this.rules = loadRules(readMap(root, "servers"));
    }

    public String getChannelName() {
        return this.channelName;
    }

    public Map<String, VersionRule> getRules() {
        return this.rules;
    }

    private Map<String, VersionRule> loadRules(Map<?, ?> serversSection) {
        Map<String, VersionRule> loadedRules = new LinkedHashMap<String, VersionRule>();
        for (Map.Entry<?, ?> entry : serversSection.entrySet()) {
            String serverName = String.valueOf(entry.getKey());
            if (!(entry.getValue() instanceof Map)) {
                continue;
            }
            Map<?, ?> section = (Map<?, ?>) entry.getValue();
            String displayName = readString(section, "display-name", serverName);
            String messageKey = readString(section, "message-key", "versiongate_" + serverName.toLowerCase(Locale.ROOT));
            VersionRuleMode mode = VersionRuleMode.fromString(readString(section, "mode", "range"));
            ProtocolVersion minVersion = parseVersion(readString(section, "min-version", null), serverName, "min-version");
            ProtocolVersion maxVersion = parseVersion(readString(section, "max-version", null), serverName, "max-version");
            List<String> allowedVersions = readStringList(section, "allowed-versions");

            VersionRule rule = new VersionRule(serverName, displayName, messageKey, mode, minVersion, maxVersion, allowedVersions);
            loadedRules.put(serverName.toLowerCase(Locale.ROOT), rule);
        }
        return loadedRules;
    }

    private ProtocolVersion parseVersion(String value, String serverName, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String trimmed = value.trim();
        for (ProtocolVersion protocolVersion : ProtocolVersion.SUPPORTED_VERSIONS) {
            if (protocolVersion.getVersionsSupportedBy().contains(trimmed)) {
                return protocolVersion;
            }
        }
        this.logger.warn("Unknown {} '{}' for server '{}'.", fieldName, trimmed, serverName);
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<?, ?> readMap(Map<?, ?> root, String key) {
        Object value = root.get(key);
        return value instanceof Map ? (Map<?, ?>) value : Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    private List<String> readStringList(Map<?, ?> section, String key) {
        Object value = section.get(key);
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<String> out = new ArrayList<String>();
        for (Object element : (List<Object>) value) {
            out.add(String.valueOf(element));
        }
        return out;
    }

    private String readString(Map<?, ?> section, String key, String fallback) {
        Object value = section.get(key);
        return value == null ? fallback : String.valueOf(value);
    }
}
