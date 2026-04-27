package net.enelson.sopversiongate.velocity;

public enum VersionRuleMode {
    RANGE,
    LIST;

    public static VersionRuleMode fromString(String input) {
        if (input == null) {
            return RANGE;
        }
        for (VersionRuleMode mode : values()) {
            if (mode.name().equalsIgnoreCase(input)) {
                return mode;
            }
        }
        return RANGE;
    }
}
