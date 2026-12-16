package com.kingleo.ultimateblockanimation.model;

/**
 * Condition type evaluated for per-frame jump or skip rules.
 */
public enum FrameConditionType {
    NONE("Always (No Condition)"),
    NIGHT("World is Night"),
    DAY("World is Day"),
    PLAYER_NEARBY("Player Within Distance"),
    HAS_PERMISSION("Nearby Player Has Permission"),
    HAS_ITEM("Nearby Player Holds/Wears Item"),
    RANDOM_CHANCE("Random Chance (%)");

    private final String displayName;

    FrameConditionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public FrameConditionType next() {
        FrameConditionType[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static FrameConditionType fromString(String value) {
        if (value == null) {
            return NONE;
        }
        for (FrameConditionType type : values()) {
            if (type.name().equalsIgnoreCase(value.replace('-', '_'))) {
                return type;
            }
        }
        return NONE;
    }
}
