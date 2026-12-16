package com.kingleo.ultimateblockanimation.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Represents a single palette-compressed frame of blocks, entities, custom duration, sound effect, and jump/skip rules.
 */
public final class AnimationFrame {

    private final int width;
    private final int height;
    private final int length;
    private final List<String> paletteStrings;
    private final int[] blockIndices;
    private final List<FrameEntitySnapshot> entities;

    private int delayTicks = -1;
    private FrameConditionAction conditionAction = FrameConditionAction.NONE;
    private FrameConditionType conditionType = FrameConditionType.NONE;
    private String conditionValue = "";
    private int jumpTargetFrame = 0;
    private FrameSound sound = new FrameSound();
    private final List<CommandAction> commands = new ArrayList<>();
    private final List<FrameParticle> particles = new ArrayList<>();

    private transient BlockData[] resolvedPalette;
    private transient int nonAirCount = -1;

    public AnimationFrame(int width, int height, int length,
                          List<String> paletteStrings,
                          int[] blockIndices,
                          List<FrameEntitySnapshot> entities,
                          int delayTicks) {
        this.width = width;
        this.height = height;
        this.length = length;
        this.paletteStrings = new ArrayList<>(paletteStrings);
        this.blockIndices = blockIndices;
        this.entities = new ArrayList<>(entities);
        this.delayTicks = delayTicks;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getLength() {
        return length;
    }

    public int getVolume() {
        return blockIndices.length;
    }

    public List<String> getPaletteStrings() {
        return Collections.unmodifiableList(paletteStrings);
    }

    public int[] getBlockIndices() {
        return blockIndices;
    }

    public List<FrameEntitySnapshot> getEntities() {
        return Collections.unmodifiableList(entities);
    }

    public int getDelayTicks() {
        return delayTicks;
    }

    public void setDelayTicks(int delayTicks) {
        this.delayTicks = Math.max(-1, delayTicks);
    }

    public FrameConditionAction getConditionAction() {
        return conditionAction;
    }

    public void setConditionAction(FrameConditionAction conditionAction) {
        this.conditionAction = conditionAction == null ? FrameConditionAction.NONE : conditionAction;
    }

    public FrameConditionType getConditionType() {
        return conditionType;
    }

    public void setConditionType(FrameConditionType conditionType) {
        this.conditionType = conditionType == null ? FrameConditionType.NONE : conditionType;
    }

    public String getConditionValue() {
        return conditionValue;
    }

    public void setConditionValue(String conditionValue) {
        this.conditionValue = conditionValue == null ? "" : conditionValue.trim();
    }

    public int getJumpTargetFrame() {
        return jumpTargetFrame;
    }

    public void setJumpTargetFrame(int jumpTargetFrame) {
        this.jumpTargetFrame = Math.max(0, jumpTargetFrame);
    }

    public FrameSound getSound() {
        return sound;
    }

    public void setSound(FrameSound sound) {
        this.sound = sound == null ? new FrameSound() : sound;
    }

    public List<CommandAction> getCommands() {
        return Collections.unmodifiableList(commands);
    }

    public void addCommand(CommandAction action) {
        if (action != null) {
            commands.add(action);
        }
    }

    public CommandAction removeCommand(int index) {
        if (index < 0 || index >= commands.size()) return null;
        return commands.remove(index);
    }

    public void clearCommands() {
        commands.clear();
    }

    public void setCommands(List<CommandAction> list) {
        commands.clear();
        if (list != null) {
            for (CommandAction a : list) {
                if (a != null) commands.add(a);
            }
        }
    }

    public List<FrameParticle> getParticles() {
        return Collections.unmodifiableList(particles);
    }

    public void addParticle(FrameParticle particle) {
        if (particle != null) {
            particles.add(particle);
        }
    }

    public FrameParticle removeParticle(int index) {
        if (index < 0 || index >= particles.size()) return null;
        return particles.remove(index);
    }

    public void clearParticles() {
        particles.clear();
    }

    public void setParticles(List<FrameParticle> list) {
        particles.clear();
        if (list != null) {
            for (FrameParticle p : list) {
                if (p != null) particles.add(p);
            }
        }
    }

    /**
     * Deep-copies only the particle effects from another frame so newly captured frames
     * keep existing particles while remaining independently editable per frame.
     */
    public void copyParticlesFrom(AnimationFrame other) {
        if (other == null) return;
        this.particles.clear();
        for (FrameParticle particle : other.particles) {
            this.particles.add(particle.copy());
        }
    }

    /**
     * Copies non-block metadata (duration, jump/skip rule, sound, commands, particles) from another frame when overwriting blocks.
     */
    public void copyMetaFrom(AnimationFrame other) {
        if (other == null) return;
        this.delayTicks = other.delayTicks;
        this.conditionAction = other.conditionAction;
        this.conditionType = other.conditionType;
        this.conditionValue = other.conditionValue;
        this.jumpTargetFrame = other.jumpTargetFrame;
        this.sound = other.sound.copy();
        this.commands.clear();
        for (CommandAction action : other.commands) {
            this.commands.add(action.copy());
        }
        this.particles.clear();
        for (FrameParticle particle : other.particles) {
            this.particles.add(particle.copy());
        }
    }

    public String getBlockDataStringAt(int index) {
        int paletteIdx = blockIndices[index];
        if (paletteIdx < 0 || paletteIdx >= paletteStrings.size()) {
            return "minecraft:air";
        }
        return paletteStrings.get(paletteIdx);
    }

    public boolean isAirAt(int index) {
        String data = getBlockDataStringAt(index);
        return data.equals("minecraft:air") || data.equals("minecraft:cave_air") || data.equals("minecraft:void_air");
    }

    public BlockData getBlockDataAt(int index) {
        if (resolvedPalette == null) {
            resolvedPalette = new BlockData[paletteStrings.size()];
            for (int i = 0; i < paletteStrings.size(); i++) {
                try {
                    resolvedPalette[i] = Bukkit.createBlockData(paletteStrings.get(i));
                } catch (IllegalArgumentException ex) {
                    resolvedPalette[i] = Material.AIR.createBlockData();
                }
            }
        }
        int paletteIdx = blockIndices[index];
        if (paletteIdx < 0 || paletteIdx >= resolvedPalette.length) {
            return Material.AIR.createBlockData();
        }
        return resolvedPalette[paletteIdx];
    }

    public int getNonAirBlockCount() {
        if (nonAirCount < 0) {
            int count = 0;
            for (int i = 0; i < blockIndices.length; i++) {
                if (!isAirAt(i)) {
                    count++;
                }
            }
            nonAirCount = count;
        }
        return nonAirCount;
    }

    public int getDisplayBlockCount(boolean includeAir) {
        return includeAir ? getVolume() : getNonAirBlockCount();
    }

    public boolean isConditionTriggered(BlockAnimation animation) {
        if (conditionAction == FrameConditionAction.NONE) {
            return false;
        }
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null) {
            return false;
        }
        Location center = region.getCenter();

        return switch (conditionType) {
            case NONE -> true;
            case NIGHT -> PlayCondition.isNight(world);
            case DAY -> !PlayCondition.isNight(world);
            case RANDOM_CHANCE -> {
                double pct = parseDouble(conditionValue, 50.0);
                yield ThreadLocalRandom.current().nextDouble(100.0) < pct;
            }
            case PLAYER_NEARBY -> {
                if (center == null) yield false;
                double dist = parseDouble(conditionValue, 16.0);
                double distSq = dist * dist;
                for (Player p : world.getPlayers()) {
                    if (p.getLocation().distanceSquared(center) <= distSq) {
                        yield true;
                    }
                }
                yield false;
            }
            case HAS_PERMISSION -> {
                if (center == null || conditionValue.isEmpty()) yield false;
                double dist = Math.max(animation.getPlayCondition().getPlayerDistance(), animation.getViewDistance());
                double distSq = dist * dist;
                for (Player p : world.getPlayers()) {
                    if (p.getLocation().distanceSquared(center) <= distSq && p.hasPermission(conditionValue)) {
                        yield true;
                    }
                }
                yield false;
            }
            case HAS_ITEM -> {
                if (center == null || conditionValue.isEmpty()) yield false;
                double dist = Math.max(animation.getPlayCondition().getPlayerDistance(), animation.getViewDistance());
                double distSq = dist * dist;
                for (Player p : world.getPlayers()) {
                    if (p.getLocation().distanceSquared(center) <= distSq
                            && PlayCondition.playerHasHeldOrWornItem(p, conditionValue)) {
                        yield true;
                    }
                }
                yield false;
            }
        };
    }

    public String describeConditionRule() {
        if (conditionAction == FrameConditionAction.NONE) {
            return "None";
        }
        String actionText = conditionAction == FrameConditionAction.JUMP
                ? "Jump -> #" + (jumpTargetFrame + 1)
                : "Skip";
        if (conditionType == FrameConditionType.NONE) {
            return actionText + " (Always)";
        }
        String val = conditionValue.isEmpty() ? "" : (": " + conditionValue);
        return actionText + " if " + conditionType.getDisplayName() + val;
    }

    private double parseDouble(String raw, double fallback) {
        if (raw == null || raw.isEmpty()) {
            return fallback;
        }
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public AnimationFrame copy() {
        AnimationFrame clone = new AnimationFrame(
                width, height, length,
                new ArrayList<>(paletteStrings),
                Arrays.copyOf(blockIndices, blockIndices.length),
                new ArrayList<>(entities),
                delayTicks
        );
        clone.copyMetaFrom(this);
        return clone;
    }
}
