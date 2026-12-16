package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.FrameEntitySnapshot;
import com.kingleo.ultimateblockanimation.storage.AnimationStorage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.EnderSignal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntitySnapshot;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Item;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Mob;
import org.bukkit.entity.OminousItemSpawner;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Manages animation registrations, player wand selections, frame capture, air/entity options, and diff-based placement.
 */
public final class AnimationManager {

    private static final Pattern VALID_NAME = Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");
    private static final Vector ZERO_VELOCITY = new Vector(0, 0, 0);

    private final UltimateBlockAnimation plugin;
    private final AnimationStorage storage;
    private static final String NO_COLLIDE_TEAM = "uba_nocollide";
    private final NamespacedKey entityTagKey;
    private final NamespacedKey entityCollisionKey;

    private final Map<String, BlockAnimation> animations = new LinkedHashMap<>();
    private final Map<String, List<TrackedEntity>> activeEntities = new HashMap<>();
    private final Map<UUID, Selection> selections = new HashMap<>();

    public AnimationManager(UltimateBlockAnimation plugin, AnimationStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.entityTagKey = new NamespacedKey(plugin, "uba_entity_owner");
        this.entityCollisionKey = new NamespacedKey(plugin, "uba_collision");
    }

    public void loadAll() {
        animations.clear();
        for (BlockAnimation anim : storage.loadAll()) {
            animations.put(anim.getName().toLowerCase(), anim);
        }
        plugin.getLogger().info("Loaded " + animations.size() + " block animation(s).");
    }

    public boolean isValidName(String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public boolean exists(String name) {
        return name != null && animations.containsKey(name.toLowerCase());
    }

    public BlockAnimation getAnimation(String name) {
        if (name == null) {
            return null;
        }
        return animations.get(name.toLowerCase());
    }

    public Collection<BlockAnimation> getAllAnimations() {
        return Collections.unmodifiableCollection(animations.values());
    }

    public List<String> getAnimationNames() {
        List<String> names = new ArrayList<>(animations.size());
        for (BlockAnimation anim : animations.values()) {
            names.add(anim.getName());
        }
        return names;
    }

    public BlockAnimation createAnimation(String name, BlockRegion region) {
        BlockAnimation animation = new BlockAnimation(name, region);
        animation.setDefaultDelayTicks(plugin.getConfig().getInt("settings.default-frame-delay-ticks", 10));
        animation.setViewDistance(plugin.getConfig().getInt("settings.default-view-distance", 64));
        animations.put(name.toLowerCase(), animation);
        save(animation);
        return animation;
    }

    public boolean deleteAnimation(String name) {
        BlockAnimation removed = animations.remove(name.toLowerCase());
        if (removed == null) {
            return false;
        }
        plugin.getEditorManager().exitEditorForAnimation(removed.getName());
        plugin.getPlaybackManager().stop(removed.getName());
        plugin.getCommandExecutionManager().cancelPending(removed.getName());
        clearSpawnedEntities(removed);
        if (removed.getOriginalBlocksBackup() != null) {
            restoreBackupBlocks(removed.getRegion(), removed.getOriginalBlocksBackup());
        }
        storage.deleteAnimationAsync(removed.getName());
        return true;
    }

    public void save(BlockAnimation animation) {
        storage.saveAnimationAsync(animation);
    }

    public void saveAllSync() {
        storage.saveAllSync(animations.values());
    }

    // --- Portable .ubapack Export & Import ---

    public File exportAnimation(BlockAnimation animation) throws IOException {
        return storage.exportPack(animation);
    }

    public List<AnimationStorage.PackInfo> listAvailablePacks() {
        return storage.listAvailablePacks();
    }

    public File findPackFile(String rawName) {
        return storage.findPackFile(rawName);
    }

    // --- Reusable Animation Presets ---

    public File saveAsPreset(BlockAnimation animation, String presetName) throws IOException {
        return storage.saveAnimationPreset(animation, presetName);
    }

    public List<AnimationStorage.PackInfo> listAnimationPresets() {
        return storage.listAnimationPresets();
    }

    public boolean deleteAnimationPreset(File presetFile) {
        return storage.deleteAnimationPreset(presetFile);
    }

    /**
     * Loads a .ubapack (from presets/ or imports/exports/) for interactive placement preview
     * WITHOUT registering or saving it yet until the player confirms placement.
     */
    public BlockAnimation loadPackForPlacement(File packFile, String customName, Location anchorOrigin) throws IOException {
        String desired = (customName != null && !customName.isBlank())
                ? customName.trim()
                : storage.readPackName(packFile);
        String sanitized = desired.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (sanitized.isEmpty()) sanitized = "placed_anim";
        if (sanitized.length() > 32) sanitized = sanitized.substring(0, 32);
        String finalName = deduplicateName(sanitized);
        return storage.importPack(packFile, finalName, anchorOrigin);
    }

    /**
     * Registers and saves an already-built BlockAnimation (used when confirming interactive placement).
     */
    public BlockAnimation registerPlacedAnimation(BlockAnimation placed, String desiredName) {
        String base = (desiredName != null && !desiredName.isBlank()) ? desiredName.trim() : placed.getName();
        String sanitized = base.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (sanitized.isEmpty()) sanitized = "placed_anim";
        if (sanitized.length() > 32) sanitized = sanitized.substring(0, 32);
        String finalName = deduplicateName(sanitized);
        placed.setName(finalName);

        // Capture original world blocks before placing Frame #1 so deleting restores the terrain cleanly
        AnimationFrame backup = captureRegionBlocks(placed.getRegion());
        if (backup != null) {
            placed.setOriginalBlocksBackup(backup);
        }

        animations.put(placed.getName().toLowerCase(), placed);
        storage.saveAnimationAsync(placed);
        if (placed.getFrameCount() > 0 && placed.getUpdateMode() == com.kingleo.ultimateblockanimation.model.BlockUpdateMode.REAL) {
            applyFrameReal(placed, placed.getFrame(0), null);
        }
        return placed;
    }

    /**
     * Captures a pure block snapshot of the given region (including air, no entities)
     * so placed presets/imports can restore original terrain when deleted.
     */
    public AnimationFrame captureRegionBlocks(BlockRegion region) {
        if (region == null) return null;
        World world = region.getWorld();
        if (world == null) return null;

        int width = region.getWidth();
        int height = region.getHeight();
        int length = region.getLength();
        int volume = width * height * length;
        int[] indices = new int[volume];
        Map<String, Integer> paletteMap = new LinkedHashMap<>();
        List<String> paletteList = new ArrayList<>();

        int cursor = 0;
        for (int ry = 0; ry < height; ry++) {
            int wy = region.getMinY() + ry;
            for (int rz = 0; rz < length; rz++) {
                int wz = region.getMinZ() + rz;
                for (int rx = 0; rx < width; rx++) {
                    String dataStr = world.getBlockAt(region.getMinX() + rx, wy, wz).getBlockData().getAsString();
                    Integer pIdx = paletteMap.get(dataStr);
                    if (pIdx == null) {
                        pIdx = paletteList.size();
                        paletteMap.put(dataStr, pIdx);
                        paletteList.add(dataStr);
                    }
                    indices[cursor++] = pIdx;
                }
            }
        }
        return new AnimationFrame(width, height, length, paletteList, indices, Collections.emptyList(), 0);
    }

    /**
     * Restores original pre-placement blocks across the region (including air, without physics).
     */
    public void restoreBackupBlocks(BlockRegion region, AnimationFrame backup) {
        if (region == null || backup == null) return;
        World world = region.getWorld();
        if (world == null) return;

        int width = Math.min(region.getWidth(), backup.getWidth());
        int height = Math.min(region.getHeight(), backup.getHeight());
        int length = Math.min(region.getLength(), backup.getLength());

        for (int ry = 0; ry < height; ry++) {
            int wy = region.getMinY() + ry;
            for (int rz = 0; rz < length; rz++) {
                int wz = region.getMinZ() + rz;
                for (int rx = 0; rx < width; rx++) {
                    int frameIdx = (ry * backup.getLength() + rz) * backup.getWidth() + rx;
                    Block block = world.getBlockAt(region.getMinX() + rx, wy, wz);
                    BlockData origData = backup.getBlockDataAt(frameIdx);
                    if (!block.getBlockData().equals(origData)) {
                        block.setBlockData(origData, false);
                    }
                }
            }
        }
    }

    public BlockAnimation importAnimation(File packFile, String customName, Location anchorOrigin) throws IOException {
        String desired = (customName != null && !customName.isBlank())
                ? customName.trim()
                : storage.readPackName(packFile);
        String sanitized = desired.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (sanitized.isEmpty()) {
            sanitized = "imported_anim";
        }
        if (sanitized.length() > 32) {
            sanitized = sanitized.substring(0, 32);
        }
        String finalName = deduplicateName(sanitized);
        BlockAnimation imported = storage.importPack(packFile, finalName, anchorOrigin);
        if (imported == null) {
            return null;
        }
        animations.put(imported.getName().toLowerCase(), imported);
        save(imported);
        return imported;
    }

    private String deduplicateName(String baseName) {
        if (!exists(baseName)) {
            return baseName;
        }
        for (int i = 1; i < 1000; i++) {
            String suffix = "_" + i;
            String trimmed = baseName.length() + suffix.length() > 32
                    ? baseName.substring(0, 32 - suffix.length())
                    : baseName;
            String candidate = trimmed + suffix;
            if (!exists(candidate)) {
                return candidate;
            }
        }
        return baseName.substring(0, Math.min(20, baseName.length())) + "_" + (System.currentTimeMillis() % 100000);
    }

    // --- Selection Management ---

    public Selection getSelection(UUID uuid) {
        return selections.computeIfAbsent(uuid, k -> new Selection());
    }

    public void setPos1(UUID uuid, Location loc) {
        getSelection(uuid).pos1 = loc.getBlock().getLocation();
    }

    public void setPos2(UUID uuid, Location loc) {
        getSelection(uuid).pos2 = loc.getBlock().getLocation();
    }

    public void clearSelection(UUID uuid) {
        selections.remove(uuid);
    }

    public boolean hasSelection(UUID uuid) {
        Selection sel = selections.get(uuid);
        return sel != null && (sel.pos1 != null || sel.pos2 != null);
    }

    // --- Entity Filtering, Protection & Freeze ---

    /**
     * Excludes players, projectiles (arrows/fireballs/tridents), dropped items, XP orbs, and transient effects
     * so projectiles never freeze in mid-air or get captured into frames.
     */
    public boolean isCapturableOrFreezableEntity(Entity entity) {
        return !(entity instanceof Player)
                && !(entity instanceof Projectile)
                && !(entity instanceof Item)
                && !(entity instanceof FallingBlock)
                && !(entity instanceof TNTPrimed)
                && !(entity instanceof Firework)
                && !(entity instanceof EnderSignal)
                && !(entity instanceof EvokerFangs)
                && !(entity instanceof OminousItemSpawner)
                && !(entity instanceof Marker)
                && !(entity instanceof ExperienceOrb)
                && !(entity instanceof LightningStrike)
                && !(entity instanceof AreaEffectCloud);
    }

    /**
     * Returns true if this entity is owned by an animation or resides inside an animation region with Freeze Entities enabled.
     */
    public boolean isProtectedAnimationEntity(Entity entity) {
        if (!isCapturableOrFreezableEntity(entity)) {
            return false;
        }
        if (entity.getPersistentDataContainer().has(entityTagKey, PersistentDataType.STRING)) {
            return true;
        }
        World world = entity.getWorld();
        Vector pos = entity.getLocation().toVector();
        for (BlockAnimation anim : animations.values()) {
            if (!anim.isIncludeEntities() || !anim.isFreezeEntities()) {
                continue;
            }
            BlockRegion r = anim.getRegion();
            if (r.getWorldName().equals(world.getName()) && r.toBoundingBox().expand(0.5).contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Disables AI, awareness, gravity, collision, and movement for capturable entities inside the animation's region.
     */
    public void freezeEntitiesInRegion(BlockAnimation animation) {
        if (!animation.isIncludeEntities() || !animation.isFreezeEntities()) {
            return;
        }
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null || !region.areChunksLoaded()) {
            return;
        }
        for (Entity entity : world.getNearbyEntities(region.toBoundingBox())) {
            if (!isCapturableOrFreezableEntity(entity)) {
                continue;
            }
            applyEntityFreeze(entity);
        }
    }

    public void applyEntityFreeze(Entity entity) {
        entity.setGravity(false);
        entity.setVelocity(ZERO_VELOCITY);
        if (entity instanceof LivingEntity living) {
            living.setAI(false);
        }
        if (entity instanceof Mob mob) {
            mob.setAware(false);
            mob.setTarget(null);
        }
        applyStoredCollisionState(entity, true);
    }

    /**
     * Returns the true effective collision state for an entity (checks persisted PDC tag first).
     */
    public boolean isEntityCollidable(Entity entity) {
        if (entity == null) return true;
        Byte stored = entity.getPersistentDataContainer().get(entityCollisionKey, PersistentDataType.BYTE);
        if (stored != null) {
            return stored != 0;
        }
        return !(entity instanceof LivingEntity living) || living.isCollidable();
    }

    /**
     * Persists the entity's collision preference in PDC (so EntitySnapshot saves it across frames)
     * and applies both server-side setCollidable() AND the client-side scoreboard team COLLISION_RULE=NEVER.
     */
    public void setEntityCollidable(Entity entity, boolean collidable) {
        if (entity == null) return;
        entity.getPersistentDataContainer().set(entityCollisionKey, PersistentDataType.BYTE, (byte) (collidable ? 1 : 0));
        applyCollisionRuleNow(entity, collidable);
    }

    /**
     * Re-applies persisted PDC collision state (or defaultFreeze fallback when unset) to a live/spawned entity.
     */
    public void applyStoredCollisionState(Entity entity, boolean defaultFreeze) {
        if (entity == null) return;
        Byte stored = entity.getPersistentDataContainer().get(entityCollisionKey, PersistentDataType.BYTE);
        boolean collidable = (stored != null) ? (stored != 0) : !defaultFreeze;
        applyCollisionRuleNow(entity, collidable);
    }

    private void applyCollisionRuleNow(Entity entity, boolean collidable) {
        if (entity instanceof LivingEntity living) {
            living.setCollidable(collidable);
        }
        String entry = entity.getUniqueId().toString();
        if (!collidable) {
            for (Scoreboard board : collectActiveScoreboards()) {
                Team team = getOrCreateNoCollideTeam(board);
                if (team != null && !team.hasEntry(entry)) {
                    team.addEntry(entry);
                }
            }
        } else {
            untrackEntityCollision(entity.getUniqueId());
        }
    }

    public void untrackEntityCollision(UUID entityUuid) {
        if (entityUuid == null) return;
        String entry = entityUuid.toString();
        for (Scoreboard board : collectActiveScoreboards()) {
            Team team = board.getTeam(NO_COLLIDE_TEAM);
            if (team != null && team.hasEntry(entry)) {
                team.removeEntry(entry);
            }
        }
    }

    private Set<Scoreboard> collectActiveScoreboards() {
        Set<Scoreboard> boards = new HashSet<>();
        ScoreboardManager mgr = Bukkit.getScoreboardManager();
        if (mgr != null) {
            boards.add(mgr.getMainScoreboard());
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            Scoreboard pb = player.getScoreboard();
            if (pb != null) {
                boards.add(pb);
            }
        }
        return boards;
    }

    private Team getOrCreateNoCollideTeam(Scoreboard board) {
        if (board == null) return null;
        Team team = board.getTeam(NO_COLLIDE_TEAM);
        if (team == null) {
            team = board.registerNewTeam(NO_COLLIDE_TEAM);
        }
        team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        return team;
    }

    // --- Frame Capture & Placement ---

    public AnimationFrame captureFrame(BlockAnimation animation, int delayTicks) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null) {
            return null;
        }

        if (animation.isIncludeEntities() && animation.isFreezeEntities()) {
            freezeEntitiesInRegion(animation);
        }

        int width = region.getWidth();
        int height = region.getHeight();
        int length = region.getLength();
        int volume = region.getVolume();

        Map<String, Integer> paletteMap = new HashMap<>();
        List<String> paletteList = new ArrayList<>();
        int[] indices = new int[volume];

        int idx = 0;
        for (int y = region.getMinY(); y <= region.getMaxY(); y++) {
            for (int z = region.getMinZ(); z <= region.getMaxZ(); z++) {
                for (int x = region.getMinX(); x <= region.getMaxX(); x++) {
                    String dataStr = world.getBlockAt(x, y, z).getBlockData().getAsString();
                    Integer paletteIdx = paletteMap.get(dataStr);
                    if (paletteIdx == null) {
                        paletteIdx = paletteList.size();
                        paletteMap.put(dataStr, paletteIdx);
                        paletteList.add(dataStr);
                    }
                    indices[idx++] = paletteIdx;
                }
            }
        }

        List<FrameEntitySnapshot> capturedEntities = new ArrayList<>();
        if (animation.isIncludeEntities()) {
            Collection<Entity> nearby = world.getNearbyEntities(region.toBoundingBox());
            for (Entity entity : nearby) {
                if (!isCapturableOrFreezableEntity(entity)) {
                    continue;
                }
                try {
                    entity.getPersistentDataContainer().set(entityTagKey, PersistentDataType.STRING, animation.getName().toLowerCase());
                    EntitySnapshot snapshot = entity.createSnapshot();
                    if (snapshot == null) {
                        continue;
                    }
                    Location loc = entity.getLocation();
                    capturedEntities.add(new FrameEntitySnapshot(
                            loc.getX() - region.getMinX(),
                            loc.getY() - region.getMinY(),
                            loc.getZ() - region.getMinZ(),
                            loc.getYaw(),
                            loc.getPitch(),
                            snapshot.getAsString()
                    ));
                } catch (Exception ignored) {
                }
            }
        }

        return new AnimationFrame(width, height, length, paletteList, indices, capturedEntities, delayTicks);
    }

    public void applyFrameReal(BlockAnimation animation, AnimationFrame targetFrame, AnimationFrame previousFrame) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null || !region.areChunksLoaded()) {
            return;
        }

        boolean includeAir = animation.isIncludeAir();
        boolean useDiff = previousFrame != null
                && previousFrame.getWidth() == targetFrame.getWidth()
                && previousFrame.getHeight() == targetFrame.getHeight()
                && previousFrame.getLength() == targetFrame.getLength();

        boolean applyPhysics = animation.isApplyPhysics();
        int width = Math.min(region.getWidth(), targetFrame.getWidth());
        int height = Math.min(region.getHeight(), targetFrame.getHeight());
        int length = Math.min(region.getLength(), targetFrame.getLength());

        for (int ry = 0; ry < height; ry++) {
            int wy = region.getMinY() + ry;
            for (int rz = 0; rz < length; rz++) {
                int wz = region.getMinZ() + rz;
                for (int rx = 0; rx < width; rx++) {
                    int frameIdx = (ry * targetFrame.getLength() + rz) * targetFrame.getWidth() + rx;
                    if (!includeAir && targetFrame.isAirAt(frameIdx)) {
                        continue;
                    }
                    if (useDiff && targetFrame.getBlockDataStringAt(frameIdx).equals(previousFrame.getBlockDataStringAt(frameIdx))) {
                        continue;
                    }
                    Block block = world.getBlockAt(region.getMinX() + rx, wy, wz);
                    BlockData newData = targetFrame.getBlockDataAt(frameIdx);
                    if (!block.getBlockData().equals(newData)) {
                        block.setBlockData(newData, applyPhysics);
                    }
                }
            }
        }

        if (animation.isIncludeEntities()) {
            syncFrameEntities(animation, targetFrame);
        }
    }

    public void applyFrameClientSide(BlockAnimation animation,
                                     AnimationFrame targetFrame,
                                     AnimationFrame previousFrame,
                                     Set<UUID> trackedViewers) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null || !region.areChunksLoaded()) {
            return;
        }
        Location center = region.getCenter();
        if (center == null) {
            return;
        }

        double maxDist = animation.getPlayCondition().getPlayerDistance() > 0.0
                ? Math.min(animation.getViewDistance(), animation.getPlayCondition().getPlayerDistance())
                : animation.getViewDistance();
        double maxDistSq = maxDist * maxDist;

        Set<UUID> currentViewers = new HashSet<>();
        List<Player> newViewers = new ArrayList<>();
        List<Player> existingViewers = new ArrayList<>();

        for (Player player : world.getPlayers()) {
            if (region.distanceSquaredTo(player.getLocation()) <= maxDistSq
                    && animation.getPlayCondition().matchesPlayer(player, center)) {
                currentViewers.add(player.getUniqueId());
                if (trackedViewers.contains(player.getUniqueId())) {
                    existingViewers.add(player);
                } else {
                    newViewers.add(player);
                }
            }
        }

        for (UUID oldId : new HashSet<>(trackedViewers)) {
            if (!currentViewers.contains(oldId)) {
                Player left = Bukkit.getPlayer(oldId);
                if (left != null && left.isOnline() && left.getWorld().equals(world)) {
                    sendRealBlocksToPlayer(region, left);
                }
            }
        }
        trackedViewers.clear();
        trackedViewers.addAll(currentViewers);

        if (newViewers.isEmpty() && existingViewers.isEmpty()) {
            return;
        }

        boolean includeAir = animation.isIncludeAir();
        boolean useDiff = previousFrame != null
                && previousFrame.getWidth() == targetFrame.getWidth()
                && previousFrame.getHeight() == targetFrame.getHeight()
                && previousFrame.getLength() == targetFrame.getLength();

        List<BlockState> fullStates = newViewers.isEmpty() ? Collections.emptyList() : new ArrayList<>(targetFrame.getVolume());
        List<BlockState> diffStates = existingViewers.isEmpty() ? Collections.emptyList() : new ArrayList<>();

        int width = Math.min(region.getWidth(), targetFrame.getWidth());
        int height = Math.min(region.getHeight(), targetFrame.getHeight());
        int length = Math.min(region.getLength(), targetFrame.getLength());

        for (int ry = 0; ry < height; ry++) {
            int wy = region.getMinY() + ry;
            for (int rz = 0; rz < length; rz++) {
                int wz = region.getMinZ() + rz;
                for (int rx = 0; rx < width; rx++) {
                    int frameIdx = (ry * targetFrame.getLength() + rz) * targetFrame.getWidth() + rx;
                    if (!includeAir && targetFrame.isAirAt(frameIdx)) {
                        continue;
                    }
                    boolean changed = !useDiff
                            || !targetFrame.getBlockDataStringAt(frameIdx).equals(previousFrame.getBlockDataStringAt(frameIdx));

                    if (!newViewers.isEmpty() || (!existingViewers.isEmpty() && changed)) {
                        Location loc = new Location(world, region.getMinX() + rx, wy, wz);
                        BlockState state = targetFrame.getBlockDataAt(frameIdx).createBlockState().copy(loc);
                        if (!newViewers.isEmpty()) {
                            fullStates.add(state);
                        }
                        if (!existingViewers.isEmpty() && changed) {
                            diffStates.add(state);
                        }
                    }
                }
            }
        }

        if (!fullStates.isEmpty()) {
            for (Player viewer : newViewers) {
                viewer.sendBlockChanges(fullStates);
            }
        }
        if (!diffStates.isEmpty()) {
            for (Player viewer : existingViewers) {
                viewer.sendBlockChanges(diffStates);
            }
        }
    }

    public void restoreClientSideViewers(BlockAnimation animation, Set<UUID> trackedViewers) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null || trackedViewers.isEmpty()) {
            trackedViewers.clear();
            return;
        }
        List<BlockState> realStates = collectRealBlockStates(region);
        for (UUID viewerId : trackedViewers) {
            Player player = Bukkit.getPlayer(viewerId);
            if (player != null && player.isOnline() && player.getWorld().equals(world)) {
                player.sendBlockChanges(realStates);
            }
        }
        trackedViewers.clear();
    }

    private void sendRealBlocksToPlayer(BlockRegion region, Player player) {
        player.sendBlockChanges(collectRealBlockStates(region));
    }

    private List<BlockState> collectRealBlockStates(BlockRegion region) {
        World world = region.getWorld();
        if (world == null) {
            return Collections.emptyList();
        }
        List<BlockState> states = new ArrayList<>(region.getVolume());
        for (int y = region.getMinY(); y <= region.getMaxY(); y++) {
            for (int z = region.getMinZ(); z <= region.getMaxZ(); z++) {
                for (int x = region.getMinX(); x <= region.getMaxX(); x++) {
                    states.add(world.getBlockAt(x, y, z).getState());
                }
            }
        }
        return states;
    }

    public void clearSpawnedEntities(BlockAnimation animation) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        String tagValue = animation.getName().toLowerCase();
        List<TrackedEntity> tracked = activeEntities.remove(tagValue);
        if (tracked != null) {
            for (TrackedEntity te : tracked) {
                untrackEntityCollision(te.entityUuid);
                Entity e = Bukkit.getEntity(te.entityUuid);
                if (e != null && e.isValid()) {
                    e.remove();
                }
            }
        }
        if (world == null || !region.areChunksLoaded()) {
            return;
        }
        org.bukkit.util.BoundingBox innerBox = region.toBoundingBox();
        for (Entity entity : world.getNearbyEntities(innerBox.clone().expand(2.0))) {
            if (entity instanceof Player) {
                continue;
            }
            String owner = entity.getPersistentDataContainer().get(entityTagKey, PersistentDataType.STRING);
            if (tagValue.equals(owner)
                    || (isCapturableOrFreezableEntity(entity) && innerBox.contains(entity.getLocation().toVector()))) {
                untrackEntityCollision(entity.getUniqueId());
                entity.remove();
            }
        }
    }

    /**
     * Flicker-free smart entity diffing & reuse between frames:
     * 1. Entities unchanged in properties + position + rotation are kept alive untouched (zero flicker).
     * 2. Entities with identical properties that only moved/rotated are smoothly teleported in-place.
     * 3. Only truly new entities or entities whose properties changed are spawned; obsolete ones are removed after.
     */
    private void syncFrameEntities(BlockAnimation animation, AnimationFrame frame) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null || !region.areChunksLoaded()) {
            return;
        }

        String tagValue = animation.getName().toLowerCase();
        boolean freeze = animation.isFreezeEntities();
        List<FrameEntitySnapshot> targets = frame.getEntities();

        // Build live pool from currently tracked entities
        List<TrackedEntity> livePool = new ArrayList<>();
        Set<UUID> trackedIds = new HashSet<>();
        List<TrackedEntity> previousTracked = activeEntities.get(tagValue);
        if (previousTracked != null) {
            for (TrackedEntity te : previousTracked) {
                Entity e = Bukkit.getEntity(te.entityUuid);
                if (e != null && e.isValid() && !e.isDead() && e.getWorld().equals(world)) {
                    livePool.add(te);
                    trackedIds.add(te.entityUuid);
                }
            }
        }

        // Scan region for any untracked tagged entities (adopt into pool so Frame #1 doesn't flicker)
        // or untracked stray capturable entities (mark for cleanup to prevent duplicates)
        org.bukkit.util.BoundingBox innerBox = region.toBoundingBox();
        List<Entity> strayToRemove = new ArrayList<>();
        for (Entity entity : world.getNearbyEntities(innerBox.clone().expand(2.0))) {
            if (entity instanceof Player || trackedIds.contains(entity.getUniqueId())) {
                continue;
            }
            String owner = entity.getPersistentDataContainer().get(entityTagKey, PersistentDataType.STRING);
            if (tagValue.equals(owner)) {
                try {
                    EntitySnapshot liveSnap = entity.createSnapshot();
                    if (liveSnap != null) {
                        Location loc = entity.getLocation();
                        FrameEntitySnapshot fes = new FrameEntitySnapshot(
                                loc.getX() - region.getMinX(),
                                loc.getY() - region.getMinY(),
                                loc.getZ() - region.getMinZ(),
                                loc.getYaw(),
                                loc.getPitch(),
                                liveSnap.getAsString()
                        );
                        livePool.add(new TrackedEntity(entity.getUniqueId(), fes, normalizeEntityNbt(fes.getNbtData())));
                        trackedIds.add(entity.getUniqueId());
                        continue;
                    }
                } catch (Exception ignored) {
                }
                strayToRemove.add(entity);
            } else if (isCapturableOrFreezableEntity(entity) && innerBox.contains(entity.getLocation().toVector())) {
                strayToRemove.add(entity);
            }
        }

        if (targets.isEmpty()) {
            for (TrackedEntity te : livePool) {
                untrackEntityCollision(te.entityUuid);
                Entity e = Bukkit.getEntity(te.entityUuid);
                if (e != null && e.isValid()) e.remove();
            }
            for (Entity stray : strayToRemove) {
                untrackEntityCollision(stray.getUniqueId());
                if (stray.isValid()) stray.remove();
            }
            activeEntities.remove(tagValue);
            return;
        }

        int nTargets = targets.size();
        String[] targetSigs = new String[nTargets];
        for (int i = 0; i < nTargets; i++) {
            targetSigs[i] = normalizeEntityNbt(targets.get(i).getNbtData());
        }

        TrackedEntity[] matchedForTarget = new TrackedEntity[nTargets];
        boolean[] poolUsed = new boolean[livePool.size()];

        // Pass 1: Exact match (identical normalized properties + same position & rotation -> keep untouched!)
        for (int t = 0; t < nTargets; t++) {
            FrameEntitySnapshot target = targets.get(t);
            String tSig = targetSigs[t];
            for (int p = 0; p < livePool.size(); p++) {
                if (poolUsed[p]) continue;
                TrackedEntity cand = livePool.get(p);
                if (tSig.equals(cand.normalizedSig) && isSameTransform(target, cand.snapshot)) {
                    poolUsed[p] = true;
                    matchedForTarget[t] = cand;
                    Entity live = Bukkit.getEntity(cand.entityUuid);
                    if (live != null) {
                        if (freeze) {
                            applyEntityFreeze(live);
                        } else {
                            applyStoredCollisionState(live, false);
                        }
                    }
                    break;
                }
            }
        }

        // Pass 2: Same-property match (identical properties, moved/rotated -> smooth in-place teleport!)
        for (int t = 0; t < nTargets; t++) {
            if (matchedForTarget[t] != null) continue;
            FrameEntitySnapshot target = targets.get(t);
            String tSig = targetSigs[t];
            int bestPoolIdx = -1;
            double bestDistSq = Double.MAX_VALUE;
            for (int p = 0; p < livePool.size(); p++) {
                if (poolUsed[p]) continue;
                TrackedEntity cand = livePool.get(p);
                if (!tSig.equals(cand.normalizedSig)) continue;
                double dx = target.getRelX() - cand.snapshot.getRelX();
                double dy = target.getRelY() - cand.snapshot.getRelY();
                double dz = target.getRelZ() - cand.snapshot.getRelZ();
                double dSq = dx * dx + dy * dy + dz * dz;
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    bestPoolIdx = p;
                }
            }
            if (bestPoolIdx >= 0) {
                poolUsed[bestPoolIdx] = true;
                TrackedEntity cand = livePool.get(bestPoolIdx);
                Entity live = Bukkit.getEntity(cand.entityUuid);
                if (live != null && live.isValid()) {
                    Location dest = new Location(
                            world,
                            region.getMinX() + target.getRelX(),
                            region.getMinY() + target.getRelY(),
                            region.getMinZ() + target.getRelZ(),
                            target.getYaw(),
                            target.getPitch()
                    );
                    live.teleport(dest);
                    live.setRotation(target.getYaw(), target.getPitch());
                    if (live instanceof LivingEntity living) {
                        living.setBodyYaw(target.getYaw());
                    }
                    if (freeze) {
                        applyEntityFreeze(live);
                    } else {
                        applyStoredCollisionState(live, false);
                    }
                    matchedForTarget[t] = new TrackedEntity(cand.entityUuid, target, tSig);
                }
            }
        }

        // Pass 3: Spawn only truly new or property-changed entities
        List<TrackedEntity> nextTracked = new ArrayList<>(nTargets);
        for (int t = 0; t < nTargets; t++) {
            if (matchedForTarget[t] != null) {
                nextTracked.add(matchedForTarget[t]);
                continue;
            }
            FrameEntitySnapshot snap = targets.get(t);
            Entity spawned = spawnSingleEntity(world, region, tagValue, freeze, snap);
            if (spawned != null) {
                nextTracked.add(new TrackedEntity(spawned.getUniqueId(), snap, targetSigs[t]));
            }
        }

        // Remove obsolete live entities and strays AFTER replacements are in place (eliminates 1-tick gaps)
        for (int p = 0; p < livePool.size(); p++) {
            if (!poolUsed[p]) {
                UUID obsId = livePool.get(p).entityUuid;
                untrackEntityCollision(obsId);
                Entity obsolete = Bukkit.getEntity(obsId);
                if (obsolete != null && obsolete.isValid()) {
                    obsolete.remove();
                }
            }
        }
        for (Entity stray : strayToRemove) {
            if (stray.isValid()) {
                stray.remove();
            }
        }

        activeEntities.put(tagValue, nextTracked);
    }

    private Entity spawnSingleEntity(World world, BlockRegion region, String tagValue, boolean freeze, FrameEntitySnapshot snap) {
        try {
            Location spawnLoc = new Location(
                    world,
                    region.getMinX() + snap.getRelX(),
                    region.getMinY() + snap.getRelY(),
                    region.getMinZ() + snap.getRelZ(),
                    snap.getYaw(),
                    snap.getPitch()
            );
            EntitySnapshot bukkitSnap = Bukkit.getEntityFactory().createEntitySnapshot(snap.getNbtData());
            Entity spawned = bukkitSnap.createEntity(spawnLoc);
            spawned.setRotation(snap.getYaw(), snap.getPitch());
            if (spawned instanceof LivingEntity livingSpawned) {
                livingSpawned.setBodyYaw(snap.getYaw());
            }
            spawned.getPersistentDataContainer().set(entityTagKey, PersistentDataType.STRING, tagValue);
            if (freeze) {
                applyEntityFreeze(spawned);
            } else {
                applyStoredCollisionState(spawned, false);
            }
            return spawned;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean isSameTransform(FrameEntitySnapshot a, FrameEntitySnapshot b) {
        return Math.abs(a.getRelX() - b.getRelX()) < 0.002
                && Math.abs(a.getRelY() - b.getRelY()) < 0.002
                && Math.abs(a.getRelZ() - b.getRelZ()) < 0.002
                && angleDiff(a.getYaw(), b.getYaw()) < 0.5f
                && Math.abs(a.getPitch() - b.getPitch()) < 0.5f;
    }

    private static float angleDiff(float a, float b) {
        float d = Math.abs((a - b) % 360.0f);
        return d > 180.0f ? 360.0f - d : d;
    }

    private static final Set<String> VOLATILE_NBT_KEYS = Set.of(
            "UUID", "Pos", "Rotation", "Motion", "FallDistance", "OnGround",
            "HurtTime", "HurtByTimestamp", "PortalCooldown", "Air",
            "Brain", "LastRestock", "LastGossipDecay", "RestocksToday", "InLove", "TicksFrozen"
    );

    /**
     * Strips volatile tick-changing SNBT keys (UUID, Pos, Rotation, Motion, Brain, etc.)
     * while preserving every real visual & behavioral property (equipment, variant, scale,
     * attributes, custom name, silent, AI, glowing, invisible, armor stand pose, etc.).
     */
    private static String normalizeEntityNbt(String snbt) {
        if (snbt == null || snbt.isEmpty()) return "";
        String trimmed = snbt.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return trimmed;

        String inner = trimmed.substring(1, trimmed.length() - 1);
        List<String> kept = new ArrayList<>();
        int len = inner.length();
        int start = 0;
        int depth = 0;
        boolean inQuote = false;
        char quoteChar = 0;

        for (int i = 0; i <= len; i++) {
            char c = i < len ? inner.charAt(i) : ',';
            if (inQuote) {
                if (c == '\\' && i + 1 < len) {
                    i++;
                    continue;
                }
                if (c == quoteChar) {
                    inQuote = false;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                inQuote = true;
                quoteChar = c;
            } else if (c == '{' || c == '[') {
                depth++;
            } else if (c == '}' || c == ']') {
                depth--;
            } else if (c == ',' && depth == 0) {
                String entry = inner.substring(start, i).trim();
                start = i + 1;
                int colon = entry.indexOf(':');
                if (colon > 0) {
                    String key = entry.substring(0, colon).trim().replace("\"", "");
                    if (!VOLATILE_NBT_KEYS.contains(key)) {
                        kept.add(entry);
                    }
                }
            }
        }
        Collections.sort(kept);
        return String.join(",", kept);
    }

    private record TrackedEntity(UUID entityUuid, FrameEntitySnapshot snapshot, String normalizedSig) {
    }

    public static final class Selection {
        public Location pos1;
        public Location pos2;

        public boolean isComplete() {
            return pos1 != null && pos2 != null;
        }

        public boolean isSameWorld() {
            return isComplete() && pos1.getWorld() != null && pos1.getWorld().equals(pos2.getWorld());
        }

        public BlockRegion toRegion() {
            if (!isSameWorld()) {
                return null;
            }
            return BlockRegion.fromLocations(pos1, pos2);
        }
    }
}
