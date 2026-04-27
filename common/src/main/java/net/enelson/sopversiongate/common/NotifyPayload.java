package net.enelson.sopversiongate.common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;

public final class NotifyPayload {
    private final UUID playerUniqueId;
    private final String messageKey;
    private final String targetServer;
    private final String targetDisplayName;
    private final String playerVersion;
    private final String mode;
    private final String minVersion;
    private final String maxVersion;
    private final String allowedVersions;

    public NotifyPayload(UUID playerUniqueId, String messageKey, String targetServer, String targetDisplayName,
                         String playerVersion, String mode, String minVersion, String maxVersion,
                         String allowedVersions) {
        this.playerUniqueId = playerUniqueId;
        this.messageKey = emptyIfNull(messageKey);
        this.targetServer = emptyIfNull(targetServer);
        this.targetDisplayName = emptyIfNull(targetDisplayName);
        this.playerVersion = emptyIfNull(playerVersion);
        this.mode = emptyIfNull(mode);
        this.minVersion = emptyIfNull(minVersion);
        this.maxVersion = emptyIfNull(maxVersion);
        this.allowedVersions = emptyIfNull(allowedVersions);
    }

    public UUID getPlayerUniqueId() {
        return this.playerUniqueId;
    }

    public String getMessageKey() {
        return this.messageKey;
    }

    public String getTargetServer() {
        return this.targetServer;
    }

    public String getTargetDisplayName() {
        return this.targetDisplayName;
    }

    public String getPlayerVersion() {
        return this.playerVersion;
    }

    public String getMode() {
        return this.mode;
    }

    public String getMinVersion() {
        return this.minVersion;
    }

    public String getMaxVersion() {
        return this.maxVersion;
    }

    public String getAllowedVersions() {
        return this.allowedVersions;
    }

    public byte[] toBytes() {
        try {
            ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(byteStream);
            output.writeUTF(this.playerUniqueId.toString());
            output.writeUTF(this.messageKey);
            output.writeUTF(this.targetServer);
            output.writeUTF(this.targetDisplayName);
            output.writeUTF(this.playerVersion);
            output.writeUTF(this.mode);
            output.writeUTF(this.minVersion);
            output.writeUTF(this.maxVersion);
            output.writeUTF(this.allowedVersions);
            output.flush();
            return byteStream.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to serialize notify payload.", exception);
        }
    }

    public static NotifyPayload fromBytes(byte[] data) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(data));
        return new NotifyPayload(
                UUID.fromString(input.readUTF()),
                input.readUTF(),
                input.readUTF(),
                input.readUTF(),
                input.readUTF(),
                input.readUTF(),
                input.readUTF(),
                input.readUTF(),
                input.readUTF()
        );
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
