package com.kingleo.ultimateblockanimation.model;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/**
 * Represents a configurable particle effect attached to an AnimationFrame or standalone Particle Preset,
 * supporting all Paper 1.21.11+ particles, custom future keys, 42 geometric & animated motion patterns,
 * 3D Euler rotation, independent X/Y/Z axis extends, RGB dust colors, and tick timing.
 */
public final class FrameParticle {

    public enum ParticlePattern {
        POINT("Single Point", Material.ENDER_PEARL,
                "Spawns particles tightly at the placed spot."),
        SPLASH("Splash / Burst", Material.SPLASH_POTION,
                "Explosive spherical burst outward from the center."),
        ORB("3D Sphere / Orb", Material.HEART_OF_THE_SEA,
                "Hollow 3D sphere shell around the center point."),
        CIRCLE("Horizontal Ring", Material.FIREWORK_STAR,
                "Flat horizontal circle around the center."),
        VERTICAL_CIRCLE("Vertical Halo / Portal", Material.ENDER_EYE,
                "Standing vertical ring facing outward."),
        STAR("5-Point Star", Material.NETHER_STAR,
                "Glowing horizontal 5-pointed star outline."),
        SQUARE("Square Outline", Material.CHISELED_STONE_BRICKS,
                "Flat horizontal square perimeter."),
        CUBE("3D Wireframe Cube", Material.GLASS,
                "12-edge 3D wireframe cube around the center."),
        LINE_UP("Straight Beam Up (↑)", Material.END_ROD,
                "Vertical line shooting straight upward."),
        LINE_DOWN("Straight Beam Down (↓)", Material.POINTED_DRIPSTONE,
                "Vertical line shooting straight downward."),
        LINE_NORTH("Straight Line North (-Z)", Material.ARROW,
                "Horizontal beam pointing North (-Z)."),
        LINE_SOUTH("Straight Line South (+Z)", Material.SPECTRAL_ARROW,
                "Horizontal beam pointing South (+Z)."),
        LINE_EAST("Straight Line East (+X)", Material.TIPPED_ARROW,
                "Horizontal beam pointing East (+X)."),
        LINE_WEST("Straight Line West (-X)", Material.BOW,
                "Horizontal beam pointing West (-X)."),
        SPIRAL("Rising Helix / Spiral", Material.BLAZE_ROD,
                "Twisting vertical spiral rising upward."),
        VORTEX("Expanding Vortex", Material.WIND_CHARGE,
                "Funnel-shaped spinning tornado vortex."),
        HEART("Heart Shape", Material.APPLE,
                "Standing glowing heart outline."),
        DOUBLE_HELIX("Double Helix / DNA", Material.DRAGON_BREATH,
                "Two intertwined rising spiral strands."),
        CONE("3D Cone / Spotlight", Material.SPYGLASS,
                "Expanding circular cone from apex to base."),
        PYRAMID("3D Wireframe Pyramid", Material.SANDSTONE,
                "Square base with 4 edges meeting at the top."),
        DIAMOND("3D Crystal / Octahedron", Material.DIAMOND,
                "Double-pyramid floating crystal wireframe."),
        TRIANGLE("Triangle Outline", Material.PRISMARINE_SHARD,
                "Crisp equilateral triangle perimeter."),
        HEXAGON("Hexagon Rune Ring", Material.HONEYCOMB,
                "6-sided geometric magic ring."),
        CROSS("Plus / Cross (+)", Material.BEACON,
                "Intersecting horizontal cross beams."),
        X_SHAPE("X-Slash (×)", Material.IRON_SWORD,
                "Diagonal X-shaped cross slash."),
        WINGS("Angel / Butterfly Wings", Material.ELYTRA,
                "Symmetrical twin curved wings."),
        WAVE("Sine Wave / Ribbon", Material.TUBE_CORAL_FAN,
                "Flowing sinusoidal wave ribbon."),
        FOUNTAIN("Fountain / Parabolic Arcs", Material.WATER_BUCKET,
                "6 graceful fountain arcs spraying outward."),

        // --- Sculpted Shapes & Animated Motion Patterns (Page 2) ---
        TREE("3D Tree", Material.OAK_SAPLING,
                "Sculpted tree trunk topped with layered leafy tiers."),
        HEAD("3D Player Head", Material.PLAYER_HEAD,
                "Floating 3D cubic head outline with front face eyes & mouth."),
        MAGIC_CIRCLE("Magic Circle (Spinning)", Material.ENCHANTING_TABLE,
                "Animated rotating arcane circle with inner star runes."),
        RECTANGLE_PILLAR("Rectangle Pillar", Material.QUARTZ_PILLAR,
                "Tall 3D rectangular column wireframe with top & bottom caps."),
        CROWN("Royal Crown", Material.GOLDEN_HELMET,
                "Circular golden crown band with 5 sharp royal peaks."),
        ARCHWAY("Portal Archway", Material.OBSIDIAN,
                "Two vertical columns crowned with a semicircular arch."),
        CHANGING_WAVES("Changing Waves (Motion)", Material.PRISMARINE_CRYSTALS,
                "Animated flowing double sine waves rippling continuously."),
        ORBITING_RINGS("Orbiting Rings (Motion)", Material.AMETHYST_CLUSTER,
                "Animated gyroscope rings spinning in 3D orbit."),
        PULSING_SPHERE("Pulsing Sphere (Motion)", Material.MAGMA_CREAM,
                "Animated 3D orb smoothly breathing in and out."),
        RISING_TORNADO("Rising Tornado (Motion)", Material.PHANTOM_MEMBRANE,
                "Animated spinning cyclone twisting upward nonstop."),
        METEOR_SHOWER("Meteor Shower (Motion)", Material.FIRE_CHARGE,
                "Animated diagonal falling meteor trails looping downward."),
        SHOCKWAVE("Expanding Shockwave (Motion)", Material.TNT,
                "Animated concentric energy rings bursting outward."),
        FLOATING_RUNES("Floating Runes (Motion)", Material.EXPERIENCE_BOTTLE,
                "Animated bobbing mystical rune points orbiting gently."),
        LASER_SWEEP("Laser Sweep (Motion)", Material.LIGHTNING_ROD,
                "Animated twin energy beams sweeping 360° around.");

        private final String displayName;
        private final Material icon;
        private final String description;

        ParticlePattern(String displayName, Material icon, String description) {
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

        public static ParticlePattern fromString(String raw) {
            if (raw != null && !raw.isBlank()) {
                for (ParticlePattern p : values()) {
                    if (p.name().equalsIgnoreCase(raw.trim())) {
                        return p;
                    }
                }
            }
            return POINT;
        }
    }

    private String particleKey = "flame";
    private ParticlePattern pattern = ParticlePattern.ORB;
    private double relX;
    private double relY;
    private double relZ;
    private int count = 20;
    private double radius = 1.5;
    private double speed = 0.02;
    private double offsetX = 0.05;
    private double offsetY = 0.05;
    private double offsetZ = 0.05;
    private static final Map<String, Set<BukkitTask>> ACTIVE_TASKS = new HashMap<>();
    private static final Set<UUID> PREVIEWING_PLAYERS = new HashSet<>();

    public static boolean isPreviewing(UUID uuid) {
        return uuid != null && PREVIEWING_PLAYERS.contains(uuid);
    }

    public static void clearPreview(UUID uuid) {
        if (uuid != null) {
            PREVIEWING_PLAYERS.remove(uuid);
        }
    }

    public static void clearAllPreviews() {
        PREVIEWING_PLAYERS.clear();
    }

    private int delayTicks = 0;
    private int durationTicks = -1; // -1 = Full Frame Duration, 0 = Single Burst, 1..12000 = Custom Ticks
    private String colorHex = "#9B5DE5";
    private float dustSize = 1.0f;
    private float rotX = 0.0f;
    private float rotY = 0.0f;
    private float rotZ = 0.0f;
    private double extendX = 1.0;
    private double extendY = 1.0;
    private double extendZ = 1.0;
    private boolean enabled = true;

    public FrameParticle(double relX, double relY, double relZ) {
        this.relX = relX;
        this.relY = relY;
        this.relZ = relZ;
    }

    public FrameParticle(String particleKey, ParticlePattern pattern,
                         double relX, double relY, double relZ,
                         int count, double radius, double speed,
                         double offsetX, double offsetY, double offsetZ,
                         int delayTicks, String colorHex, float dustSize, boolean enabled) {
        this(particleKey, pattern, relX, relY, relZ, count, radius, speed,
                offsetX, offsetY, offsetZ, delayTicks, -1, colorHex, dustSize, enabled);
    }

    public FrameParticle(String particleKey, ParticlePattern pattern,
                         double relX, double relY, double relZ,
                         int count, double radius, double speed,
                         double offsetX, double offsetY, double offsetZ,
                         int delayTicks, int durationTicks, String colorHex, float dustSize, boolean enabled) {
        this.particleKey = normalizeKey(particleKey);
        this.pattern = pattern != null ? pattern : ParticlePattern.POINT;
        this.relX = relX;
        this.relY = relY;
        this.relZ = relZ;
        this.count = Math.max(1, Math.min(250, count));
        this.radius = Math.max(0.2, Math.min(16.0, radius));
        this.speed = Math.max(0.0, Math.min(2.0, speed));
        this.offsetX = Math.max(0.0, Math.min(5.0, offsetX));
        this.offsetY = Math.max(0.0, Math.min(5.0, offsetY));
        this.offsetZ = Math.max(0.0, Math.min(5.0, offsetZ));
        this.delayTicks = Math.max(0, Math.min(12000, delayTicks));
        this.durationTicks = durationTicks < 0 ? -1 : Math.min(12000, durationTicks);
        this.colorHex = normalizeHex(colorHex);
        this.dustSize = Math.max(0.2f, Math.min(4.0f, dustSize));
        this.enabled = enabled;
    }

    public static String normalizeKey(String raw) {
        if (raw == null || raw.isBlank()) return "flame";
        String s = raw.trim().toLowerCase();
        if (s.startsWith("minecraft:")) {
            s = s.substring("minecraft:".length());
        }
        return s.replace(' ', '_');
    }

    public static String normalizeHex(String raw) {
        if (raw == null || raw.isBlank()) return "#9B5DE5";
        String clean = raw.trim().toUpperCase();
        if (!clean.startsWith("#")) clean = "#" + clean;
        if (clean.matches("#[0-9A-F]{6}")) return clean;
        return "#9B5DE5";
    }

    public Color parseColor() {
        try {
            int rgb = Integer.parseInt(colorHex.substring(1), 16);
            return Color.fromRGB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        } catch (Exception ex) {
            return Color.fromRGB(155, 93, 229);
        }
    }

    public static Particle resolveParticle(String key) {
        String norm = normalizeKey(key);
        NamespacedKey nsKey = NamespacedKey.minecraft(norm);
        Particle fromReg = Registry.PARTICLE_TYPE.get(nsKey);
        if (fromReg != null) {
            return fromReg;
        }
        try {
            return Particle.valueOf(norm.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public FrameParticle copy() {
        FrameParticle cp = new FrameParticle(particleKey, pattern, relX, relY, relZ,
                count, radius, speed, offsetX, offsetY, offsetZ,
                delayTicks, durationTicks, colorHex, dustSize, enabled);
        cp.setRotX(rotX);
        cp.setRotY(rotY);
        cp.setRotZ(rotZ);
        cp.setExtendX(extendX);
        cp.setExtendY(extendY);
        cp.setExtendZ(extendZ);
        return cp;
    }

    public Location toWorldLocation(BlockRegion region) {
        World world = region.getWorld();
        if (world == null) return null;
        return new Location(world, region.getMinX() + relX, region.getMinY() + relY, region.getMinZ() + relZ);
    }

    public void setFromWorldLocation(BlockRegion region, Location loc) {
        this.relX = loc.getX() - region.getMinX();
        this.relY = loc.getY() - region.getMinY();
        this.relZ = loc.getZ() - region.getMinZ();
    }

    public static void cancelTasksForAnimation(String animationName) {
        if (animationName == null) return;
        Set<BukkitTask> tasks = ACTIVE_TASKS.remove(animationName.toLowerCase());
        if (tasks != null) {
            for (BukkitTask task : tasks) {
                if (task != null && !task.isCancelled()) {
                    task.cancel();
                }
            }
        }
    }

    public static void cancelAllTasks() {
        for (Set<BukkitTask> tasks : ACTIVE_TASKS.values()) {
            for (BukkitTask task : tasks) {
                if (task != null && !task.isCancelled()) {
                    task.cancel();
                }
            }
        }
        ACTIVE_TASKS.clear();
        PREVIEWING_PLAYERS.clear();
    }

    public void spawnForRegion(UltimateBlockAnimation plugin, BlockRegion region) {
        spawnForRegion(plugin, null, region, 0);
    }

    public void spawnForRegion(UltimateBlockAnimation plugin, String animationName, BlockRegion region, int frameDurationTicks) {
        if (!enabled || region == null) return;
        Location origin = toWorldLocation(region);
        if (origin == null || origin.getWorld() == null) return;

        int effectiveDuration = durationTicks < 0 ? Math.max(0, frameDurationTicks) : durationTicks;
        FrameParticle snap = copy();
        String animKey = animationName == null ? "__global__" : animationName.toLowerCase();

        if (effectiveDuration <= 4) {
            if (snap.delayTicks <= 0) {
                snap.spawnAt(origin);
            } else {
                Set<BukkitTask> bucket = ACTIVE_TASKS.computeIfAbsent(animKey, k -> new HashSet<>());
                final BukkitTask[] holder = new BukkitTask[1];
                holder[0] = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    untrackTask(animKey, holder[0]);
                    if (region.areChunksLoaded()) {
                        snap.spawnAt(origin);
                    }
                }, snap.delayTicks);
                bucket.add(holder[0]);
            }
            return;
        }

        // Repeating pulse every 4 ticks across the full duration
        final int step = 4;
        Set<BukkitTask> bucket = ACTIVE_TASKS.computeIfAbsent(animKey, k -> new HashSet<>());
        final BukkitTask[] holder = new BukkitTask[1];
        final int[] elapsed = {0};
        holder[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!region.areChunksLoaded() || elapsed[0] >= effectiveDuration) {
                if (holder[0] != null) holder[0].cancel();
                untrackTask(animKey, holder[0]);
                return;
            }
            snap.spawnAt(origin);
            elapsed[0] += step;
        }, Math.max(0, snap.delayTicks), step);
        bucket.add(holder[0]);
    }

    private static void untrackTask(String animKey, BukkitTask task) {
        Set<BukkitTask> set = ACTIVE_TASKS.get(animKey);
        if (set != null && task != null) {
            set.remove(task);
            if (set.isEmpty()) {
                ACTIVE_TASKS.remove(animKey);
            }
        }
    }

    /**
     * Closes the admin's GUI for 2 seconds (40 ticks), plays a chime + continuous live particle preview,
     * and then automatically reopens the GUI right back where they left off.
     */
    public void previewForTwoSeconds(UltimateBlockAnimation plugin, Player viewer, Location origin, Runnable reopenMenu) {
        previewForTwoSeconds(plugin, viewer, null, origin, reopenMenu);
    }

    public void previewForTwoSeconds(UltimateBlockAnimation plugin, Player viewer, String animationName,
                                     Location origin, Runnable reopenMenu) {
        if (viewer == null || origin == null || origin.getWorld() == null) return;
        UUID uuid = viewer.getUniqueId();
        if (!PREVIEWING_PLAYERS.add(uuid)) {
            return;
        }
        if (animationName != null && !animationName.isBlank()) {
            cancelTasksForAnimation(animationName);
        }
        viewer.closeInventory();
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);

        final Location fixedOrigin = origin.clone();
        FrameParticle snap = copy();
        final int[] ticks = {0};
        final BukkitTask[] previewTask = new BukkitTask[1];
        previewTask[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!viewer.isOnline() || !PREVIEWING_PLAYERS.contains(uuid) || ticks[0] >= 36) {
                if (previewTask[0] != null) previewTask[0].cancel();
                return;
            }
            snap.spawnAtForPlayer(viewer, fixedOrigin);
            ticks[0] += 4;
        }, 0L, 4L);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            boolean wasPreviewing = PREVIEWING_PLAYERS.remove(uuid);
            if (!wasPreviewing || !viewer.isOnline() || reopenMenu == null) {
                return;
            }
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            reopenMenu.run();
        }, 40L);
    }

    public void spawnAtForPlayer(Player player, Location origin) {
        if (player == null || !player.isOnline() || origin == null || origin.getWorld() == null) return;
        if (!player.getWorld().equals(origin.getWorld())) return;
        Particle particle = resolveParticle(particleKey);
        if (particle == null) return;

        Object extraData = buildExtraData(particle);
        if (extraData == UNSUPPORTED_DATA) {
            return;
        }

        if (pattern == ParticlePattern.POINT) {
            double ox = hasExtends() ? Math.max(0.25, offsetX) * extendX : offsetX;
            double oy = hasExtends() ? Math.max(0.25, offsetY) * extendY : offsetY;
            double oz = hasExtends() ? Math.max(0.25, offsetZ) * extendZ : offsetZ;
            spawnSafePlayer(player, particle, origin, count, ox, oy, oz, speed, extraData);
            return;
        }
        if (pattern == ParticlePattern.SPLASH) {
            double spread = Math.max(0.25, radius * 0.45);
            spawnSafePlayer(player, particle, origin, count,
                    spread * extendX, spread * extendY, spread * extendZ, Math.max(0.08, speed), extraData);
            return;
        }

        List<Location> points = computePatternPoints(origin);
        for (Location pt : points) {
            spawnSafePlayer(player, particle, pt, 1, offsetX * 0.25, offsetY * 0.25, offsetZ * 0.25, speed, extraData);
        }
    }

    public void spawnAt(Location origin) {
        if (origin == null || origin.getWorld() == null) return;
        Particle particle = resolveParticle(particleKey);
        if (particle == null) return;

        Object extraData = buildExtraData(particle);
        if (extraData == UNSUPPORTED_DATA) {
            return;
        }

        World world = origin.getWorld();
        if (pattern == ParticlePattern.POINT) {
            double ox = hasExtends() ? Math.max(0.25, offsetX) * extendX : offsetX;
            double oy = hasExtends() ? Math.max(0.25, offsetY) * extendY : offsetY;
            double oz = hasExtends() ? Math.max(0.25, offsetZ) * extendZ : offsetZ;
            spawnSafe(world, particle, origin, count, ox, oy, oz, speed, extraData);
            return;
        }
        if (pattern == ParticlePattern.SPLASH) {
            double spread = Math.max(0.25, radius * 0.45);
            spawnSafe(world, particle, origin, count,
                    spread * extendX, spread * extendY, spread * extendZ, Math.max(0.08, speed), extraData);
            return;
        }

        List<Location> points = computePatternPoints(origin);
        for (Location pt : points) {
            spawnSafe(world, particle, pt, 1, offsetX * 0.25, offsetY * 0.25, offsetZ * 0.25, speed, extraData);
        }
    }

    private static final Object UNSUPPORTED_DATA = new Object();

    private Object buildExtraData(Particle particle) {
        Class<?> dataType = particle.getDataType();
        if (dataType == Void.class) {
            return null;
        }
        if (dataType == Particle.DustOptions.class) {
            return new Particle.DustOptions(parseColor(), dustSize);
        }
        if (dataType == Particle.DustTransition.class) {
            return new Particle.DustTransition(parseColor(), Color.WHITE, dustSize);
        }
        if (dataType == Color.class) {
            return parseColor();
        }
        if (dataType == BlockData.class) {
            return Material.STONE.createBlockData();
        }
        if (dataType == ItemStack.class) {
            return new ItemStack(Material.DIAMOND);
        }
        if (dataType == Float.class) {
            return 0.0f;
        }
        if (dataType == Integer.class) {
            return 0;
        }
        return UNSUPPORTED_DATA;
    }

    private void spawnSafe(World world, Particle particle, Location loc, int amt,
                           double ox, double oy, double oz, double spd, Object data) {
        try {
            if (data != null) {
                world.spawnParticle(particle, loc, amt, ox, oy, oz, spd, data, true);
            } else {
                world.spawnParticle(particle, loc, amt, ox, oy, oz, spd, null, true);
            }
        } catch (Exception ignored) {
        }
    }

    private void spawnSafePlayer(Player player, Particle particle, Location loc, int amt,
                                 double ox, double oy, double oz, double spd, Object data) {
        try {
            if (data != null) {
                player.spawnParticle(particle, loc, amt, ox, oy, oz, spd, data, true);
            } else {
                player.spawnParticle(particle, loc, amt, ox, oy, oz, spd, null, true);
            }
        } catch (Exception ignored) {
        }
    }

    private List<Location> computePatternPoints(Location origin) {
        int pts = Math.max(6, Math.min(180, count));
        List<Location> out = new ArrayList<>(pts);
        double r = radius;
        double timeSec = (Bukkit.getCurrentTick() % 72000L) / 20.0;

        switch (pattern) {
            case CIRCLE -> {
                for (int i = 0; i < pts; i++) {
                    double angle = (2.0 * Math.PI * i) / pts;
                    out.add(origin.clone().add(Math.cos(angle) * r, 0, Math.sin(angle) * r));
                }
            }
            case VERTICAL_CIRCLE -> {
                for (int i = 0; i < pts; i++) {
                    double angle = (2.0 * Math.PI * i) / pts;
                    out.add(origin.clone().add(Math.cos(angle) * r, Math.sin(angle) * r, 0));
                }
            }
            case ORB -> {
                // Fibonacci sphere for even 3D distribution
                double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
                for (int i = 0; i < pts; i++) {
                    double y = 1.0 - (2.0 * i) / Math.max(1, pts - 1);
                    double radAtY = Math.sqrt(Math.max(0.0, 1.0 - y * y));
                    double theta = goldenAngle * i;
                    out.add(origin.clone().add(Math.cos(theta) * radAtY * r, y * r, Math.sin(theta) * radAtY * r));
                }
            }
            case STAR -> {
                // 5-pointed star (10 vertices alternating outer radius & inner radius)
                double[] vx = new double[10];
                double[] vz = new double[10];
                for (int i = 0; i < 10; i++) {
                    double ang = (Math.PI * 2.0 * i / 10.0) - (Math.PI / 2.0);
                    double rad = (i % 2 == 0) ? r : (r * 0.42);
                    vx[i] = Math.cos(ang) * rad;
                    vz[i] = Math.sin(ang) * rad;
                }
                int perEdge = Math.max(2, pts / 10);
                for (int e = 0; e < 10; e++) {
                    int next = (e + 1) % 10;
                    for (int s = 0; s < perEdge; s++) {
                        double t = (double) s / perEdge;
                        out.add(origin.clone().add(
                                vx[e] + (vx[next] - vx[e]) * t,
                                0,
                                vz[e] + (vz[next] - vz[e]) * t
                        ));
                    }
                }
            }
            case SQUARE -> {
                int perSide = Math.max(2, pts / 4);
                for (int s = 0; s < perSide; s++) {
                    double t = -r + (2.0 * r * s / perSide);
                    out.add(origin.clone().add(t, 0, -r));
                    out.add(origin.clone().add(r, 0, t));
                    out.add(origin.clone().add(-t, 0, r));
                    out.add(origin.clone().add(-r, 0, -t));
                }
            }
            case CUBE -> {
                int perEdge = Math.max(2, pts / 12);
                double[] signs = {-r, r};
                for (int s = 0; s <= perEdge; s++) {
                    double t = -r + (2.0 * r * s / perEdge);
                    for (double a : signs) {
                        for (double b : signs) {
                            out.add(origin.clone().add(t, a, b));
                            out.add(origin.clone().add(a, t, b));
                            out.add(origin.clone().add(a, b, t));
                        }
                    }
                }
            }
            case LINE_UP -> {
                double len = r * 2.0;
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add(0, (len * i) / Math.max(1, pts - 1), 0));
                }
            }
            case LINE_DOWN -> {
                double len = r * 2.0;
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add(0, -(len * i) / Math.max(1, pts - 1), 0));
                }
            }
            case LINE_NORTH -> {
                double len = r * 2.0;
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add(0, 0, -(len * i) / Math.max(1, pts - 1)));
                }
            }
            case LINE_SOUTH -> {
                double len = r * 2.0;
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add(0, 0, (len * i) / Math.max(1, pts - 1)));
                }
            }
            case LINE_EAST -> {
                double len = r * 2.0;
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add((len * i) / Math.max(1, pts - 1), 0, 0));
                }
            }
            case LINE_WEST -> {
                double len = r * 2.0;
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add(-(len * i) / Math.max(1, pts - 1), 0, 0));
                }
            }
            case SPIRAL -> {
                double height = r * 2.2;
                for (int i = 0; i < pts; i++) {
                    double frac = (double) i / Math.max(1, pts - 1);
                    double angle = frac * Math.PI * 6.0;
                    out.add(origin.clone().add(Math.cos(angle) * r * 0.7, frac * height, Math.sin(angle) * r * 0.7));
                }
            }
            case VORTEX -> {
                double height = r * 2.4;
                for (int i = 0; i < pts; i++) {
                    double frac = (double) i / Math.max(1, pts - 1);
                    double angle = frac * Math.PI * 8.0;
                    double curR = 0.2 + frac * r;
                    out.add(origin.clone().add(Math.cos(angle) * curR, frac * height, Math.sin(angle) * curR));
                }
            }
            case HEART -> {
                for (int i = 0; i < pts; i++) {
                    double t = (2.0 * Math.PI * i) / pts;
                    double hx = 16.0 * Math.pow(Math.sin(t), 3) / 16.0 * r;
                    double hy = (13.0 * Math.cos(t) - 5.0 * Math.cos(2.0 * t)
                            - 2.0 * Math.cos(3.0 * t) - Math.cos(4.0 * t)) / 16.0 * r;
                    out.add(origin.clone().add(hx, hy, 0));
                }
            }
            case DOUBLE_HELIX -> {
                double height = r * 2.4;
                int perStrand = Math.max(4, pts / 2);
                for (int i = 0; i < perStrand; i++) {
                    double frac = (double) i / Math.max(1, perStrand - 1);
                    double angle = frac * Math.PI * 6.0;
                    double rad = r * 0.65;
                    out.add(origin.clone().add(Math.cos(angle) * rad, frac * height, Math.sin(angle) * rad));
                    out.add(origin.clone().add(Math.cos(angle + Math.PI) * rad, frac * height, Math.sin(angle + Math.PI) * rad));
                }
            }
            case CONE -> {
                double height = r * 2.0;
                int rings = 5;
                int perRing = Math.max(4, pts / rings);
                for (int ring = 0; ring < rings; ring++) {
                    double frac = (double) (ring + 1) / rings;
                    double curR = r * frac;
                    double y = height * (1.0 - frac);
                    for (int i = 0; i < perRing; i++) {
                        double ang = (2.0 * Math.PI * i) / perRing;
                        out.add(origin.clone().add(Math.cos(ang) * curR, y, Math.sin(ang) * curR));
                    }
                }
                out.add(origin.clone().add(0, height, 0));
            }
            case PYRAMID -> {
                double h = r * 1.6;
                double[][] basePts = {{-r, 0, -r}, {r, 0, -r}, {r, 0, r}, {-r, 0, r}};
                int perEdge = Math.max(2, pts / 8);
                for (int e = 0; e < 4; e++) {
                    double[] a = basePts[e];
                    double[] b = basePts[(e + 1) % 4];
                    for (int s = 0; s < perEdge; s++) {
                        double t = (double) s / perEdge;
                        out.add(origin.clone().add(a[0] + (b[0] - a[0]) * t, 0, a[2] + (b[2] - a[2]) * t));
                        out.add(origin.clone().add(a[0] * (1.0 - t), h * t, a[2] * (1.0 - t)));
                    }
                }
                out.add(origin.clone().add(0, h, 0));
            }
            case DIAMOND -> {
                double h = r * 1.3;
                double[][] eq = {{r, 0, 0}, {0, 0, r}, {-r, 0, 0}, {0, 0, -r}};
                int perEdge = Math.max(2, pts / 12);
                for (int e = 0; e < 4; e++) {
                    double[] a = eq[e];
                    double[] b = eq[(e + 1) % 4];
                    for (int s = 0; s < perEdge; s++) {
                        double t = (double) s / perEdge;
                        out.add(origin.clone().add(a[0] + (b[0] - a[0]) * t, 0, a[2] + (b[2] - a[2]) * t));
                        out.add(origin.clone().add(a[0] * (1.0 - t), h * t, a[2] * (1.0 - t)));
                        out.add(origin.clone().add(a[0] * (1.0 - t), -h * t, a[2] * (1.0 - t)));
                    }
                }
            }
            case TRIANGLE -> {
                double[][] verts = new double[3][2];
                for (int i = 0; i < 3; i++) {
                    double ang = (2.0 * Math.PI * i / 3.0) - (Math.PI / 2.0);
                    verts[i][0] = Math.cos(ang) * r;
                    verts[i][1] = Math.sin(ang) * r;
                }
                int perEdge = Math.max(3, pts / 3);
                for (int e = 0; e < 3; e++) {
                    int next = (e + 1) % 3;
                    for (int s = 0; s < perEdge; s++) {
                        double t = (double) s / perEdge;
                        out.add(origin.clone().add(
                                verts[e][0] + (verts[next][0] - verts[e][0]) * t,
                                0,
                                verts[e][1] + (verts[next][1] - verts[e][1]) * t
                        ));
                    }
                }
            }
            case HEXAGON -> {
                double[][] verts = new double[6][2];
                for (int i = 0; i < 6; i++) {
                    double ang = (2.0 * Math.PI * i / 6.0);
                    verts[i][0] = Math.cos(ang) * r;
                    verts[i][1] = Math.sin(ang) * r;
                }
                int perEdge = Math.max(2, pts / 6);
                for (int e = 0; e < 6; e++) {
                    int next = (e + 1) % 6;
                    for (int s = 0; s < perEdge; s++) {
                        double t = (double) s / perEdge;
                        out.add(origin.clone().add(
                                verts[e][0] + (verts[next][0] - verts[e][0]) * t,
                                0,
                                verts[e][1] + (verts[next][1] - verts[e][1]) * t
                        ));
                    }
                }
            }
            case CROSS -> {
                int half = Math.max(4, pts / 2);
                for (int i = 0; i < half; i++) {
                    double t = -r + (2.0 * r * i) / Math.max(1, half - 1);
                    out.add(origin.clone().add(t, 0, 0));
                    out.add(origin.clone().add(0, 0, t));
                }
            }
            case X_SHAPE -> {
                int half = Math.max(4, pts / 2);
                for (int i = 0; i < half; i++) {
                    double t = -r + (2.0 * r * i) / Math.max(1, half - 1);
                    out.add(origin.clone().add(t, 0, t));
                    out.add(origin.clone().add(t, 0, -t));
                }
            }
            case WINGS -> {
                int perWing = Math.max(6, pts / 2);
                for (int i = 0; i < perWing; i++) {
                    double t = (Math.PI * i) / Math.max(1, perWing - 1);
                    double sinT = Math.sin(t);
                    double wx = (0.35 + sinT * 0.95) * r * Math.sin(t * 0.85);
                    double wy = (Math.cos(t) * 0.75 + Math.sin(2.0 * t) * 0.25) * r;
                    double wz = -sinT * 0.25 * r;
                    out.add(origin.clone().add(wx, wy, wz));
                    out.add(origin.clone().add(-wx, wy, wz));
                }
            }
            case WAVE -> {
                double len = r * 2.6;
                for (int i = 0; i < pts; i++) {
                    double frac = (double) i / Math.max(1, pts - 1);
                    double x = -len * 0.5 + len * frac;
                    double y = Math.sin(frac * Math.PI * 4.0) * (r * 0.45);
                    out.add(origin.clone().add(x, y, 0));
                }
            }
            case FOUNTAIN -> {
                int streams = 6;
                int perStream = Math.max(4, pts / streams);
                for (int s = 0; s < streams; s++) {
                    double ang = (2.0 * Math.PI * s) / streams;
                    double dx = Math.cos(ang);
                    double dz = Math.sin(ang);
                    for (int i = 0; i < perStream; i++) {
                        double frac = (double) i / Math.max(1, perStream - 1);
                        double dist = frac * r;
                        double y = 4.0 * frac * (1.0 - frac) * (r * 0.95);
                        out.add(origin.clone().add(dx * dist, y, dz * dist));
                    }
                }
            }

            // --- Sculpted Shapes & Animated Motion Patterns ---
            case TREE -> {
                // Trunk (4 vertical ribs from y=0 to y=0.9*r) + 4 layered conical canopy tiers up to y=2.6*r
                int trunkSteps = Math.max(4, pts / 12);
                double trunkR = r * 0.16;
                double trunkH = r * 0.95;
                for (int i = 0; i < trunkSteps; i++) {
                    double y = (trunkH * i) / Math.max(1, trunkSteps - 1);
                    for (int c = 0; c < 4; c++) {
                        double ang = (Math.PI * 0.5) * c;
                        out.add(origin.clone().add(Math.cos(ang) * trunkR, y, Math.sin(ang) * trunkR));
                    }
                }
                int tiers = 4;
                int perTier = Math.max(6, (pts - trunkSteps) / tiers);
                for (int t = 0; t < tiers; t++) {
                    double frac = (double) t / tiers;
                    double tierR = r * (1.0 - frac * 0.72);
                    double tierY = trunkH * 0.85 + frac * (r * 1.65);
                    for (int i = 0; i < perTier; i++) {
                        double ang = (2.0 * Math.PI * i) / perTier + (t * 0.35);
                        out.add(origin.clone().add(Math.cos(ang) * tierR, tierY, Math.sin(ang) * tierR));
                    }
                }
                out.add(origin.clone().add(0, trunkH * 0.85 + r * 1.75, 0));
            }
            case HEAD -> {
                // 3D wireframe head cube + front face eyes & mouth on +Z face
                double half = r * 0.75;
                int perEdge = Math.max(2, pts / 14);
                double[] signs = {-half, half};
                for (int s = 0; s <= perEdge; s++) {
                    double t = -half + (2.0 * half * s / perEdge);
                    for (double a : signs) {
                        for (double b : signs) {
                            out.add(origin.clone().add(t, a, b));
                            out.add(origin.clone().add(a, t, b));
                            out.add(origin.clone().add(a, b, t));
                        }
                    }
                }
                // Eyes on front (+Z)
                double faceZ = half + 0.04;
                out.add(origin.clone().add(-half * 0.42, half * 0.22, faceZ));
                out.add(origin.clone().add(-half * 0.28, half * 0.22, faceZ));
                out.add(origin.clone().add(half * 0.28, half * 0.22, faceZ));
                out.add(origin.clone().add(half * 0.42, half * 0.22, faceZ));
                // Smile / mouth line
                for (int m = -2; m <= 2; m++) {
                    double mx = (m / 2.0) * (half * 0.42);
                    double my = -half * 0.35 + (m * m) * (half * 0.03);
                    out.add(origin.clone().add(mx, my, faceZ));
                }
            }
            case MAGIC_CIRCLE -> {
                // Animated spinning outer ring + inner ring + counter-rotating 6-point hexagram
                double spin = timeSec * 1.1;
                double counterSpin = -timeSec * 0.7;
                int outerPts = Math.max(12, pts / 2);
                for (int i = 0; i < outerPts; i++) {
                    double ang = (2.0 * Math.PI * i) / outerPts + spin;
                    out.add(origin.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
                }
                int innerPts = Math.max(8, pts / 4);
                for (int i = 0; i < innerPts; i++) {
                    double ang = (2.0 * Math.PI * i) / innerPts + counterSpin;
                    out.add(origin.clone().add(Math.cos(ang) * (r * 0.68), 0, Math.sin(ang) * (r * 0.68)));
                }
                // Two interlocking triangles (hexagram) rotating with spin
                int perEdge = Math.max(3, pts / 12);
                for (int tri = 0; tri < 2; tri++) {
                    double offset = spin + (tri * Math.PI / 3.0);
                    double[][] v = new double[3][2];
                    for (int k = 0; k < 3; k++) {
                        double a = offset + (2.0 * Math.PI * k / 3.0);
                        v[k][0] = Math.cos(a) * (r * 0.94);
                        v[k][1] = Math.sin(a) * (r * 0.94);
                    }
                    for (int e = 0; e < 3; e++) {
                        int nxt = (e + 1) % 3;
                        for (int s = 0; s < perEdge; s++) {
                            double t = (double) s / perEdge;
                            out.add(origin.clone().add(
                                    v[e][0] + (v[nxt][0] - v[e][0]) * t,
                                    0,
                                    v[e][1] + (v[nxt][1] - v[e][1]) * t
                            ));
                        }
                    }
                }
            }
            case RECTANGLE_PILLAR -> {
                // Tall 3D rectangular pillar wireframe: width = r*1.1, depth = r*0.75, height = r*2.8
                double hx = r * 0.55;
                double hz = r * 0.40;
                double h = r * 2.8;
                int vSteps = Math.max(4, pts / 8);
                int hSteps = Math.max(3, pts / 14);
                double[][] corners = {{-hx, -hz}, {hx, -hz}, {hx, hz}, {-hx, hz}};
                // 4 vertical corner pillars
                for (double[] c : corners) {
                    for (int i = 0; i <= vSteps; i++) {
                        out.add(origin.clone().add(c[0], (h * i) / vSteps, c[1]));
                    }
                }
                // Bottom, middle, and top rectangular caps
                double[] ys = {0.0, h * 0.5, h};
                for (double y : ys) {
                    for (int e = 0; e < 4; e++) {
                        double[] a = corners[e];
                        double[] b = corners[(e + 1) % 4];
                        for (int s = 0; s < hSteps; s++) {
                            double t = (double) s / hSteps;
                            out.add(origin.clone().add(
                                    a[0] + (b[0] - a[0]) * t,
                                    y,
                                    a[1] + (b[1] - a[1]) * t
                            ));
                        }
                    }
                }
            }
            case CROWN -> {
                // Base ring + 5 triangular crown peaks rising upward
                int ringPts = Math.max(10, pts / 2);
                for (int i = 0; i < ringPts; i++) {
                    double ang = (2.0 * Math.PI * i) / ringPts;
                    out.add(origin.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
                }
                int peaks = 5;
                int perPeak = Math.max(4, pts / (peaks * 2));
                double peakH = r * 0.72;
                for (int p = 0; p < peaks; p++) {
                    double startAng = (2.0 * Math.PI * p) / peaks;
                    double midAng = (2.0 * Math.PI * (p + 0.5)) / peaks;
                    double endAng = (2.0 * Math.PI * (p + 1)) / peaks;
                    for (int s = 0; s <= perPeak; s++) {
                        double t = (double) s / perPeak;
                        double angUp = startAng + (midAng - startAng) * t;
                        out.add(origin.clone().add(Math.cos(angUp) * r, peakH * t, Math.sin(angUp) * r));
                        double angDown = midAng + (endAng - midAng) * t;
                        out.add(origin.clone().add(Math.cos(angDown) * r, peakH * (1.0 - t), Math.sin(angDown) * r));
                    }
                }
            }
            case ARCHWAY -> {
                // Two vertical side pillars up to height = r*1.3, topped by a semicircular arch of radius r
                double pillarH = r * 1.3;
                int sidePts = Math.max(4, pts / 4);
                for (int i = 0; i < sidePts; i++) {
                    double y = (pillarH * i) / Math.max(1, sidePts - 1);
                    out.add(origin.clone().add(-r, y, 0));
                    out.add(origin.clone().add(r, y, 0));
                }
                int archPts = Math.max(8, pts / 2);
                for (int i = 0; i <= archPts; i++) {
                    double ang = (Math.PI * i) / archPts;
                    out.add(origin.clone().add(Math.cos(ang) * r, pillarH + Math.sin(ang) * r, 0));
                }
            }
            case CHANGING_WAVES -> {
                // Animated twin rippling sine waves moving smoothly with timeSec
                double len = r * 2.8;
                double phase = timeSec * 4.2;
                int perWave = Math.max(6, pts / 2);
                for (int i = 0; i < perWave; i++) {
                    double frac = (double) i / Math.max(1, perWave - 1);
                    double x = -len * 0.5 + len * frac;
                    double y1 = Math.sin(frac * Math.PI * 4.0 - phase) * (r * 0.50);
                    double z1 = Math.cos(frac * Math.PI * 2.0 - phase * 0.5) * (r * 0.25);
                    out.add(origin.clone().add(x, y1, z1));

                    double y2 = Math.cos(frac * Math.PI * 4.0 + phase * 0.85) * (r * 0.40);
                    double z2 = -z1;
                    out.add(origin.clone().add(x, y2, z2));
                }
            }
            case ORBITING_RINGS -> {
                // 3 gyroscope rings continuously precessing in 3D space
                double spinA = timeSec * 1.8;
                double spinB = timeSec * 1.3;
                int perRing = Math.max(6, pts / 3);
                for (int i = 0; i < perRing; i++) {
                    double a = (2.0 * Math.PI * i) / perRing + spinA;
                    // Ring 1: tilted around X
                    double rx1 = Math.cos(a) * r;
                    double ry1 = Math.sin(a) * r * Math.sin(spinB);
                    double rz1 = Math.sin(a) * r * Math.cos(spinB);
                    out.add(origin.clone().add(rx1, ry1, rz1));

                    // Ring 2: tilted around Z
                    double rx2 = Math.cos(a) * r * Math.cos(spinB + 1.0);
                    double ry2 = Math.cos(a) * r * Math.sin(spinB + 1.0);
                    double rz2 = Math.sin(a) * r;
                    out.add(origin.clone().add(rx2, ry2, rz2));

                    // Ring 3: equatorial counter-ring
                    double b = (2.0 * Math.PI * i) / perRing - spinA;
                    out.add(origin.clone().add(Math.cos(b) * (r * 0.65), 0, Math.sin(b) * (r * 0.65)));
                }
            }
            case PULSING_SPHERE -> {
                // Animated breathing Fibonacci sphere pulsing between 0.45*r and 1.15*r
                double pulse = 0.80 + 0.35 * Math.sin(timeSec * 3.6);
                double curR = r * pulse;
                double spin = timeSec * 0.9;
                double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
                for (int i = 0; i < pts; i++) {
                    double y = 1.0 - (2.0 * i) / Math.max(1, pts - 1);
                    double radAtY = Math.sqrt(Math.max(0.0, 1.0 - y * y));
                    double theta = goldenAngle * i + spin;
                    out.add(origin.clone().add(Math.cos(theta) * radAtY * curR, y * curR, Math.sin(theta) * radAtY * curR));
                }
            }
            case RISING_TORNADO -> {
                // Animated spinning cyclone funnel with upward-traveling spiral bands
                double height = r * 2.8;
                double spin = timeSec * 5.0;
                double risePhase = (timeSec * 0.55) % 1.0;
                for (int i = 0; i < pts; i++) {
                    double frac = (((double) i / Math.max(1, pts - 1)) + risePhase) % 1.0;
                    double angle = frac * Math.PI * 10.0 + spin;
                    double curR = 0.18 + Math.pow(frac, 1.25) * r;
                    out.add(origin.clone().add(Math.cos(angle) * curR, frac * height, Math.sin(angle) * curR));
                }
            }
            case METEOR_SHOWER -> {
                // Animated diagonal falling streaks looping smoothly across a box around origin
                int streaks = 5;
                int tailPts = Math.max(3, pts / streaks);
                double fallH = r * 2.4;
                for (int s = 0; s < streaks; s++) {
                    double seedAng = (2.0 * Math.PI * s) / streaks;
                    double baseX = Math.cos(seedAng) * (r * 0.75);
                    double baseZ = Math.sin(seedAng) * (r * 0.75);
                    double progress = ((timeSec * 0.9) + (s * 0.23)) % 1.0;
                    for (int t = 0; t < tailPts; t++) {
                        double p = progress - (t * 0.055);
                        if (p < 0) p += 1.0;
                        double x = baseX + (p - 0.5) * r;
                        double y = fallH * (1.0 - p);
                        double z = baseZ + (p - 0.5) * (r * 0.5);
                        out.add(origin.clone().add(x, y, z));
                    }
                }
            }
            case SHOCKWAVE -> {
                // 2 expanding concentric horizontal energy rings bursting outward & looping
                int perRing = Math.max(8, pts / 2);
                for (int wave = 0; wave < 2; wave++) {
                    double frac = ((timeSec * 0.85) + (wave * 0.5)) % 1.0;
                    double curR = Math.max(0.15, frac * r * 1.4);
                    double y = Math.sin(frac * Math.PI) * (r * 0.18);
                    for (int i = 0; i < perRing; i++) {
                        double ang = (2.0 * Math.PI * i) / perRing;
                        out.add(origin.clone().add(Math.cos(ang) * curR, y, Math.sin(ang) * curR));
                    }
                }
            }
            case FLOATING_RUNES -> {
                // Mystical bobbing rune points orbiting slowly at staggered heights
                double orbit = timeSec * 0.85;
                for (int i = 0; i < pts; i++) {
                    double ang = (2.0 * Math.PI * i) / pts + orbit;
                    double dist = r * (0.55 + 0.45 * Math.sin(i * 1.7));
                    double bob = Math.sin(timeSec * 2.8 + i * 0.9) * (r * 0.45) + (r * 0.6);
                    out.add(origin.clone().add(Math.cos(ang) * dist, bob, Math.sin(ang) * dist));
                }
            }
            case LASER_SWEEP -> {
                // Twin rotating energy beams sweeping 360° horizontally around origin
                double sweep = timeSec * 2.4;
                double len = r * 1.8;
                int half = Math.max(4, pts / 2);
                double dx = Math.cos(sweep);
                double dz = Math.sin(sweep);
                for (int i = 0; i < half; i++) {
                    double dist = (len * i) / Math.max(1, half - 1);
                    out.add(origin.clone().add(dx * dist, 0, dz * dist));
                    out.add(origin.clone().add(-dx * dist, 0, -dz * dist));
                }
            }

            default -> {
                ThreadLocalRandom rng = ThreadLocalRandom.current();
                for (int i = 0; i < pts; i++) {
                    out.add(origin.clone().add(rng.nextDouble(-r, r), rng.nextDouble(-r, r), rng.nextDouble(-r, r)));
                }
            }
        }

        // Apply independent X / Y / Z axis extends in local shape space
        if (hasExtends()) {
            double ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
            for (Location pt : out) {
                pt.setX(ox + (pt.getX() - ox) * extendX);
                pt.setY(oy + (pt.getY() - oy) * extendY);
                pt.setZ(oz + (pt.getZ() - oz) * extendZ);
            }
        }

        // Apply 3D Euler rotation (Roll Z -> Pitch X -> Yaw Y) around origin
        if (hasRotation()) {
            double rx = Math.toRadians(rotX);
            double ry = Math.toRadians(-rotY);
            double rz = Math.toRadians(rotZ);
            double cosX = Math.cos(rx), sinX = Math.sin(rx);
            double cosY = Math.cos(ry), sinY = Math.sin(ry);
            double cosZ = Math.cos(rz), sinZ = Math.sin(rz);
            double ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();

            for (Location pt : out) {
                double x = pt.getX() - ox;
                double y = pt.getY() - oy;
                double z = pt.getZ() - oz;

                // Roll (Z)
                double x1 = x * cosZ - y * sinZ;
                double y1 = x * sinZ + y * cosZ;
                double z1 = z;

                // Pitch (X)
                double x2 = x1;
                double y2 = y1 * cosX - z1 * sinX;
                double z2 = y1 * sinX + z1 * cosX;

                // Yaw (Y)
                double x3 = x2 * cosY + z2 * sinY;
                double y3 = y2;
                double z3 = -x2 * sinY + z2 * cosY;

                pt.setX(ox + x3);
                pt.setY(oy + y3);
                pt.setZ(oz + z3);
            }
        }
        return out;
    }

    public String getParticleKey() { return particleKey; }
    public void setParticleKey(String particleKey) { this.particleKey = normalizeKey(particleKey); }

    public ParticlePattern getPattern() { return pattern; }
    public void setPattern(ParticlePattern pattern) { this.pattern = pattern != null ? pattern : ParticlePattern.POINT; }

    public double getRelX() { return relX; }
    public void setRelX(double relX) { this.relX = relX; }

    public double getRelY() { return relY; }
    public void setRelY(double relY) { this.relY = relY; }

    public double getRelZ() { return relZ; }
    public void setRelZ(double relZ) { this.relZ = relZ; }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = Math.max(1, Math.min(250, count)); }

    public double getRadius() { return radius; }
    public void setRadius(double radius) { this.radius = Math.max(0.2, Math.min(16.0, radius)); }

    public double getSpeed() { return speed; }
    public void setSpeed(double speed) { this.speed = Math.max(0.0, Math.min(2.0, speed)); }

    public double getOffsetX() { return offsetX; }
    public void setOffsetX(double offsetX) { this.offsetX = Math.max(0.0, Math.min(5.0, offsetX)); }

    public double getOffsetY() { return offsetY; }
    public void setOffsetY(double offsetY) { this.offsetY = Math.max(0.0, Math.min(5.0, offsetY)); }

    public double getOffsetZ() { return offsetZ; }
    public void setOffsetZ(double offsetZ) { this.offsetZ = Math.max(0.0, Math.min(5.0, offsetZ)); }

    public int getDelayTicks() { return delayTicks; }
    public void setDelayTicks(int delayTicks) { this.delayTicks = Math.max(0, Math.min(12000, delayTicks)); }

    public int getDurationTicks() { return durationTicks; }
    public void setDurationTicks(int durationTicks) { this.durationTicks = durationTicks < 0 ? -1 : Math.min(12000, durationTicks); }

    public String formatDuration() {
        if (durationTicks < 0) return "Full Frame";
        if (durationTicks == 0) return "1-Time Burst";
        return durationTicks + "t";
    }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = normalizeHex(colorHex); }

    public float getDustSize() { return dustSize; }
    public void setDustSize(float dustSize) { this.dustSize = Math.max(0.2f, Math.min(4.0f, dustSize)); }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public float getRotX() { return rotX; }
    public void setRotX(float rotX) { this.rotX = normalizeAngle(rotX); }

    public float getRotY() { return rotY; }
    public void setRotY(float rotY) { this.rotY = normalizeAngle(rotY); }

    public float getRotZ() { return rotZ; }
    public void setRotZ(float rotZ) { this.rotZ = normalizeAngle(rotZ); }

    public boolean hasRotation() {
        return Math.abs(rotX) > 0.01f || Math.abs(rotY) > 0.01f || Math.abs(rotZ) > 0.01f;
    }

    public String formatRotation() {
        return String.format("%.0f° / %.0f° / %.0f°", rotX, rotY, rotZ);
    }

    public double getExtendX() { return extendX; }
    public void setExtendX(double extendX) { this.extendX = clampExtend(extendX); }

    public double getExtendY() { return extendY; }
    public void setExtendY(double extendY) { this.extendY = clampExtend(extendY); }

    public double getExtendZ() { return extendZ; }
    public void setExtendZ(double extendZ) { this.extendZ = clampExtend(extendZ); }

    public boolean hasExtends() {
        return Math.abs(extendX - 1.0) > 0.01 || Math.abs(extendY - 1.0) > 0.01 || Math.abs(extendZ - 1.0) > 0.01;
    }

    public String formatExtends() {
        return String.format("%.1fx / %.1fx / %.1fx", extendX, extendY, extendZ);
    }

    private static double clampExtend(double val) {
        if (Double.isNaN(val) || Double.isInfinite(val)) return 1.0;
        double clamped = Math.max(0.1, Math.min(10.0, val));
        return Math.round(clamped * 10.0) / 10.0;
    }

    private static float normalizeAngle(float deg) {
        float norm = deg % 360.0f;
        if (norm < 0.0f) norm += 360.0f;
        return Math.abs(norm - 360.0f) < 0.01f ? 0.0f : norm;
    }

    public String formatCoords() {
        return String.format("%.1f, %.1f, %.1f", relX, relY, relZ);
    }
}
