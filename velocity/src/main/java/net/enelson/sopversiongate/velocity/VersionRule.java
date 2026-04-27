package net.enelson.sopversiongate.velocity;

import com.velocitypowered.api.network.ProtocolVersion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class VersionRule {
    private final String serverName;
    private final String displayName;
    private final String messageKey;
    private final VersionRuleMode mode;
    private final ProtocolVersion minVersion;
    private final ProtocolVersion maxVersion;
    private final List<String> allowedVersions;

    public VersionRule(String serverName, String displayName, String messageKey, VersionRuleMode mode,
                       ProtocolVersion minVersion, ProtocolVersion maxVersion, List<String> allowedVersions) {
        this.serverName = serverName;
        this.displayName = displayName;
        this.messageKey = messageKey;
        this.mode = mode;
        this.minVersion = minVersion;
        this.maxVersion = maxVersion;
        this.allowedVersions = allowedVersions == null
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(allowedVersions));
    }

    public String getServerName() {
        return this.serverName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public String getMessageKey() {
        return this.messageKey;
    }

    public VersionRuleMode getMode() {
        return this.mode;
    }

    public ProtocolVersion getMinVersion() {
        return this.minVersion;
    }

    public ProtocolVersion getMaxVersion() {
        return this.maxVersion;
    }

    public List<String> getAllowedVersions() {
        return this.allowedVersions;
    }

    public String getAllowedVersionsDisplay() {
        if (this.allowedVersions.isEmpty()) {
            return "";
        }
        return String.join(", ", this.allowedVersions);
    }

    public boolean isAllowed(ProtocolVersion protocolVersion) {
        if (protocolVersion == null || protocolVersion.isUnknown() || !protocolVersion.isSupported()) {
            return false;
        }

        if (this.mode == VersionRuleMode.LIST) {
            List<String> supported = protocolVersion.getVersionsSupportedBy();
            for (String version : this.allowedVersions) {
                if (supported.contains(version)) {
                    return true;
                }
            }
            return false;
        }

        if (this.minVersion != null && protocolVersion.compareTo(this.minVersion) < 0) {
            return false;
        }
        if (this.maxVersion != null && protocolVersion.compareTo(this.maxVersion) > 0) {
            return false;
        }
        return true;
    }
}
