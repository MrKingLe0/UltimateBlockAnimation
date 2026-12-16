package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Manages reusable standalone particle presets and persistent forever-running world particle effects
 * stored in plugins/UltimateBlockAnimation/particle_presets.yml.
 */
public final class ParticlePresetManager {

    private static final double RENDER_RADIUS_SQ = 64.0 * 64.0;

    private final UltimateBlockAnimation plugin;
    private final File file;
    private final Map<String, FrameParticle> presets = new LinkedHashMap<>();
    private final Map<String, WorldPresetEffect> worldEffects = new LinkedHashMap<>();
    private BukkitTask worldParticleTask;

    public ParticlePresetManager(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "particle_presets.yml");
        load();
        startWorldTask();
    }

    private void startWorldTask() {
        if (worldParticleTask != null) {
            worldParticleTask.cancel();
        }
        worldParticleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickWorldEffects, 6L, 6L);
    }

    public void shutdown() {
        if (worldParticleTask != null) {
            worldParticleTask.cancel();
            worldParticleTask = null;
        }
    }

    private void tickWorldEffects() {
        if (worldEffects.isEmpty()) {
            return;
        }
        for (WorldPresetEffect effect : worldEffects.values()) {
            if (!effect.isEnabled()) {
                continue;
            }
            FrameParticle preset = getPreset(effect.getPresetName());
            if (preset == null || !preset.isEnabled()) {
                continue;
            }
            World world = Bukkit.getWorld(effect.getWorldName());
            if (world == null) {
                continue;
            }
            int chunkX = ((int) Math.floor(effect.getX())) >> 4;
            int chunkZ = ((int) Math.floor(effect.getZ())) >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
                continue;
            }
            Location loc = new Location(world, effect.getX(), effect.getY(), effect.getZ());
            for (Player player : world.getPlayers()) {
                if (FrameParticle.isPreviewing(player.getUniqueId())) {
                    continue;
                }
                if (player.getLocation().distanceSquared(loc) <= RENDER_RADIUS_SQ) {
                    preset.spawnAtForPlayer(player, loc);
                }
            }
        }
    }

    public void load() {
        presets.clear();
        worldEffects.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = yaml.getConfigurationSection("presets");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection entry = sec.getConfigurationSection(key);
                if (entry == null) continue;
                FrameParticle fp = new FrameParticle(
                        entry.getString("particle-key", "flame"),
                        FrameParticle.ParticlePattern.fromString(entry.getString("pattern", "ORB")),
                        0, 0, 0,
                        entry.getInt("count", 20),
                        entry.getDouble("radius", 1.5),
                        entry.getDouble("speed", 0.02),
                        entry.getDouble("offset-x", 0.05),
                        entry.getDouble("offset-y", 0.05),
                        entry.getDouble("offset-z", 0.05),
                        entry.getInt("delay-ticks", 0),
                        entry.getInt("duration-ticks", -1),
                        entry.getString("color-hex", "#9B5DE5"),
                        (float) entry.getDouble("dust-size", 1.0),
                        entry.getBoolean("enabled", true)
                );
                fp.setRotX((float) entry.getDouble("rot-x", 0.0));
                fp.setRotY((float) entry.getDouble("rot-y", 0.0));
                fp.setRotZ((float) entry.getDouble("rot-z", 0.0));
                fp.setExtendX(entry.getDouble("extend-x", 1.0));
                fp.setExtendY(entry.getDouble("extend-y", 1.0));
                fp.setExtendZ(entry.getDouble("extend-z", 1.0));
                presets.put(key, fp);
            }
        }

        ConfigurationSection worldSec = yaml.getConfigurationSection("world-effects");
        if (worldSec != null) {
            for (String id : worldSec.getKeys(false)) {
                ConfigurationSection e = worldSec.getConfigurationSection(id);
                if (e == null) continue;
                String pName = e.getString("preset", "");
                String wName = e.getString("world", "");
                if (pName.isEmpty() || wName.isEmpty()) continue;
                // Only keep effects whose preset still exists
                String canonicalPreset = findKeyIgnoreCase(pName);
                if (canonicalPreset == null) continue;
                WorldPresetEffect wpe = new WorldPresetEffect(
                        id,
                        canonicalPreset,
                        wName,
                        e.getDouble("x", 0.0),
                        e.getDouble("y", 64.0),
                        e.getDouble("z", 0.0),
                        e.getBoolean("enabled", true)
                );
                worldEffects.put(id, wpe);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, FrameParticle> e : presets.entrySet()) {
            String base = "presets." + e.getKey();
            FrameParticle fp = e.getValue();
            yaml.set(base + ".particle-key", fp.getParticleKey());
            yaml.set(base + ".pattern", fp.getPattern().name());
            yaml.set(base + ".count", fp.getCount());
            yaml.set(base + ".radius", fp.getRadius());
            yaml.set(base + ".speed", fp.getSpeed());
            yaml.set(base + ".offset-x", fp.getOffsetX());
            yaml.set(base + ".offset-y", fp.getOffsetY());
            yaml.set(base + ".offset-z", fp.getOffsetZ());
            yaml.set(base + ".delay-ticks", fp.getDelayTicks());
            yaml.set(base + ".duration-ticks", fp.getDurationTicks());
            yaml.set(base + ".color-hex", fp.getColorHex());
            yaml.set(base + ".dust-size", fp.getDustSize());
            yaml.set(base + ".rot-x", fp.getRotX());
            yaml.set(base + ".rot-y", fp.getRotY());
            yaml.set(base + ".rot-z", fp.getRotZ());
            yaml.set(base + ".extend-x", fp.getExtendX());
            yaml.set(base + ".extend-y", fp.getExtendY());
            yaml.set(base + ".extend-z", fp.getExtendZ());
            yaml.set(base + ".enabled", fp.isEnabled());
        }

        for (Map.Entry<String, WorldPresetEffect> e : worldEffects.entrySet()) {
            String base = "world-effects." + e.getKey();
            WorldPresetEffect wpe = e.getValue();
            yaml.set(base + ".preset", wpe.getPresetName());
            yaml.set(base + ".world", wpe.getWorldName());
            yaml.set(base + ".x", wpe.getX());
            yaml.set(base + ".y", wpe.getY());
            yaml.set(base + ".z", wpe.getZ());
            yaml.set(base + ".enabled", wpe.isEnabled());
        }

        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to save particle_presets.yml", ex);
        }
    }

    public Map<String, FrameParticle> getAllPresets() {
        return Collections.unmodifiableMap(presets);
    }

    public List<String> getPresetNames() {
        return new ArrayList<>(presets.keySet());
    }

    private String findKeyIgnoreCase(String name) {
        if (name == null) return null;
        if (presets.containsKey(name)) return name;
        for (String k : presets.keySet()) {
            if (k.equalsIgnoreCase(name)) return k;
        }
        return null;
    }

    public FrameParticle getPreset(String name) {
        String key = findKeyIgnoreCase(name);
        return key != null ? presets.get(key) : null;
    }

    public boolean exists(String name) {
        return findKeyIgnoreCase(name) != null;
    }

    public String sanitizeName(String raw) {
        if (raw == null) return "preset";
        String clean = raw.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
        if (clean.isEmpty()) clean = "preset";
        return clean.length() > 32 ? clean.substring(0, 32) : clean;
    }

    public String savePreset(String name, FrameParticle source) {
        String sanitized = sanitizeName(name);
        String existingKey = findKeyIgnoreCase(sanitized);
        String key = existingKey != null ? existingKey : sanitized;
        presets.put(key, source.copy());
        save();
        return key;
    }

    public boolean deletePreset(String name) {
        String key = findKeyIgnoreCase(name);
        if (key != null && presets.remove(key) != null) {
            worldEffects.values().removeIf(w -> w.getPresetName().equalsIgnoreCase(key));
            save();
            return true;
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // Persistent Forever World Particle Effects
    // -------------------------------------------------------------------------

    public WorldPresetEffect placeWorldEffect(String presetName, Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        String key = findKeyIgnoreCase(presetName);
        if (key == null) return null;
        String id = "fx_" + UUID.randomUUID().toString().substring(0, 8);
        WorldPresetEffect effect = new WorldPresetEffect(
                id, key, loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(), true);
        worldEffects.put(id, effect);
        save();
        return effect;
    }

    public WorldPresetEffect getWorldEffectById(String id) {
        return id != null ? worldEffects.get(id) : null;
    }

    public List<WorldPresetEffect> getWorldEffectsForPreset(String presetName) {
        List<WorldPresetEffect> result = new ArrayList<>();
        if (presetName == null) return result;
        for (WorldPresetEffect effect : worldEffects.values()) {
            if (effect.getPresetName().equalsIgnoreCase(presetName)) {
                result.add(effect);
            }
        }
        return result;
    }

    public int getTotalWorldEffectsCount() {
        return worldEffects.size();
    }

    public WorldPresetEffect findNearestWorldEffect(Location origin, double maxDistance) {
        if (origin == null || origin.getWorld() == null) return null;
        String worldName = origin.getWorld().getName();
        double bestDistSq = maxDistance * maxDistance;
        WorldPresetEffect best = null;
        for (WorldPresetEffect effect : worldEffects.values()) {
            if (!effect.getWorldName().equals(worldName)) continue;
            double dx = effect.getX() - origin.getX();
            double dy = effect.getY() - origin.getY();
            double dz = effect.getZ() - origin.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                best = effect;
            }
        }
        return best;
    }

    public WorldPresetEffect findNearestWorldEffectForPreset(String presetName, Location origin, double maxDistance) {
        if (presetName == null || origin == null || origin.getWorld() == null) return null;
        String worldName = origin.getWorld().getName();
        double bestDistSq = maxDistance * maxDistance;
        WorldPresetEffect best = null;
        for (WorldPresetEffect effect : worldEffects.values()) {
            if (!effect.getPresetName().equalsIgnoreCase(presetName)) continue;
            if (!effect.getWorldName().equals(worldName)) continue;
            double dx = effect.getX() - origin.getX();
            double dy = effect.getY() - origin.getY();
            double dz = effect.getZ() - origin.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                best = effect;
            }
        }
        return best;
    }

    public boolean removeWorldEffect(String id) {
        if (id != null && worldEffects.remove(id) != null) {
            save();
            return true;
        }
        return false;
    }

    public int removeAllWorldEffectsForPreset(String presetName) {
        if (presetName == null) return 0;
        int removed = 0;
        Iterator<WorldPresetEffect> it = worldEffects.values().iterator();
        while (it.hasNext()) {
            if (it.next().getPresetName().equalsIgnoreCase(presetName)) {
                it.remove();
                removed++;
            }
        }
        if (removed > 0) {
            save();
        }
        return removed;
    }

    public boolean moveWorldEffect(String id, Location newLoc) {
        if (id == null || newLoc == null || newLoc.getWorld() == null) return false;
        WorldPresetEffect effect = worldEffects.get(id);
        if (effect == null) return false;
        effect.setLocation(newLoc);
        save();
        return true;
    }

    public boolean toggleWorldEffect(String id) {
        if (id == null) return false;
        WorldPresetEffect effect = worldEffects.get(id);
        if (effect == null) return false;
        effect.setEnabled(!effect.isEnabled());
        save();
        return true;
    }

    /**
     * Copies all visual, pattern, rotation, timing, and color properties from source onto target,
     * preserving target's placed region coordinates (relX, relY, relZ).
     */
    public static void applyProperties(FrameParticle target, FrameParticle source) {
        if (target == null || source == null) return;
        target.setParticleKey(source.getParticleKey());
        target.setPattern(source.getPattern());
        target.setCount(source.getCount());
        target.setRadius(source.getRadius());
        target.setSpeed(source.getSpeed());
        target.setOffsetX(source.getOffsetX());
        target.setOffsetY(source.getOffsetY());
        target.setOffsetZ(source.getOffsetZ());
        target.setDelayTicks(source.getDelayTicks());
        target.setDurationTicks(source.getDurationTicks());
        target.setColorHex(source.getColorHex());
        target.setDustSize(source.getDustSize());
        target.setRotX(source.getRotX());
        target.setRotY(source.getRotY());
        target.setRotZ(source.getRotZ());
        target.setExtendX(source.getExtendX());
        target.setExtendY(source.getExtendY());
        target.setExtendZ(source.getExtendZ());
        target.setEnabled(source.isEnabled());
    }

    /**
     * A persistent world-placed instance of a Particle Preset that lasts forever across restarts.
     */
    public static final class WorldPresetEffect {
        private final String id;
        private final String presetName;
        private String worldName;
        private double x;
        private double y;
        private double z;
        private boolean enabled;

        public WorldPresetEffect(String id, String presetName, String worldName,
                                 double x, double y, double z, boolean enabled) {
            this.id = id;
            this.presetName = presetName;
            this.worldName = worldName;
            this.x = x;
            this.y = y;
            this.z = z;
            this.enabled = enabled;
        }

        public String getId() {
            return id;
        }

        public String getPresetName() {
            return presetName;
        }

        public String getWorldName() {
            return worldName;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getZ() {
            return z;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public void setLocation(Location loc) {
            if (loc != null && loc.getWorld() != null) {
                this.worldName = loc.getWorld().getName();
                this.x = loc.getX();
                this.y = loc.getY();
                this.z = loc.getZ();
            }
        }

        public Location toLocation() {
            World w = Bukkit.getWorld(worldName);
            return w != null ? new Location(w, x, y, z) : null;
        }

        public String formatCoords() {
            return String.format("%.1f, %.1f, %.1f (%s)", x, y, z, worldName);
        }
    }
}
