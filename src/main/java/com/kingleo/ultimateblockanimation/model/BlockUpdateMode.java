package com.kingleo.ultimateblockanimation.model;

/**
 * Determines how block changes are applied during animation playback.
 */
public enum BlockUpdateMode {
    /**
     * Modifies actual server world blocks (collisions and real interactions work).
     */
    REAL("Real World Blocks"),

    /**
     * Sends packet-based client-side block changes to nearby viewers only.
     */
    CLIENT_SIDE("Client-Side Packets");

    private final String displayName;

    BlockUpdateMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public BlockUpdateMode next() {
        return this == REAL ? CLIENT_SIDE : REAL;
    }

    public static BlockUpdateMode fromString(String value) {
        if (value == null) {
            return REAL;
        }
        return switch (value.toUpperCase().replace('-', '_')) {
            case "CLIENT", "CLIENT_SIDE", "PACKET", "PACKETS" -> CLIENT_SIDE;
            default -> REAL;
        };
    }
}
