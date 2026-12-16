package com.kingleo.ultimateblockanimation.storage;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.BlockUpdateMode;
import com.kingleo.ultimateblockanimation.model.CommandAction;
import com.kingleo.ultimateblockanimation.model.FrameConditionAction;
import com.kingleo.ultimateblockanimation.model.FrameConditionType;
import com.kingleo.ultimateblockanimation.model.FrameEntitySnapshot;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.model.FrameSound;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import com.kingleo.ultimateblockanimation.model.PlaybackMode;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Handles saving, loading, exporting, and importing animations using meta.yml and GZIP-compressed .uba frame files (UBA1-UBA7 compatible)
 * as well as portable .ubapack ZIP bundles.
 */
public final class AnimationStorage {

    private static final int MAGIC_V1 = 0x55424131; // "UBA1"
    private static final int MAGIC_V2 = 0x55424132; // "UBA2"
    private static final int MAGIC_V3 = 0x55424133; // "UBA3" (+ basic FrameSound)
    private static final int MAGIC_V4 = 0x55424134; // "UBA4" (+ SoundCategory, pitchVariance, delayTicks, playAtPlayer)
    private static final int MAGIC_V5 = 0x55424135; // "UBA5" (+ per-frame CommandAction list)
    private static final int MAGIC_V6 = 0x55424136; // "UBA6" (+ per-frame FrameParticle list)
    private static final int MAGIC_V7 = 0x55424137; // "UBA7" (+ FrameParticle durationTicks)
    private static final int MAGIC_V8 = 0x55424138; // "UBA8" (+ FrameParticle 3D rotation rotX/rotY/rotZ)
    private static final int MAGIC_V9 = 0x55424139; // "UBA9" (+ FrameParticle X/Y/Z extends)

    public static final String PACK_EXTENSION = ".ubapack";

    public record PackInfo(
            File file,
            String animationName,
            int frameCount,
            int width,
            int height,
            int length,
            long fileSizeBytes,
            String folderLabel
    ) {}

    private final UltimateBlockAnimation plugin;
    private final File animationsDir;
    private final File exportsDir;
    private final File importsDir;
    private final File presetsDir;

    public AnimationStorage(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
        this.animationsDir = new File(plugin.getDataFolder(), "animations");
        this.exportsDir = new File(plugin.getDataFolder(), "exports");
        this.importsDir = new File(plugin.getDataFolder(), "imports");
        this.presetsDir = new File(plugin.getDataFolder(), "presets");
        if (!animationsDir.exists()) {
            animationsDir.mkdirs();
        }
        if (!exportsDir.exists()) {
            exportsDir.mkdirs();
        }
        if (!importsDir.exists()) {
            importsDir.mkdirs();
        }
        if (!presetsDir.exists()) {
            presetsDir.mkdirs();
        }
    }

    public File getExportsDir() {
        return exportsDir;
    }

    public File getImportsDir() {
        return importsDir;
    }

    public File getPresetsDir() {
        return presetsDir;
    }

    /**
     * Saves a BlockAnimation as a reusable animation preset inside presets/<presetName>.ubapack.
     */
    public File saveAnimationPreset(BlockAnimation animation, String presetName) throws IOException {
        if (!presetsDir.exists()) {
            presetsDir.mkdirs();
        }
        String clean = (presetName == null || presetName.isBlank()) ? animation.getName() : presetName.trim();
        clean = clean.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (clean.isEmpty()) clean = "preset";
        if (clean.length() > 32) clean = clean.substring(0, 32);

        File outFile = safeResolve(presetsDir, clean + PACK_EXTENSION);
        if (outFile == null) {
            throw new IOException("Invalid preset name: " + clean);
        }

        YamlConfiguration meta = buildMetaYaml(animation);
        meta.set("name", clean);
        meta.set("pack-format", 1);
        meta.set("exported-by", plugin.getPluginMeta().getVersion());
        meta.set("exported-at", System.currentTimeMillis());

        List<AnimationFrame> framesSnapshot = new ArrayList<>();
        for (AnimationFrame frame : animation.getFrames()) {
            framesSnapshot.add(frame.copy());
        }

        try (ZipOutputStream zos = new ZipOutputStream(
                new BufferedOutputStream(new FileOutputStream(outFile)), StandardCharsets.UTF_8)) {
            zos.putNextEntry(new ZipEntry("meta.yml"));
            zos.write(meta.saveToString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            for (int i = 0; i < framesSnapshot.size(); i++) {
                zos.putNextEntry(new ZipEntry("frames/frame_" + i + ".uba"));
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                writeFrameStream(baos, framesSnapshot.get(i));
                zos.write(baos.toByteArray());
                zos.closeEntry();
            }
        }
        return outFile;
    }

    public List<PackInfo> listAnimationPresets() {
        List<PackInfo> list = new ArrayList<>();
        File[] files = presetsDir.listFiles((dir, name) -> name.toLowerCase().endsWith(PACK_EXTENSION));
        if (files != null) {
            Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
            for (File f : files) {
                PackInfo info = readPackInfo(f, "presets");
                if (info != null) {
                    list.add(info);
                }
            }
        }
        return list;
    }

    public boolean deleteAnimationPreset(File presetFile) {
        if (presetFile == null || !presetFile.isFile()) return false;
        File safe = safeResolve(presetsDir, presetFile.getName());
        return safe != null && safe.isFile() && safe.delete();
    }

    public List<BlockAnimation> loadAll() {
        List<BlockAnimation> loaded = new ArrayList<>();
        File[] folders = animationsDir.listFiles(File::isDirectory);
        if (folders == null) {
            return loaded;
        }
        for (File folder : folders) {
            File metaFile = new File(folder, "meta.yml");
            if (!metaFile.exists()) {
                continue;
            }
            try {
                BlockAnimation animation = loadAnimation(folder, metaFile);
                if (animation != null) {
                    loaded.add(animation);
                }
            } catch (Exception ex) {
                plugin.getLogger().log(Level.SEVERE, "Failed to load animation from " + folder.getName(), ex);
            }
        }
        return loaded;
    }

    private BlockAnimation loadAnimation(File folder, File metaFile) throws IOException {
        YamlConfiguration meta = YamlConfiguration.loadConfiguration(metaFile);
        BlockAnimation animation = parseMetaYaml(meta, folder.getName(), null, false);
        if (animation == null) {
            return null;
        }

        int frameCount = meta.getInt("frame-count", 0);
        File framesDir = new File(folder, "frames");
        for (int i = 0; i < frameCount; i++) {
            File frameFile = new File(framesDir, "frame_" + i + ".uba");
            if (!frameFile.exists()) {
                continue;
            }
            AnimationFrame frame = readFrameFile(frameFile);
            animation.addFrame(frame);
        }
        File backupFile = new File(folder, "backup.uba");
        if (backupFile.exists()) {
            try {
                animation.setOriginalBlocksBackup(readFrameFile(backupFile));
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to load backup.uba for " + animation.getName(), ex);
            }
        }
        return animation;
    }

    private BlockAnimation parseMetaYaml(YamlConfiguration meta, String fallbackName,
                                         Location anchorOrigin, boolean validateOriginalWorld) throws IOException {
        String name = meta.getString("name", fallbackName);
        if (name == null || name.isBlank()) {
            name = fallbackName;
        }
        String savedWorld = meta.getString("region.world");
        int savedMinX = meta.getInt("region.minX");
        int savedMinY = meta.getInt("region.minY");
        int savedMinZ = meta.getInt("region.minZ");
        int savedMaxX = meta.getInt("region.maxX");
        int savedMaxY = meta.getInt("region.maxY");
        int savedMaxZ = meta.getInt("region.maxZ");

        BlockRegion region;
        if (anchorOrigin != null && anchorOrigin.getWorld() != null) {
            int width = Math.max(1, Math.abs(savedMaxX - savedMinX) + 1);
            int height = Math.max(1, Math.abs(savedMaxY - savedMinY) + 1);
            int length = Math.max(1, Math.abs(savedMaxZ - savedMinZ) + 1);
            int minX = anchorOrigin.getBlockX();
            int minY = anchorOrigin.getBlockY();
            int minZ = anchorOrigin.getBlockZ();
            region = new BlockRegion(
                    anchorOrigin.getWorld().getName(),
                    minX, minY, minZ,
                    minX + width - 1,
                    minY + height - 1,
                    minZ + length - 1
            );
        } else {
            if (savedWorld == null || savedWorld.isEmpty()) {
                return null;
            }
            if (validateOriginalWorld && Bukkit.getWorld(savedWorld) == null) {
                throw new IOException("World '" + savedWorld + "' does not exist on this server");
            }
            region = new BlockRegion(
                    savedWorld,
                    savedMinX, savedMinY, savedMinZ,
                    savedMaxX, savedMaxY, savedMaxZ
            );
        }

        BlockAnimation animation = new BlockAnimation(name, region);
        animation.setUpdateMode(BlockUpdateMode.fromString(meta.getString("settings.update-mode", "REAL")));
        animation.setIncludeAir(meta.getBoolean("settings.include-air", true));
        animation.setIncludeEntities(meta.getBoolean("settings.include-entities", false));
        animation.setFreezeEntities(meta.getBoolean("settings.freeze-entities", false));
        animation.setAutoPlay(meta.getBoolean("settings.auto-play", false));
        animation.setPlaybackMode(PlaybackMode.fromString(meta.getString("settings.playback-mode", "LOOP")));
        animation.setDefaultDelayTicks(meta.getInt("settings.default-delay-ticks", 10));
        animation.setStartDelayTicks(meta.getInt("settings.start-delay-ticks", 0));
        animation.setEndDelayTicks(meta.getInt("settings.end-delay-ticks", 0));
        animation.setCloseDelayTicks(meta.getInt("settings.close-delay-ticks", 0));
        animation.setLoopPauseTicks(meta.getInt("settings.loop-pause-ticks", 0));
        animation.setEndAction(BlockAnimation.EndAction.fromString(meta.getString("settings.end-action", "STAY")));
        animation.setCloseOnConditionLost(meta.getBoolean("settings.close-on-condition-lost", false));
        animation.setConditionLostDelayTicks(meta.getInt("settings.condition-lost-delay-ticks", 0));
        animation.setApplyPhysics(meta.getBoolean("settings.apply-physics", false));
        animation.setViewDistance(meta.getInt("settings.view-distance", 64));

        PlayCondition cond = animation.getPlayCondition();
        if (meta.contains("conditions.time")) {
            cond.setTimeCondition(PlayCondition.TimeCondition.fromString(meta.getString("conditions.time", "ANY")));
        } else if (meta.getBoolean("conditions.only-at-night", false)) {
            cond.setTimeCondition(PlayCondition.TimeCondition.NIGHT);
        }
        cond.setWeatherCondition(PlayCondition.WeatherCondition.fromString(meta.getString("conditions.weather", "ANY")));
        cond.setMoonPhase(meta.getInt("conditions.moon-phase", -1));
        cond.setPlayerDistance(meta.getDouble("conditions.player-distance", 0.0));
        cond.setMinPlayers(meta.getInt("conditions.min-players", 0));
        cond.setRequiredPermission(meta.getString("conditions.required-permission", ""));
        loadItemRule(meta, "conditions.items.held-or-worn", cond.getHeldOrWornRule(), meta.getString("conditions.required-item", ""));
        loadItemRule(meta, "conditions.items.inventory", cond.getInventoryRule(), meta.getString("conditions.inventory-item", ""));
        loadItemRule(meta, "conditions.items.hotbar", cond.getHotbarRule(), "");
        loadItemRule(meta, "conditions.items.main-hand", cond.getMainHandRule(), "");
        loadItemRule(meta, "conditions.items.off-hand", cond.getOffHandRule(), "");
        loadItemRule(meta, "conditions.items.armor", cond.getArmorRule(), "");
        cond.setRequiredGameMode(meta.getString("conditions.required-gamemode", ""));
        cond.setMinXpLevel(meta.getInt("conditions.min-xp-level", 0));
        cond.setRequiredPotionEffect(meta.getString("conditions.required-potion", ""));
        cond.setHealthMode(PlayCondition.StatComparison.fromString(meta.getString("conditions.health-mode", "ANY")));
        cond.setHealthValue(meta.getDouble("conditions.health-value", 10.0));
        cond.setHungerMode(PlayCondition.StatComparison.fromString(meta.getString("conditions.hunger-mode", "ANY")));
        cond.setHungerValue(meta.getInt("conditions.hunger-value", 10));
        cond.setRequireSneaking(meta.getBoolean("conditions.require-sneaking", false));
        cond.setRequireLooking(meta.getBoolean("conditions.require-looking", false));
        cond.setRequireSprinting(meta.getBoolean("conditions.require-sprinting", false));
        cond.setRequireRedstone(meta.getBoolean("conditions.require-redstone", false));
        cond.setInvert(meta.getBoolean("conditions.invert", false));

        // Load animation-level CommandActions
        ConfigurationSection cmdSec = meta.getConfigurationSection("commands");
        if (cmdSec != null) {
            List<String> keys = new ArrayList<>(cmdSec.getKeys(false));
            keys.sort((a, b) -> {
                try {
                    return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
                } catch (NumberFormatException ex) {
                    return a.compareTo(b);
                }
            });
            for (String k : keys) {
                ConfigurationSection entry = cmdSec.getConfigurationSection(k);
                if (entry == null) continue;
                String cmdText = entry.getString("command", "");
                if (cmdText.isBlank()) continue;
                CommandAction action = new CommandAction(
                        cmdText,
                        CommandAction.CommandTrigger.fromString(entry.getString("trigger", "ON_PLAY_START"), false),
                        CommandAction.ExecutorType.fromString(entry.getString("executor", "CONSOLE")),
                        CommandAction.TargetScope.fromString(entry.getString("target-scope", "MATCHING_CONDITION")),
                        entry.getInt("delay-ticks", 0),
                        entry.getDouble("radius", 0.0),
                        entry.getInt("chance", 100),
                        CommandAction.ExtraCondition.fromString(entry.getString("extra-condition", "NONE")),
                        entry.getString("extra-condition-value", ""),
                        entry.getBoolean("enabled", true)
                );
                animation.addCommand(action);
            }
        }
        return animation;
    }

    // --- Portable .ubapack Export & Import ---

    /**
     * Exports an animation (meta.yml + all binary UBA7 frames including blocks, entities, sounds, particles, and commands)
     * into a single portable .ubapack ZIP file inside plugins/UltimateBlockAnimation/exports/.
     */
    public File exportPack(BlockAnimation animation) throws IOException {
        if (!exportsDir.exists()) {
            exportsDir.mkdirs();
        }
        String safeBase = animation.getName().replaceAll("[^a-zA-Z0-9_-]", "_");
        if (safeBase.isEmpty()) {
            safeBase = "animation";
        }
        File outFile = new File(exportsDir, safeBase + PACK_EXTENSION);
        YamlConfiguration meta = buildMetaYaml(animation);
        meta.set("pack-format", 1);
        meta.set("plugin-version", plugin.getPluginMeta().getVersion());

        List<AnimationFrame> framesSnapshot = new ArrayList<>();
        for (AnimationFrame f : animation.getFrames()) {
            framesSnapshot.add(f.copy());
        }

        try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(outFile)))) {
            zos.putNextEntry(new ZipEntry("meta.yml"));
            byte[] metaBytes = meta.saveToString().getBytes(StandardCharsets.UTF_8);
            zos.write(metaBytes);
            zos.closeEntry();

            for (int i = 0; i < framesSnapshot.size(); i++) {
                ByteArrayOutputStream frameBuf = new ByteArrayOutputStream();
                writeFrameStream(frameBuf, framesSnapshot.get(i));
                zos.putNextEntry(new ZipEntry("frames/frame_" + i + ".uba"));
                zos.write(frameBuf.toByteArray());
                zos.closeEntry();
            }
        }
        return outFile;
    }

    /**
     * Lists all valid .ubapack files in imports/ (first) and exports/ (second).
     */
    public List<PackInfo> listAvailablePacks() {
        List<PackInfo> result = new ArrayList<>();
        scanPacksFolder(importsDir, "imports", result);
        scanPacksFolder(exportsDir, "exports", result);
        return result;
    }

    private void scanPacksFolder(File dir, String label, List<PackInfo> out) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return;
        }
        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(PACK_EXTENSION));
        if (files == null || files.length == 0) {
            return;
        }
        Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        for (File file : files) {
            PackInfo info = readPackInfo(file, label);
            if (info != null) {
                out.add(info);
            }
        }
    }

    private PackInfo readPackInfo(File file, String folderLabel) {
        try (ZipFile zip = new ZipFile(file, StandardCharsets.UTF_8)) {
            ZipEntry metaEntry = zip.getEntry("meta.yml");
            if (metaEntry == null) {
                return null;
            }
            YamlConfiguration meta;
            try (InputStream is = zip.getInputStream(metaEntry);
                 InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                meta = YamlConfiguration.loadConfiguration(reader);
            }
            String fallback = file.getName().substring(0, file.getName().length() - PACK_EXTENSION.length());
            String animName = meta.getString("name", fallback);
            int frameCount = meta.getInt("frame-count", 0);
            int width = Math.max(1, Math.abs(meta.getInt("region.maxX") - meta.getInt("region.minX")) + 1);
            int height = Math.max(1, Math.abs(meta.getInt("region.maxY") - meta.getInt("region.minY")) + 1);
            int length = Math.max(1, Math.abs(meta.getInt("region.maxZ") - meta.getInt("region.minZ")) + 1);
            return new PackInfo(file, animName, frameCount, width, height, length, file.length(), folderLabel);
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * Safely resolves a .ubapack file by name from imports/ (preferred) or exports/, blocking path traversal.
     */
    public File findPackFile(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return null;
        }
        if (rawName.contains("..") || rawName.contains("/") || rawName.contains("\\")) {
            return null;
        }
        String fileName = rawName.toLowerCase().endsWith(PACK_EXTENSION)
                ? rawName
                : (rawName + PACK_EXTENSION);

        File inImports = safeResolve(importsDir, fileName);
        if (inImports != null && inImports.isFile()) {
            return inImports;
        }
        File inExports = safeResolve(exportsDir, fileName);
        if (inExports != null && inExports.isFile()) {
            return inExports;
        }
        return null;
    }

    private File safeResolve(File baseDir, String fileName) {
        try {
            File candidate = new File(baseDir, fileName);
            String baseCanonical = baseDir.getCanonicalPath();
            String candCanonical = candidate.getCanonicalPath();
            if (!candCanonical.startsWith(baseCanonical + File.separator)) {
                return null;
            }
            return candidate;
        } catch (IOException ex) {
            return null;
        }
    }

    /**
     * Reads the stored animation name from a .ubapack file (or falls back to filename).
     */
    public String readPackName(File packFile) {
        PackInfo info = readPackInfo(packFile, "");
        if (info != null && info.animationName() != null && !info.animationName().isBlank()) {
            return info.animationName();
        }
        String n = packFile.getName();
        return n.toLowerCase().endsWith(PACK_EXTENSION)
                ? n.substring(0, n.length() - PACK_EXTENSION.length())
                : n;
    }

    /**
     * Imports a .ubapack ZIP bundle into a BlockAnimation, optionally renaming it and relocating its region
     * origin to anchorOrigin (or preserving original world/coords when anchorOrigin is null).
     */
    public BlockAnimation importPack(File packFile, String resolvedName, Location anchorOrigin) throws IOException {
        if (packFile == null || !packFile.isFile()) {
            throw new IOException("Pack file does not exist");
        }
        try (ZipFile zip = new ZipFile(packFile, StandardCharsets.UTF_8)) {
            ZipEntry metaEntry = zip.getEntry("meta.yml");
            if (metaEntry == null) {
                throw new IOException("Missing meta.yml in pack");
            }
            YamlConfiguration meta;
            try (InputStream is = zip.getInputStream(metaEntry);
                 InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                meta = YamlConfiguration.loadConfiguration(reader);
            }

            if (resolvedName != null && !resolvedName.isBlank()) {
                meta.set("name", resolvedName);
            }

            String fallback = packFile.getName().endsWith(PACK_EXTENSION)
                    ? packFile.getName().substring(0, packFile.getName().length() - PACK_EXTENSION.length())
                    : packFile.getName();

            BlockAnimation animation = parseMetaYaml(meta, fallback, anchorOrigin, anchorOrigin == null);
            if (animation == null) {
                throw new IOException("Invalid region or metadata in pack");
            }

            int frameCount = meta.getInt("frame-count", 0);
            if (frameCount < 0 || frameCount > 10000) {
                throw new IOException("Invalid frame count: " + frameCount);
            }

            for (int i = 0; i < frameCount; i++) {
                ZipEntry frameEntry = zip.getEntry("frames/frame_" + i + ".uba");
                if (frameEntry == null) {
                    continue;
                }
                try (InputStream fis = zip.getInputStream(frameEntry)) {
                    AnimationFrame frame = readFrameStream(fis, frameEntry.getName());
                    animation.addFrame(frame);
                }
            }
            return animation;
        }
    }

    // --- Standard Disk Persistence ---

    public CompletableFuture<Void> saveAnimationAsync(BlockAnimation animation) {
        YamlConfiguration meta = buildMetaYaml(animation);
        List<AnimationFrame> framesSnapshot = new ArrayList<>();
        for (AnimationFrame frame : animation.getFrames()) {
            framesSnapshot.add(frame.copy());
        }
        AnimationFrame backupSnapshot = animation.getOriginalBlocksBackup() != null
                ? animation.getOriginalBlocksBackup().copy() : null;
        String folderName = animation.getName().toLowerCase();

        return CompletableFuture.runAsync(() -> {
            try {
                writeAnimationToDisk(folderName, meta, framesSnapshot, backupSnapshot);
            } catch (IOException ex) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save animation " + animation.getName(), ex);
            }
        });
    }

    public void saveAllSync(Collection<BlockAnimation> animations) {
        for (BlockAnimation animation : animations) {
            try {
                writeAnimationToDisk(
                        animation.getName().toLowerCase(),
                        buildMetaYaml(animation),
                        new ArrayList<>(animation.getFrames()),
                        animation.getOriginalBlocksBackup()
                );
            } catch (IOException ex) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save animation " + animation.getName(), ex);
            }
        }
    }

    public CompletableFuture<Void> deleteAnimationAsync(String animationName) {
        File folder = new File(animationsDir, animationName.toLowerCase());
        return CompletableFuture.runAsync(() -> deleteDirectory(folder));
    }

    private void loadItemRule(YamlConfiguration meta, String path, PlayCondition.ItemSlotRule rule, String legacyFallback) {
        if (meta.contains(path + ".materials")) {
            rule.setMaterials(meta.getStringList(path + ".materials"));
            rule.setMatchAll(meta.getBoolean(path + ".match-all", false));
        } else if (legacyFallback != null && !legacyFallback.isEmpty()) {
            rule.setSingle(legacyFallback);
        }
    }

    private void saveItemRule(YamlConfiguration meta, String path, PlayCondition.ItemSlotRule rule) {
        meta.set(path + ".materials", new ArrayList<>(rule.getMaterials()));
        meta.set(path + ".match-all", rule.isMatchAll());
    }

    private YamlConfiguration buildMetaYaml(BlockAnimation animation) {
        YamlConfiguration meta = new YamlConfiguration();
        BlockRegion r = animation.getRegion();
        meta.set("name", animation.getName());
        meta.set("region.world", r.getWorldName());
        meta.set("region.minX", r.getMinX());
        meta.set("region.minY", r.getMinY());
        meta.set("region.minZ", r.getMinZ());
        meta.set("region.maxX", r.getMaxX());
        meta.set("region.maxY", r.getMaxY());
        meta.set("region.maxZ", r.getMaxZ());

        meta.set("settings.update-mode", animation.getUpdateMode().name());
        meta.set("settings.include-air", animation.isIncludeAir());
        meta.set("settings.include-entities", animation.isIncludeEntities());
        meta.set("settings.freeze-entities", animation.isFreezeEntities());
        meta.set("settings.auto-play", animation.isAutoPlay());
        meta.set("settings.playback-mode", animation.getPlaybackMode().name());
        meta.set("settings.default-delay-ticks", animation.getDefaultDelayTicks());
        meta.set("settings.start-delay-ticks", animation.getStartDelayTicks());
        meta.set("settings.end-delay-ticks", animation.getEndDelayTicks());
        meta.set("settings.close-delay-ticks", animation.getCloseDelayTicks());
        meta.set("settings.loop-pause-ticks", animation.getLoopPauseTicks());
        meta.set("settings.end-action", animation.getEndAction().name());
        meta.set("settings.close-on-condition-lost", animation.isCloseOnConditionLost());
        meta.set("settings.condition-lost-delay-ticks", animation.getConditionLostDelayTicks());
        meta.set("settings.apply-physics", animation.isApplyPhysics());
        meta.set("settings.view-distance", animation.getViewDistance());

        PlayCondition cond = animation.getPlayCondition();
        meta.set("conditions.time", cond.getTimeCondition().name());
        meta.set("conditions.weather", cond.getWeatherCondition().name());
        meta.set("conditions.moon-phase", cond.getMoonPhase());
        meta.set("conditions.player-distance", cond.getPlayerDistance());
        meta.set("conditions.min-players", cond.getMinPlayers());
        meta.set("conditions.required-permission", cond.getRequiredPermission());
        saveItemRule(meta, "conditions.items.held-or-worn", cond.getHeldOrWornRule());
        saveItemRule(meta, "conditions.items.inventory", cond.getInventoryRule());
        saveItemRule(meta, "conditions.items.hotbar", cond.getHotbarRule());
        saveItemRule(meta, "conditions.items.main-hand", cond.getMainHandRule());
        saveItemRule(meta, "conditions.items.off-hand", cond.getOffHandRule());
        saveItemRule(meta, "conditions.items.armor", cond.getArmorRule());
        meta.set("conditions.required-gamemode", cond.getRequiredGameMode());
        meta.set("conditions.min-xp-level", cond.getMinXpLevel());
        meta.set("conditions.required-potion", cond.getRequiredPotionEffect());
        meta.set("conditions.health-mode", cond.getHealthMode().name());
        meta.set("conditions.health-value", cond.getHealthValue());
        meta.set("conditions.hunger-mode", cond.getHungerMode().name());
        meta.set("conditions.hunger-value", cond.getHungerValue());
        meta.set("conditions.require-sneaking", cond.isRequireSneaking());
        meta.set("conditions.require-looking", cond.isRequireLooking());
        meta.set("conditions.require-sprinting", cond.isRequireSprinting());
        meta.set("conditions.require-redstone", cond.isRequireRedstone());
        meta.set("conditions.invert", cond.isInvert());

        List<CommandAction> animCommands = animation.getCommands();
        for (int i = 0; i < animCommands.size(); i++) {
            CommandAction action = animCommands.get(i);
            String base = "commands." + i;
            meta.set(base + ".command", action.getCommand());
            meta.set(base + ".trigger", action.getTrigger().name());
            meta.set(base + ".executor", action.getExecutor().name());
            meta.set(base + ".target-scope", action.getTargetScope().name());
            meta.set(base + ".delay-ticks", action.getDelayTicks());
            meta.set(base + ".radius", action.getRadius());
            meta.set(base + ".chance", action.getChance());
            meta.set(base + ".extra-condition", action.getExtraCondition().name());
            meta.set(base + ".extra-condition-value", action.getExtraConditionValue());
            meta.set(base + ".enabled", action.isEnabled());
        }

        meta.set("frame-count", animation.getFrameCount());
        return meta;
    }

    private synchronized void writeAnimationToDisk(String folderName, YamlConfiguration meta, List<AnimationFrame> frames, AnimationFrame backup) throws IOException {
        File folder = new File(animationsDir, folderName);
        File framesDir = new File(folder, "frames");
        if (!framesDir.exists()) {
            framesDir.mkdirs();
        }
        meta.save(new File(folder, "meta.yml"));
        if (backup != null) {
            writeFrameFile(new File(folder, "backup.uba"), backup);
        }

        for (int i = 0; i < frames.size(); i++) {
            File frameFile = new File(framesDir, "frame_" + i + ".uba");
            writeFrameFile(frameFile, frames.get(i));
        }

        File[] existing = framesDir.listFiles();
        if (existing != null) {
            for (File file : existing) {
                String fname = file.getName();
                if (fname.startsWith("frame_") && fname.endsWith(".uba")) {
                    try {
                        int idx = Integer.parseInt(fname.substring(6, fname.length() - 4));
                        if (idx >= frames.size()) {
                            file.delete();
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
    }

    private void writeFrameFile(File file, AnimationFrame frame) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            writeFrameStream(fos, frame);
        }
    }

    private void writeFrameStream(OutputStream rawOut, AnimationFrame frame) throws IOException {
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new GZIPOutputStream(rawOut)))) {
            out.writeInt(MAGIC_V9);
            out.writeInt(frame.getWidth());
            out.writeInt(frame.getHeight());
            out.writeInt(frame.getLength());
            out.writeInt(frame.getDelayTicks());

            List<String> palette = frame.getPaletteStrings();
            out.writeInt(palette.size());
            for (String entry : palette) {
                out.writeUTF(entry);
            }

            int[] indices = frame.getBlockIndices();
            out.writeInt(indices.length);
            for (int idx : indices) {
                out.writeInt(idx);
            }

            List<FrameEntitySnapshot> entities = frame.getEntities();
            out.writeInt(entities.size());
            for (FrameEntitySnapshot entity : entities) {
                out.writeDouble(entity.getRelX());
                out.writeDouble(entity.getRelY());
                out.writeDouble(entity.getRelZ());
                out.writeFloat(entity.getYaw());
                out.writeFloat(entity.getPitch());
                writeLongString(out, entity.getNbtData());
            }

            // V2 condition fields
            out.writeUTF(frame.getConditionAction().name());
            out.writeUTF(frame.getConditionType().name());
            out.writeUTF(frame.getConditionValue());
            out.writeInt(frame.getJumpTargetFrame());

            // V3 + V4 sound fields
            FrameSound snd = frame.getSound();
            out.writeBoolean(snd.isEnabled());
            out.writeUTF(snd.getSoundKey());
            out.writeFloat(snd.getVolume());
            out.writeFloat(snd.getPitch());
            out.writeDouble(snd.getDistance());
            out.writeUTF(snd.getCategory().name());
            out.writeFloat(snd.getPitchVariance());
            out.writeInt(snd.getDelayTicks());
            out.writeBoolean(snd.isPlayAtPlayer());

            // V5 per-frame CommandActions
            List<CommandAction> frameCmds = frame.getCommands();
            out.writeInt(frameCmds.size());
            for (CommandAction action : frameCmds) {
                writeLongString(out, action.getCommand());
                out.writeUTF(action.getTrigger().name());
                out.writeUTF(action.getExecutor().name());
                out.writeUTF(action.getTargetScope().name());
                out.writeInt(action.getDelayTicks());
                out.writeDouble(action.getRadius());
                out.writeInt(action.getChance());
                out.writeUTF(action.getExtraCondition().name());
                writeLongString(out, action.getExtraConditionValue());
                out.writeBoolean(action.isEnabled());
            }

            // V6 + V7 per-frame FrameParticles
            List<FrameParticle> particles = frame.getParticles();
            out.writeInt(particles.size());
            for (FrameParticle fp : particles) {
                out.writeUTF(fp.getParticleKey());
                out.writeUTF(fp.getPattern().name());
                out.writeDouble(fp.getRelX());
                out.writeDouble(fp.getRelY());
                out.writeDouble(fp.getRelZ());
                out.writeInt(fp.getCount());
                out.writeDouble(fp.getRadius());
                out.writeDouble(fp.getSpeed());
                out.writeDouble(fp.getOffsetX());
                out.writeDouble(fp.getOffsetY());
                out.writeDouble(fp.getOffsetZ());
                out.writeInt(fp.getDelayTicks());
                out.writeInt(fp.getDurationTicks());
                out.writeUTF(fp.getColorHex());
                out.writeFloat(fp.getDustSize());
                out.writeBoolean(fp.isEnabled());
                out.writeFloat(fp.getRotX());
                out.writeFloat(fp.getRotY());
                out.writeFloat(fp.getRotZ());
                out.writeDouble(fp.getExtendX());
                out.writeDouble(fp.getExtendY());
                out.writeDouble(fp.getExtendZ());
            }
        }
    }

    private AnimationFrame readFrameFile(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            return readFrameStream(fis, file.getName());
        }
    }

    private AnimationFrame readFrameStream(InputStream rawIn, String label) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new GZIPInputStream(rawIn)))) {
            int magic = in.readInt();
            if (magic != MAGIC_V1 && magic != MAGIC_V2 && magic != MAGIC_V3
                    && magic != MAGIC_V4 && magic != MAGIC_V5 && magic != MAGIC_V6 && magic != MAGIC_V7 && magic != MAGIC_V8 && magic != MAGIC_V9) {
                throw new IOException("Invalid UBA frame file header: " + label);
            }
            int width = in.readInt();
            int height = in.readInt();
            int length = in.readInt();
            int delayTicks = in.readInt();

            int paletteSize = in.readInt();
            List<String> palette = new ArrayList<>(paletteSize);
            for (int i = 0; i < paletteSize; i++) {
                palette.add(in.readUTF());
            }

            int blockCount = in.readInt();
            int[] indices = new int[blockCount];
            for (int i = 0; i < blockCount; i++) {
                indices[i] = in.readInt();
            }

            int entityCount = in.readInt();
            List<FrameEntitySnapshot> entities = new ArrayList<>(entityCount);
            for (int i = 0; i < entityCount; i++) {
                double rx = in.readDouble();
                double ry = in.readDouble();
                double rz = in.readDouble();
                float yaw = in.readFloat();
                float pitch = in.readFloat();
                String nbt = readLongString(in);
                entities.add(new FrameEntitySnapshot(rx, ry, rz, yaw, pitch, nbt));
            }

            AnimationFrame frame = new AnimationFrame(width, height, length, palette, indices, entities, delayTicks);
            if (magic >= MAGIC_V2) {
                frame.setConditionAction(FrameConditionAction.fromString(in.readUTF()));
                frame.setConditionType(FrameConditionType.fromString(in.readUTF()));
                frame.setConditionValue(in.readUTF());
                frame.setJumpTargetFrame(in.readInt());
            }
            if (magic >= MAGIC_V3) {
                boolean sndEnabled = in.readBoolean();
                String sndKey = in.readUTF();
                float sndVol = in.readFloat();
                float sndPitch = in.readFloat();
                double sndDist = in.readDouble();
                if (magic >= MAGIC_V4) {
                    SoundCategory cat = FrameSound.parseCategory(in.readUTF());
                    float variance = in.readFloat();
                    int sndDelay = in.readInt();
                    boolean atPlayer = in.readBoolean();
                    frame.setSound(new FrameSound(sndEnabled, sndKey, sndVol, sndPitch, sndDist,
                            cat, variance, sndDelay, atPlayer));
                } else {
                    frame.setSound(new FrameSound(sndEnabled, sndKey, sndVol, sndPitch, sndDist));
                }
            }
            if (magic >= MAGIC_V5) {
                int cmdCount = in.readInt();
                for (int i = 0; i < cmdCount; i++) {
                    String cmdText = readLongString(in);
                    CommandAction.CommandTrigger trigger = CommandAction.CommandTrigger.fromString(in.readUTF(), true);
                    CommandAction.ExecutorType executor = CommandAction.ExecutorType.fromString(in.readUTF());
                    CommandAction.TargetScope scope = CommandAction.TargetScope.fromString(in.readUTF());
                    int cmdDelay = in.readInt();
                    double radius = in.readDouble();
                    int chance = in.readInt();
                    CommandAction.ExtraCondition extra = CommandAction.ExtraCondition.fromString(in.readUTF());
                    String extraVal = readLongString(in);
                    boolean enabled = in.readBoolean();
                    frame.addCommand(new CommandAction(cmdText, trigger, executor, scope,
                            cmdDelay, radius, chance, extra, extraVal, enabled));
                }
            }
            if (magic >= MAGIC_V6) {
                int pCount = in.readInt();
                for (int i = 0; i < pCount; i++) {
                    String pKey = in.readUTF();
                    FrameParticle.ParticlePattern pat = FrameParticle.ParticlePattern.fromString(in.readUTF());
                    double rx = in.readDouble();
                    double ry = in.readDouble();
                    double rz = in.readDouble();
                    int count = in.readInt();
                    double radius = in.readDouble();
                    double speed = in.readDouble();
                    double ox = in.readDouble();
                    double oy = in.readDouble();
                    double oz = in.readDouble();
                    int pDelay = in.readInt();
                    int pDur = magic >= MAGIC_V7 ? in.readInt() : -1;
                    String hex = in.readUTF();
                    float dustSize = in.readFloat();
                    boolean enabled = in.readBoolean();
                    FrameParticle loadedParticle = new FrameParticle(pKey, pat, rx, ry, rz,
                            count, radius, speed, ox, oy, oz, pDelay, pDur, hex, dustSize, enabled);
                    if (magic >= MAGIC_V8) {
                        loadedParticle.setRotX(in.readFloat());
                        loadedParticle.setRotY(in.readFloat());
                        loadedParticle.setRotZ(in.readFloat());
                    }
                    if (magic >= MAGIC_V9) {
                        loadedParticle.setExtendX(in.readDouble());
                        loadedParticle.setExtendY(in.readDouble());
                        loadedParticle.setExtendZ(in.readDouble());
                    }
                    frame.addParticle(loadedParticle);
                }
            }
            return frame;
        }
    }

    private void writeLongString(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private String readLongString(DataInputStream in) throws IOException {
        int len = in.readInt();
        byte[] bytes = new byte[len];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private void deleteDirectory(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    deleteDirectory(f);
                } else {
                    f.delete();
                }
            }
        }
        dir.delete();
    }
}
