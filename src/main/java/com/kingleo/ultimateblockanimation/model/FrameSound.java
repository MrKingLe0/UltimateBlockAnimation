package com.kingleo.ultimateblockanimation.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Per-frame sound effect settings: sound key, volume, pitch, random pitch variance,
 * hearing distance, SoundCategory channel, delay offset (ticks), and 3D/player-origin toggle.
 */
public final class FrameSound {

    public static final String[] PRESETS = {
            "minecraft:block.piston.extend",
            "minecraft:block.piston.contract",
            "minecraft:block.anvil.land",
            "minecraft:block.bell.use",
            "minecraft:block.beacon.activate",
            "minecraft:block.iron_door.open",
            "minecraft:entity.iron_golem.step",
            "minecraft:entity.experience_orb.pickup",
            "minecraft:entity.firework_rocket.blast",
            "minecraft:entity.generic.explode"
    };

    private boolean enabled = false;
    private String soundKey = "minecraft:block.piston.extend";
    private float volume = 1.0f;
    private float pitch = 1.0f;
    private double distance = 24.0; // 0 = all players in world
    private SoundCategory category = SoundCategory.BLOCKS;
    private float pitchVariance = 0.0f; // 0.0 .. 0.5 random spread
    private int delayTicks = 0; // 0 .. 200 ticks delay after frame renders
    private boolean playAtPlayer = false; // false = 3D at region center, true = at player location

    public FrameSound() {
    }

    public FrameSound(boolean enabled, String soundKey, float volume, float pitch, double distance) {
        this(enabled, soundKey, volume, pitch, distance, SoundCategory.BLOCKS, 0.0f, 0, false);
    }

    public FrameSound(boolean enabled, String soundKey, float volume, float pitch, double distance,
                      SoundCategory category, float pitchVariance, int delayTicks, boolean playAtPlayer) {
        this.enabled = enabled;
        setSoundKey(soundKey);
        setVolume(volume);
        setPitch(pitch);
        setDistance(distance);
        setCategory(category);
        setPitchVariance(pitchVariance);
        setDelayTicks(delayTicks);
        this.playAtPlayer = playAtPlayer;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getSoundKey() {
        return soundKey;
    }

    public void setSoundKey(String soundKey) {
        if (soundKey == null || soundKey.trim().isEmpty()) {
            this.soundKey = "minecraft:block.piston.extend";
        } else {
            this.soundKey = normalizeSoundKey(soundKey.trim());
        }
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0.05f, Math.min(10.0f, Math.round(volume * 100f) / 100f));
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = Math.max(0.5f, Math.min(2.0f, Math.round(pitch * 100f) / 100f));
    }

    public double getDistance() {
        return distance;
    }

    public void setDistance(double distance) {
        this.distance = Math.max(0.0, Math.min(256.0, distance));
    }

    public SoundCategory getCategory() {
        return category;
    }

    public void setCategory(SoundCategory category) {
        this.category = category == null ? SoundCategory.BLOCKS : category;
    }

    public float getPitchVariance() {
        return pitchVariance;
    }

    public void setPitchVariance(float pitchVariance) {
        this.pitchVariance = Math.max(0.0f, Math.min(0.5f, Math.round(pitchVariance * 100f) / 100f));
    }

    public int getDelayTicks() {
        return delayTicks;
    }

    public void setDelayTicks(int delayTicks) {
        this.delayTicks = Math.max(0, Math.min(200, delayTicks));
    }

    public boolean isPlayAtPlayer() {
        return playAtPlayer;
    }

    public void setPlayAtPlayer(boolean playAtPlayer) {
        this.playAtPlayer = playAtPlayer;
    }

    public void cyclePreset() {
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i].equalsIgnoreCase(soundKey)) {
                soundKey = PRESETS[(i + 1) % PRESETS.length];
                return;
            }
        }
        soundKey = PRESETS[0];
    }

    public void playForRegion(Plugin plugin, BlockRegion region) {
        if (!enabled || soundKey.isEmpty()) {
            return;
        }
        if (delayTicks > 0 && plugin != null && plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> playNow(region), delayTicks);
        } else {
            playNow(region);
        }
    }

    public void playForRegion(BlockRegion region) {
        if (!enabled || soundKey.isEmpty()) {
            return;
        }
        playNow(region);
    }

    private void playNow(BlockRegion region) {
        World world = region.getWorld();
        Location center = region.getCenter();
        if (world == null || center == null) {
            return;
        }
        float effectivePitch = computeEffectivePitch();
        double distSq = distance * distance;
        for (Player player : world.getPlayers()) {
            if (distance <= 0.0 || player.getLocation().distanceSquared(center) <= distSq) {
                Location origin = playAtPlayer ? player.getLocation() : center;
                player.playSound(origin, soundKey, category, volume, effectivePitch);
            }
        }
    }

    public void playPreview(Player player) {
        if (soundKey.isEmpty()) {
            return;
        }
        player.playSound(player.getLocation(), soundKey, category, volume, computeEffectivePitch());
    }

    private float computeEffectivePitch() {
        if (pitchVariance <= 0.001f) {
            return pitch;
        }
        float offset = (float) ThreadLocalRandom.current().nextDouble(-pitchVariance, pitchVariance);
        return Math.max(0.5f, Math.min(2.0f, pitch + offset));
    }

    public FrameSound copy() {
        return new FrameSound(enabled, soundKey, volume, pitch, distance,
                category, pitchVariance, delayTicks, playAtPlayer);
    }

    public static SoundCategory parseCategory(String raw) {
        if (raw == null || raw.isBlank()) {
            return SoundCategory.BLOCKS;
        }
        try {
            return SoundCategory.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return SoundCategory.BLOCKS;
        }
    }

    private static String normalizeSoundKey(String raw) {
        String lower = raw.toLowerCase();
        if (lower.contains(":")) {
            return lower;
        }
        if (lower.contains("_") && !lower.contains(".")) {
            return "minecraft:" + lower.replace('_', '.');
        }
        return "minecraft:" + lower;
    }
}
