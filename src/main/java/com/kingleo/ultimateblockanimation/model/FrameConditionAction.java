package com.kingleo.ultimateblockanimation.model;

/**
 * Action taken when a frame's condition evaluates to true.
 */
public enum FrameConditionAction {
    NONE("None (Normal Playback)"),
    SKIP("Skip This Frame"),
    JUMP("Jump to Target Frame");

    private final String displayName;

    FrameConditionAction(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public FrameConditionAction next() {
        FrameConditionAction[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static FrameConditionAction fromString(String value) {
        if (value == null) {
            return NONE;
        }
        for (FrameConditionAction action : values()) {
            if (action.name().equalsIgnoreCase(value)) {
                return action;
            }
        }
        return NONE;
    }
}
