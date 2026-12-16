package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.gui.AnimationEditGui;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages interactive placement sessions for Animation Presets and .ubapack imports,
 * providing live client-side block ghost preview, glowing particle bounding box,
 * and a clickable Chat Controller to nudge the structure -/+ 1 block (Left/Right/Front/Back/Up/Down).
 */
public final class PlacementManager {

    private static final int MAX_PREVIEW_BLOCKS = 4096;

    private final UltimateBlockAnimation plugin;
    private final Map<UUID, PlacementSession> sessions = new HashMap<>();
    private BukkitTask outlineTask;

    public PlacementManager(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
        this.outlineTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickOutlines, 6L, 6L);
    }

    public void shutdown() {
        if (outlineTask != null) {
            outlineTask.cancel();
            outlineTask = null;
        }
        cancelAllSilent();
    }

    public void cancelAllSilent() {
        for (UUID uuid : new ArrayList<>(sessions.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                cancelPlacement(player, true);
            } else {
                sessions.remove(uuid);
            }
        }
    }

    public boolean isPlacing(UUID uuid) {
        return uuid != null && sessions.containsKey(uuid);
    }

    public void startPlacement(Player player, BlockAnimation loadedAnim) {
        if (player == null || loadedAnim == null) return;
        if (plugin.getEditorManager().isInEditor(player.getUniqueId())) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            plugin.getMessageManager().send(player, "placement.blocked-in-editor");
            return;
        }
        if (FrameParticle.isPreviewing(player.getUniqueId())) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            plugin.getMessageManager().send(player, "placement.blocked-in-preview");
            return;
        }
        // Cancel any previous placement session cleanly first
        if (isPlacing(player.getUniqueId())) {
            cancelPlacement(player, true);
        }
        PlacementSession session = new PlacementSession(loadedAnim);
        sessions.put(player.getUniqueId(), session);
        showGhostPreview(player, session);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.3f);
        sendChatController(player, session);
        sendActionBar(player, session);
    }

    public void nudge(Player player, String direction) {
        PlacementSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            plugin.getMessageManager().send(player, "placement.not-placing");
            return;
        }

        int[] forward = getHorizontalFacing(player);
        int fx = forward[0];
        int fz = forward[1];
        // Right vector = (-fz, fx); Left vector = (fz, -fx) in Minecraft XZ coordinates
        int dx = 0, dy = 0, dz = 0;
        switch (direction.toLowerCase()) {
            case "front", "forward" -> {
                dx = fx;
                dz = fz;
            }
            case "back", "backward" -> {
                dx = -fx;
                dz = -fz;
            }
            case "right" -> {
                dx = -fz;
                dz = fx;
            }
            case "left" -> {
                dx = fz;
                dz = -fx;
            }
            case "up" -> dy = 1;
            case "down" -> dy = -1;
            default -> {
                return;
            }
        }

        clearGhostPreview(player, session);

        BlockRegion r = session.animation.getRegion();
        BlockRegion shifted = new BlockRegion(
                r.getWorldName(),
                r.getMinX() + dx, r.getMinY() + dy, r.getMinZ() + dz,
                r.getMaxX() + dx, r.getMaxY() + dy, r.getMaxZ() + dz
        );
        session.animation.setRegion(shifted);

        showGhostPreview(player, session);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, dy > 0 ? 1.4f : (dy < 0 ? 0.8f : 1.15f));
        sendActionBar(player, session);
    }

    public void promptRename(Player player) {
        PlacementSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            plugin.getMessageManager().send(player, "placement.not-placing");
            return;
        }
        plugin.getMessageManager().send(player, "chat-input.prompt-text", "%label%", "new animation name");
        plugin.getChatInputManager().requestInput(player, input -> {
            PlacementSession active = sessions.get(player.getUniqueId());
            if (active == null) return;
            String clean = input.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
            if (!clean.isEmpty() && !clean.equalsIgnoreCase("clear")) {
                if (clean.length() > 32) clean = clean.substring(0, 32);
                active.desiredName = clean;
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
            }
            sendActionBar(player, active);
        }, () -> {
            PlacementSession active = sessions.get(player.getUniqueId());
            if (active != null) {
                sendActionBar(player, active);
            }
        });
    }

    public void confirmPlacement(Player player) {
        PlacementSession session = sessions.remove(player.getUniqueId());
        if (session == null) {
            plugin.getMessageManager().send(player, "placement.not-placing");
            return;
        }
        plugin.getChatInputManager().cancel(player.getUniqueId());
        clearGhostPreview(player, session);
        player.sendActionBar(Component.empty());

        BlockAnimation placed = plugin.getAnimationManager().registerPlacedAnimation(session.animation, session.desiredName);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
        plugin.getMessageManager().send(player, "placement.confirmed",
                "%name%", placed.getName(),
                "%frames%", String.valueOf(placed.getFrameCount()));
        AnimationEditGui.open(plugin, player, placed);
    }

    public void cancelPlacement(Player player, boolean silent) {
        PlacementSession session = sessions.remove(player.getUniqueId());
        if (session == null) {
            if (!silent) {
                plugin.getMessageManager().send(player, "placement.not-placing");
            }
            return;
        }
        plugin.getChatInputManager().cancel(player.getUniqueId());
        clearGhostPreview(player, session);
        if (player.isOnline()) {
            player.sendActionBar(Component.empty());
        }
        if (!silent) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.9f);
            plugin.getMessageManager().send(player, "placement.cancelled");
        }
    }

    public void sendActionBar(Player player, PlacementSession session) {
        if (player == null || !player.isOnline() || session == null) return;
        BlockRegion r = session.animation.getRegion();
        String displayName = session.desiredName != null ? session.desiredName : session.animation.getName();
        player.sendActionBar(ColorUtil.colorize(
                "&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("placing") + " &f" + displayName
                        + " &8| &bX: &f" + r.getMinX() + " &bY: &f" + r.getMinY() + " &bZ: &f" + r.getMinZ()
                        + " &8| &7(" + r.getWidth() + "x" + r.getHeight() + "x" + r.getLength() + ")"));
    }

    public void sendChatController(Player player, PlacementSession session) {
        BlockRegion r = session.animation.getRegion();
        String displayName = session.desiredName != null ? session.desiredName : session.animation.getName();

        Component divider = ColorUtil.colorize("&8&m────────────────────────────────────────────");
        Component header = ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("placement controller")
                + " &8| &f" + displayName
                + " &7(" + r.getWidth() + "x" + r.getHeight() + "x" + r.getLength() + ")"
                + " &8| &7" + SmallCapsUtil.toSmallCaps("coords on actionbar"));

        Component moveRow = Component.empty()
                .append(chatBtn("&e&l[◀ " + SmallCapsUtil.toSmallCaps("left") + "]", "/uba place left",
                        "&7" + SmallCapsUtil.toSmallCaps("move 1 block left (relative to you)")))
                .append(Component.text(" "))
                .append(chatBtn("&e&l[" + SmallCapsUtil.toSmallCaps("right") + " ▶]", "/uba place right",
                        "&7" + SmallCapsUtil.toSmallCaps("move 1 block right (relative to you)")))
                .append(Component.text("  "))
                .append(chatBtn("&b&l[▲ " + SmallCapsUtil.toSmallCaps("front") + "]", "/uba place front",
                        "&7" + SmallCapsUtil.toSmallCaps("move 1 block forward (away from you)")))
                .append(Component.text(" "))
                .append(chatBtn("&b&l[▼ " + SmallCapsUtil.toSmallCaps("back") + "]", "/uba place back",
                        "&7" + SmallCapsUtil.toSmallCaps("move 1 block back (toward you)")))
                .append(Component.text("  "))
                .append(chatBtn("&a&l[⬆ " + SmallCapsUtil.toSmallCaps("up") + "]", "/uba place up",
                        "&7" + SmallCapsUtil.toSmallCaps("move 1 block up (+1y)")))
                .append(Component.text(" "))
                .append(chatBtn("&c&l[⬇ " + SmallCapsUtil.toSmallCaps("down") + "]", "/uba place down",
                        "&7" + SmallCapsUtil.toSmallCaps("move 1 block down (-1y)")));

        Component actionRow = Component.empty()
                .append(chatBtn("&a&l[✔ " + SmallCapsUtil.toSmallCaps("confirm place") + "]", "/uba place confirm",
                        "&a" + SmallCapsUtil.toSmallCaps("confirm and place animation here")))
                .append(Component.text("   "))
                .append(chatBtn("&d&l[✎ " + SmallCapsUtil.toSmallCaps("rename") + "]", "/uba place rename",
                        "&7" + SmallCapsUtil.toSmallCaps("rename before confirming")))
                .append(Component.text("   "))
                .append(chatBtn("&c&l[✖ " + SmallCapsUtil.toSmallCaps("cancel") + "]", "/uba place cancel",
                        "&c" + SmallCapsUtil.toSmallCaps("cancel placement and restore preview")));

        player.sendMessage(divider);
        player.sendMessage(header);
        player.sendMessage(moveRow);
        player.sendMessage(actionRow);
        player.sendMessage(divider);
    }

    private Component chatBtn(String label, String command, String hover) {
        return ColorUtil.colorize(label)
                .clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(ColorUtil.colorize(hover)));
    }

    /**
     * Returns the player's horizontal cardinal unit vector [fx, fz] (North=-Z, South=+Z, East=+X, West=-X).
     */
    private int[] getHorizontalFacing(Player player) {
        float yaw = player.getLocation().getYaw();
        yaw = ((yaw % 360f) + 360f) % 360f;
        if (yaw >= 315f || yaw < 45f) {
            return new int[]{0, 1};   // South (+Z)
        } else if (yaw < 135f) {
            return new int[]{-1, 0};  // West (-X)
        } else if (yaw < 225f) {
            return new int[]{0, -1};  // North (-Z)
        } else {
            return new int[]{1, 0};   // East (+X)
        }
    }

    private void showGhostPreview(Player player, PlacementSession session) {
        session.previewedLocations.clear();
        if (session.animation.getFrameCount() == 0) return;
        AnimationFrame frame = session.animation.getFrame(0);
        if (frame == null) return;
        BlockRegion r = session.animation.getRegion();
        World world = r.getWorld();
        if (world == null || !world.equals(player.getWorld())) return;

        int w = Math.min(r.getWidth(), frame.getWidth());
        int h = Math.min(r.getHeight(), frame.getHeight());
        int l = Math.min(r.getLength(), frame.getLength());
        int sent = 0;

        for (int x = 0; x < w && sent < MAX_PREVIEW_BLOCKS; x++) {
            for (int y = 0; y < h && sent < MAX_PREVIEW_BLOCKS; y++) {
                for (int z = 0; z < l && sent < MAX_PREVIEW_BLOCKS; z++) {
                    int frameIdx = (y * frame.getLength() + z) * frame.getWidth() + x;
                    if (frame.isAirAt(frameIdx)) continue;
                    BlockData data = frame.getBlockDataAt(frameIdx);
                    if (data == null || data.getMaterial() == Material.AIR || data.getMaterial() == Material.CAVE_AIR) {
                        continue;
                    }
                    int wx = r.getMinX() + x;
                    int wy = r.getMinY() + y;
                    int wz = r.getMinZ() + z;
                    if (!world.isChunkLoaded(wx >> 4, wz >> 4)) continue;
                    Location loc = new Location(world, wx, wy, wz);
                    player.sendBlockChange(loc, data);
                    session.previewedLocations.add(loc);
                    sent++;
                }
            }
        }
    }

    private void clearGhostPreview(Player player, PlacementSession session) {
        if (session.previewedLocations.isEmpty()) return;
        for (Location loc : session.previewedLocations) {
            World world = loc.getWorld();
            if (world != null && world.equals(player.getWorld())
                    && world.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
                Block real = world.getBlockAt(loc);
                player.sendBlockChange(loc, real.getBlockData());
            }
        }
        session.previewedLocations.clear();
    }

    private void tickOutlines() {
        if (sessions.isEmpty()) return;
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0, 229, 255), 1.1f);
        for (Map.Entry<UUID, PlacementSession> entry : sessions.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) continue;
            sendActionBar(player, entry.getValue());
            BlockRegion r = entry.getValue().animation.getRegion();
            World world = r.getWorld();
            if (world == null || !world.equals(player.getWorld())) continue;

            double minX = r.getMinX();
            double minY = r.getMinY();
            double minZ = r.getMinZ();
            double maxX = r.getMaxX() + 1.0;
            double maxY = r.getMaxY() + 1.0;
            double maxZ = r.getMaxZ() + 1.0;
            double step = 0.75;

            for (double x = minX; x <= maxX; x += step) {
                spawnDust(player, x, minY, minZ, dust);
                spawnDust(player, x, minY, maxZ, dust);
                spawnDust(player, x, maxY, minZ, dust);
                spawnDust(player, x, maxY, maxZ, dust);
            }
            for (double y = minY; y <= maxY; y += step) {
                spawnDust(player, minX, y, minZ, dust);
                spawnDust(player, maxX, y, minZ, dust);
                spawnDust(player, minX, y, maxZ, dust);
                spawnDust(player, maxX, y, maxZ, dust);
            }
            for (double z = minZ; z <= maxZ; z += step) {
                spawnDust(player, minX, minY, z, dust);
                spawnDust(player, maxX, minY, z, dust);
                spawnDust(player, minX, maxY, z, dust);
                spawnDust(player, maxX, maxY, z, dust);
            }
        }
    }

    private void spawnDust(Player player, double x, double y, double z, Particle.DustOptions dust) {
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust);
    }

    public static final class PlacementSession {
        public final BlockAnimation animation;
        public String desiredName;
        public final List<Location> previewedLocations = new ArrayList<>();

        public PlacementSession(BlockAnimation animation) {
            this.animation = animation;
            this.desiredName = animation.getName();
        }
    }
}
