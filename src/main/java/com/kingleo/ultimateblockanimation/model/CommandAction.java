package com.kingleo.ultimateblockanimation.model;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/**
 * Represents a single configurable command action attached to either an AnimationFrame
 * or a BlockAnimation lifecycle event.
 */
public final class CommandAction {

    public enum CommandTrigger {
        // Frame triggers
        ON_FRAME_RENDER("On Frame Render", true, Material.COMMAND_BLOCK,
                "Runs every time this frame renders (forward or reverse)."),
        ON_FRAME_FORWARD("On Frame Forward (Open)", true, Material.CHAIN_COMMAND_BLOCK,
                "Runs only when this frame renders while opening/forward."),
        ON_FRAME_REVERSE("On Frame Reverse (Close)", true, Material.REPEATING_COMMAND_BLOCK,
                "Runs only when this frame renders while closing/reversing."),

        // Animation lifecycle triggers
        ON_PLAY_START("On Play Start", false, Material.LIME_DYE,
                "Runs once when animation playback begins."),
        ON_FIRST_FRAME("On First Frame", false, Material.GLOWSTONE_DUST,
                "Runs whenever Frame #1 is rendered."),
        ON_LAST_FRAME("On Last Frame", false, Material.NETHER_STAR,
                "Runs whenever the final frame is rendered."),
        ON_LOOP_COMPLETE("On Loop Complete", false, Material.REPEATER,
                "Runs each time a full Loop or Ping-Pong cycle completes."),
        ON_CLOSE_START("On Close Start", false, Material.ORANGE_DYE,
                "Runs when reverse-close or auto-close starts."),
        ON_CLOSE_COMPLETE("On Close Complete", false, Material.IRON_DOOR,
                "Runs when closing finishes back at Frame #1."),
        ON_STOP("On Stop", false, Material.RED_DYE,
                "Runs when playback stops or finishes ONCE mode."),
        ON_CONDITION_MET("On Condition Met", false, Material.REDSTONE_TORCH,
                "Fires once when Play Conditions change from false to true."),
        ON_CONDITION_LOST("On Condition Lost", false, Material.LEVER,
                "Fires once when Play Conditions change from true to false.");

        private final String displayName;
        private final boolean frameTrigger;
        private final Material icon;
        private final String description;

        CommandTrigger(String displayName, boolean frameTrigger, Material icon, String description) {
            this.displayName = displayName;
            this.frameTrigger = frameTrigger;
            this.icon = icon;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isFrameTrigger() {
            return frameTrigger;
        }

        public boolean isAnimationTrigger() {
            return !frameTrigger;
        }

        public Material getIcon() {
            return icon;
        }

        public String getDescription() {
            return description;
        }

        public static List<CommandTrigger> valuesForScope(boolean frameScope) {
            List<CommandTrigger> list = new ArrayList<>();
            for (CommandTrigger t : values()) {
                if (t.frameTrigger == frameScope) {
                    list.add(t);
                }
            }
            return list;
        }

        public static CommandTrigger fromString(String raw, boolean frameScope) {
            if (raw != null && !raw.isBlank()) {
                for (CommandTrigger t : values()) {
                    if (t.name().equalsIgnoreCase(raw.trim())) {
                        return t;
                    }
                }
            }
            return frameScope ? ON_FRAME_RENDER : ON_PLAY_START;
        }
    }

    public enum ExecutorType {
        CONSOLE("Console", Material.COMMAND_BLOCK,
                "Runs from server console. If %player% is used, runs once per target."),
        PLAYER("Player (Forced)", Material.PLAYER_HEAD,
                "Force-executed by each target player (no OP escalation)."),
        BOTH("Both (Console + Player)", Material.REPEATING_COMMAND_BLOCK,
                "Runs as Console AND force-executed by each target player.");

        private final String displayName;
        private final Material icon;
        private final String description;

        ExecutorType(String displayName, Material icon, String description) {
            this.displayName = displayName;
            this.icon = icon;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Material getIcon() {
            return icon;
        }

        public String getDescription() {
            return description;
        }

        public static ExecutorType fromString(String raw) {
            if (raw != null) {
                for (ExecutorType e : values()) {
                    if (e.name().equalsIgnoreCase(raw.trim())) {
                        return e;
                    }
                }
            }
            return CONSOLE;
        }
    }

    public enum TargetScope {
        MATCHING_CONDITION("Matching Play Conditions", Material.COMPARATOR,
                "Players in radius who meet the animation's Play Conditions."),
        NEAREST_PLAYER("Nearest Player", Material.COMPASS,
                "Single closest qualifying player within radius."),
        ALL_IN_RADIUS("All Players in Radius", Material.ENDER_EYE,
                "Every player within the configured radius."),
        ALL_ONLINE("All Online Players", Material.BEACON,
                "Every online player on the server.");

        private final String displayName;
        private final Material icon;
        private final String description;

        TargetScope(String displayName, Material icon, String description) {
            this.displayName = displayName;
            this.icon = icon;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Material getIcon() {
            return icon;
        }

        public String getDescription() {
            return description;
        }

        public static TargetScope fromString(String raw) {
            if (raw != null) {
                for (TargetScope s : values()) {
                    if (s.name().equalsIgnoreCase(raw.trim())) {
                        return s;
                    }
                }
            }
            return MATCHING_CONDITION;
        }
    }

    public enum ExtraCondition {
        NONE("None (No Extra Filter)", Material.GRAY_DYE,
                "No extra command-level condition."),
        NIGHT("Nighttime Only", Material.CLOCK,
                "Runs only during Minecraft nighttime (13000-22999)."),
        DAY("Daytime Only", Material.SUNFLOWER,
                "Runs only during Minecraft daytime."),
        HAS_PERMISSION("Has Permission", Material.NAME_TAG,
                "Only targets players with the specified permission node."),
        HAS_ITEM("Has Item in Inventory", Material.CHEST,
                "Only targets players carrying the chosen item(s).");

        private final String displayName;
        private final Material icon;
        private final String description;

        ExtraCondition(String displayName, Material icon, String description) {
            this.displayName = displayName;
            this.icon = icon;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Material getIcon() {
            return icon;
        }

        public String getDescription() {
            return description;
        }

        public static ExtraCondition fromString(String raw) {
            if (raw != null) {
                for (ExtraCondition c : values()) {
                    if (c.name().equalsIgnoreCase(raw.trim())) {
                        return c;
                    }
                }
            }
            return NONE;
        }
    }

    private String command;
    private CommandTrigger trigger;
    private ExecutorType executor = ExecutorType.CONSOLE;
    private TargetScope targetScope = TargetScope.MATCHING_CONDITION;
    private int delayTicks = 0;
    private double radius = 0.0; // 0 = auto (uses PlayCondition distance or viewDistance)
    private int chance = 100; // 1..100%
    private ExtraCondition extraCondition = ExtraCondition.NONE;
    private String extraConditionValue = "";
    private boolean enabled = true;

    public CommandAction(String command, CommandTrigger trigger) {
        this.command = normalizeCommand(command);
        this.trigger = trigger != null ? trigger : CommandTrigger.ON_FRAME_RENDER;
    }

    public CommandAction(String command, CommandTrigger trigger, ExecutorType executor, TargetScope targetScope,
                         int delayTicks, double radius, int chance, ExtraCondition extraCondition,
                         String extraConditionValue, boolean enabled) {
        this.command = normalizeCommand(command);
        this.trigger = trigger != null ? trigger : CommandTrigger.ON_FRAME_RENDER;
        this.executor = executor != null ? executor : ExecutorType.CONSOLE;
        this.targetScope = targetScope != null ? targetScope : TargetScope.MATCHING_CONDITION;
        this.delayTicks = Math.max(0, Math.min(12000, delayTicks));
        this.radius = Math.max(0.0, Math.min(256.0, radius));
        this.chance = Math.max(1, Math.min(100, chance));
        this.extraCondition = extraCondition != null ? extraCondition : ExtraCondition.NONE;
        this.extraConditionValue = extraConditionValue == null ? "" : extraConditionValue.trim();
        this.enabled = enabled;
    }

    public static String normalizeCommand(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).trim();
        }
        return trimmed;
    }

    public CommandAction copy() {
        return new CommandAction(command, trigger, executor, targetScope, delayTicks,
                radius, chance, extraCondition, extraConditionValue, enabled);
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = normalizeCommand(command);
    }

    public CommandTrigger getTrigger() {
        return trigger;
    }

    public void setTrigger(CommandTrigger trigger) {
        if (trigger != null) {
            this.trigger = trigger;
        }
    }

    public ExecutorType getExecutor() {
        return executor;
    }

    public void setExecutor(ExecutorType executor) {
        this.executor = executor != null ? executor : ExecutorType.CONSOLE;
    }

    public TargetScope getTargetScope() {
        return targetScope;
    }

    public void setTargetScope(TargetScope targetScope) {
        this.targetScope = targetScope != null ? targetScope : TargetScope.MATCHING_CONDITION;
    }

    public int getDelayTicks() {
        return delayTicks;
    }

    public void setDelayTicks(int delayTicks) {
        this.delayTicks = Math.max(0, Math.min(12000, delayTicks));
    }

    public double getRadius() {
        return radius;
    }

    public void setRadius(double radius) {
        this.radius = Math.max(0.0, Math.min(256.0, radius));
    }

    public int getChance() {
        return chance;
    }

    public void setChance(int chance) {
        this.chance = Math.max(1, Math.min(100, chance));
    }

    public ExtraCondition getExtraCondition() {
        return extraCondition;
    }

    public void setExtraCondition(ExtraCondition extraCondition) {
        this.extraCondition = extraCondition != null ? extraCondition : ExtraCondition.NONE;
    }

    public String getExtraConditionValue() {
        return extraConditionValue;
    }

    public void setExtraConditionValue(String extraConditionValue) {
        this.extraConditionValue = extraConditionValue == null ? "" : extraConditionValue.trim();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String describeExtraCondition() {
        return switch (extraCondition) {
            case NONE -> "None";
            case NIGHT -> "Nighttime Only";
            case DAY -> "Daytime Only";
            case HAS_PERMISSION -> "Perm: " + (extraConditionValue.isEmpty() ? "(not set)" : extraConditionValue);
            case HAS_ITEM -> "Item: " + (extraConditionValue.isEmpty() ? "(not set)" : extraConditionValue);
        };
    }

    public String getShortCommandPreview(int maxLen) {
        if (command.isEmpty()) return "(empty)";
        String shown = "/" + command;
        return shown.length() <= maxLen ? shown : shown.substring(0, Math.max(4, maxLen - 3)) + "...";
    }
}
