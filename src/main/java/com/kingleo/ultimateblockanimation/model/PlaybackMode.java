package com.kingleo.ultimateblockanimation.model;

/**
 * Defines how an animation progresses across its frames.
 */
public enum PlaybackMode {
    ONCE("Play Once"),
    LOOP("Loop Forever"),
    PING_PONG("Ping-Pong");

    private final String displayName;

    PlaybackMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public PlaybackMode next() {
        PlaybackMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static PlaybackMode fromString(String value) {
        if (value == null) {
            return LOOP;
        }
        return switch (value.toUpperCase().replace('-', '_')) {
            case "ONCE", "SINGLE" -> ONCE;
            case "PING_PONG", "PINGPONG", "BOUNCE" -> PING_PONG;
            default -> LOOP;
        };
    }
}
