package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages non-intrusive Operator Editor Mode (slot 9 tool), wand item, live actionbar HUD,
 * particle bounding box, and live entity AI/movement freezing inside the editor region.
 */
public final class EditorManager {

    public static final String TOOL_WAND = "wand";
    public static final String TOOL_EDITOR_OPENER = "editor_opener";
    public static final String TOOL_PARTICLE = "particle_tool";
    public static final String TOOL_PRESET_PARTICLE = "preset_particle_tool";

    private static final int DEFAULT_TOOL_SLOT = 8; // Slot 9 (0-indexed)

    private final UltimateBlockAnimation plugin;
    private final NamespacedKey toolKey;
    private final NamespacedKey presetToolNameKey;
    private final Map<UUID, EditorSession> sessions = new HashMap<>();
    private final Set<UUID> hiddenEditorParticles = new HashSet<>();
    private BukkitTask particleTask;

    public EditorManager(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
        this.toolKey = new NamespacedKey(plugin, "uba_tool");
        this.presetToolNameKey = new NamespacedKey(plugin, "uba_preset_name");
        startParticleTask();
    }

    public void shutdown() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        exitAllEditors();
    }

    public ItemStack createWandItem() {
        return new ItemBuilder(Material.BLAZE_ROD)
                .name("&#9B5DE5&lRegion Selection Wand")
                .lore(
                        "&7Left-Click block: &aSet Pos1",
                        "&7Right-Click block: &aSet Pos2",
                        "&8Tip: /uba pos1, /uba pos2, /uba deselect",
                        "&7ᴅʀᴏᴘ (Q) ᴛᴏ ʀᴇᴍᴏᴠᴇ ᴛʜɪs ᴛᴏᴏʟ"
                )
                .glow(true)
                .hideFlags()
                .pdcString(toolKey, TOOL_WAND)
                .build();
    }

    public ItemStack createEditorOpenerItem(BlockAnimation animation, EditorSession session) {
        int count = animation.getFrameCount();
        String frameLabel = count == 0 ? "None" : ("#" + (session.currentFrameIndex + 1) + " / " + count);
        return new ItemBuilder(Material.NETHER_STAR)
                .name("&#9B5DE5&lUBA Editor &8(" + animation.getName() + ")")
                .lore(
                        "&7Active Frame: &e" + frameLabel,
                        "",
                        "&aRight-Click: &fOpen Animation GUI",
                        "&eShift + Right-Click: &fQuick Save Frame",
                        "&bLeft-Click (Air): &fNext Frame",
                        "&bShift + Left-Click (Air): &fPrevious Frame",
                        "&7Command: &f/uba exit &7to leave Editor Mode"
                )
                .glow(true)
                .hideFlags()
                .pdcString(toolKey, TOOL_EDITOR_OPENER)
                .build();
    }

    public void giveWand(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isWand(item)) {
                return;
            }
        }
        player.getInventory().addItem(createWandItem());
    }

    public String getToolId(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(toolKey, PersistentDataType.STRING);
    }

    public boolean isWand(ItemStack item) {
        return TOOL_WAND.equals(getToolId(item));
    }

    public boolean isEditorTool(ItemStack item) {
        return TOOL_EDITOR_OPENER.equals(getToolId(item));
    }

    public boolean isParticleTool(ItemStack item) {
        return TOOL_PARTICLE.equals(getToolId(item));
    }

    public boolean isPresetParticleTool(ItemStack item) {
        return TOOL_PRESET_PARTICLE.equals(getToolId(item));
    }

    public String getBoundPresetName(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(presetToolNameKey, PersistentDataType.STRING);
    }

    public ItemStack createPresetParticleToolItem(String presetName) {
        String label = (presetName != null && !presetName.isBlank()) ? presetName : "any preset";
        ItemBuilder builder = new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&#9B5DE5&lᴘʀᴇsᴇᴛ ᴘᴀʀᴛɪᴄʟᴇ ᴛᴏᴏʟ &8(" + label + ")")
                .lore(
                        "&aʟᴇꜰᴛ-ᴄʟɪᴄᴋ: &fᴘʟᴀᴄᴇ ᴘʀᴇsᴇᴛ ꜰᴏʀᴇᴠᴇʀ ʜᴇʀᴇ",
                        "&dʀɪɢʜᴛ-ᴄʟɪᴄᴋ: &fᴇᴅɪᴛ ɴᴇᴀʀᴇsᴛ ᴘʟᴀᴄᴇᴅ ᴘʀᴇsᴇᴛ",
                        "&cѕʜɪꜰᴛ + ʟᴇꜰᴛ-ᴄʟɪᴄᴋ: &fʀᴇᴍᴏᴠᴇ ɴᴇᴀʀᴇsᴛ ᴘʟᴀᴄᴇᴅ ᴘʀᴇsᴇᴛ",
                        "&eѕʜɪꜰᴛ + ʀɪɢʜᴛ-ᴄʟɪᴄᴋ: &fᴏᴘᴇɴ ᴘʀᴇsᴇᴛs sᴛᴜᴅɪᴏ",
                        "&7ᴅʀᴏᴘ (Q) ᴛᴏ ʀᴇᴍᴏᴠᴇ ᴛʜɪs ᴛᴏᴏʟ"
                )
                .glow(true)
                .hideFlags()
                .pdcString(toolKey, TOOL_PRESET_PARTICLE);
        if (presetName != null && !presetName.isBlank()) {
            builder.pdcString(presetToolNameKey, presetName);
        }
        return builder.build();
    }

    public void givePresetParticleTool(Player player, String presetName) {
        ItemStack tool = createPresetParticleToolItem(presetName);
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            if (isPresetParticleTool(player.getInventory().getItem(i))) {
                player.getInventory().setItem(i, tool);
                return;
            }
        }
        player.getInventory().addItem(tool);
    }

    public ItemStack createParticleToolItem(BlockAnimation animation) {
        return new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&#9B5DE5&lᴘᴀʀᴛɪᴄʟᴇ ᴇᴅɪᴛᴏʀ ᴛᴏᴏʟ &8(" + animation.getName() + ")")
                .lore(
                        "&aʟᴇꜰᴛ-ᴄʟɪᴄᴋ: &fᴘʟᴀᴄᴇ ᴘᴀʀᴛɪᴄʟᴇ ᴀᴛ ʏᴏᴜʀ sᴘᴏᴛ",
                        "&dʀɪɢʜᴛ-ᴄʟɪᴄᴋ: &fᴇᴅɪᴛ ᴘᴀʀᴛɪᴄʟᴇ ᴘʀᴏᴘᴇʀᴛɪᴇs",
                        "&eѕʜɪꜰᴛ + ʀɪɢʜᴛ-ᴄʟɪᴄᴋ: &fᴏᴘᴇɴ ꜰʀᴀᴍᴇ ᴘᴀʀᴛɪᴄʟᴇs ʟɪsᴛ",
                        "&7ᴀᴜᴛᴏ-ʀᴇᴍᴏᴠᴇᴅ ᴡʜᴇɴ ᴇxɪᴛɪɴɢ ᴇᴅɪᴛᴏʀ ᴍᴏᴅᴇ"
                )
                .glow(true)
                .hideFlags()
                .pdcString(toolKey, TOOL_PARTICLE)
                .build();
    }

    public void giveParticleTool(Player player, BlockAnimation animation) {
        ItemStack tool = createParticleToolItem(animation);
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            if (isParticleTool(player.getInventory().getItem(i))) {
                player.getInventory().setItem(i, tool);
                return;
            }
        }
        player.getInventory().addItem(tool);
    }

    public boolean isInEditor(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    public boolean isEditorParticlesVisible(UUID uuid) {
        return uuid == null || !hiddenEditorParticles.contains(uuid);
    }

    public boolean toggleEditorParticlesVisible(UUID uuid) {
        if (uuid == null) return true;
        if (hiddenEditorParticles.contains(uuid)) {
            hiddenEditorParticles.remove(uuid);
            return true;
        }
        hiddenEditorParticles.add(uuid);
        return false;
    }

    public void clearPlayerPrefs(UUID uuid) {
        if (uuid != null) {
            hiddenEditorParticles.remove(uuid);
        }
    }

    public EditorSession getSession(UUID uuid) {
        return sessions.get(uuid);
    }

    public void enterEditor(Player player, BlockAnimation animation) {
        if (plugin.getPlacementManager().isPlacing(player.getUniqueId())) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            plugin.getMessageManager().send(player, "editor.blocked-in-placement");
            return;
        }
        if (com.kingleo.ultimateblockanimation.model.FrameParticle.isPreviewing(player.getUniqueId())) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            plugin.getMessageManager().send(player, "editor.blocked-in-preview");
            return;
        }
        if (isInEditor(player.getUniqueId())) {
            EditorSession existing = sessions.get(player.getUniqueId());
            if (existing != null && existing.animationName.equalsIgnoreCase(animation.getName())) {
                refreshEditorItem(player, animation, existing);
                return;
            }
            exitEditor(player, true);
        }

        plugin.getPlaybackManager().stop(animation.getName());

        ItemStack previousItem = player.getInventory().getItem(DEFAULT_TOOL_SLOT);
        ItemStack savedClone = (previousItem != null && !isEditorTool(previousItem)) ? previousItem.clone() : null;

        EditorSession session = new EditorSession(animation.getName(), DEFAULT_TOOL_SLOT, savedClone);
        sessions.put(player.getUniqueId(), session);

        refreshEditorItem(player, animation, session);

        if (animation.getFrameCount() > 0) {
            plugin.getAnimationManager().applyFrameReal(animation, animation.getFrame(0), null);
        }
        if (animation.isIncludeEntities() && animation.isFreezeEntities()) {
            plugin.getAnimationManager().freezeEntitiesInRegion(animation);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
        plugin.getMessageManager().send(player, "editor.entered", "%name%", animation.getName());
    }

    public void refreshEditorItem(Player player, BlockAnimation animation, EditorSession session) {
        int count = animation.getFrameCount();
        if (count == 0) {
            session.currentFrameIndex = 0;
        } else if (session.currentFrameIndex >= count) {
            session.currentFrameIndex = count - 1;
        } else if (session.currentFrameIndex < 0) {
            session.currentFrameIndex = 0;
        }

        ItemStack toolItem = createEditorOpenerItem(animation, session);

        int foundSlot = -1;
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            if (isEditorTool(player.getInventory().getItem(i))) {
                foundSlot = i;
                break;
            }
        }
        if (foundSlot >= 0) {
            player.getInventory().setItem(foundSlot, toolItem);
        } else {
            player.getInventory().setItem(session.toolSlot, toolItem);
        }
    }

    public void exitEditorForAnimation(String animationName) {
        if (animationName == null) return;
        for (Map.Entry<UUID, EditorSession> entry : new java.util.ArrayList<>(sessions.entrySet())) {
            if (entry.getValue().animationName.equalsIgnoreCase(animationName)) {
                Player online = Bukkit.getPlayer(entry.getKey());
                if (online != null && online.isOnline()) {
                    exitEditor(online, false);
                } else {
                    sessions.remove(entry.getKey());
                }
            }
        }
    }

    public boolean exitEditor(Player player, boolean silent) {
        EditorSession session = sessions.remove(player.getUniqueId());
        if (session == null) {
            return false;
        }

        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (isEditorTool(item) || isParticleTool(item)) {
                player.getInventory().setItem(i, null);
            }
        }

        if (session.savedSlotItem != null) {
            ItemStack current = player.getInventory().getItem(session.toolSlot);
            if (current == null || current.getType().isAir()) {
                player.getInventory().setItem(session.toolSlot, session.savedSlotItem);
            } else {
                player.getInventory().addItem(session.savedSlotItem);
            }
        }

        player.sendActionBar(ColorUtil.colorize(""));
        if (!silent) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.9f);
            plugin.getMessageManager().send(player, "editor.exited", "%name%", session.animationName);
        }
        return true;
    }

    public void exitAllEditors() {
        for (UUID uuid : new HashMap<>(sessions).keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                exitEditor(player, true);
            } else {
                sessions.remove(uuid);
            }
        }
    }

    private void startParticleTask() {
        long interval = Math.max(4L, plugin.getConfig().getLong("settings.particle-outline-interval-ticks", 10L));
        particleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::renderOutlinesAndHud, interval, interval);
    }

    private void renderOutlinesAndHud() {
        double step = Math.max(0.4, plugin.getConfig().getDouble("settings.particle-step", 0.75));
        Particle.DustOptions editorDust = new Particle.DustOptions(Color.fromRGB(155, 93, 229), 1.0f);
        Particle.DustOptions wandDust = new Particle.DustOptions(Color.fromRGB(0, 220, 180), 0.9f);

        for (Player player : Bukkit.getOnlinePlayers()) {
            EditorSession session = sessions.get(player.getUniqueId());
            if (session != null) {
                BlockAnimation anim = plugin.getAnimationManager().getAnimation(session.animationName);
                if (anim != null) {
                    int count = anim.getFrameCount();
                    String frameLabel = count == 0 ? "0/0" : ("#" + (session.currentFrameIndex + 1) + "/" + count);
                    String hudRaw = plugin.getMessageManager().getRaw("editor.actionbar")
                            .replace("%name%", anim.getName())
                            .replace("%frame%", frameLabel);
                    player.sendActionBar(ColorUtil.colorize(hudRaw));

                    if (anim.getRegion().getWorld() != null && anim.getRegion().getWorld().equals(player.getWorld())) {
                        drawRegionBox(player, anim.getRegion(), editorDust, step);
                        // Enforce entity AI/movement freeze live inside the editor region
                        if (anim.isIncludeEntities() && anim.isFreezeEntities()) {
                            plugin.getAnimationManager().freezeEntitiesInRegion(anim);
                        }
                        // Keep enabled particles in the active editing frame visible for this admin
                        // (paused while previewing a single particle, hidden when toggled OFF, or while playing)
                        if (count > 0
                                && !FrameParticle.isPreviewing(player.getUniqueId())
                                && isEditorParticlesVisible(player.getUniqueId())
                                && !plugin.getPlaybackManager().isActive(anim.getName())) {
                            int safeIdx = Math.max(0, Math.min(session.currentFrameIndex, count - 1));
                            AnimationFrame editFrame = anim.getFrame(safeIdx);
                            if (editFrame != null && !editFrame.getParticles().isEmpty()) {
                                for (FrameParticle fp : editFrame.getParticles()) {
                                    if (fp.isEnabled()) {
                                        org.bukkit.Location pLoc = fp.toWorldLocation(anim.getRegion());
                                        if (pLoc != null) {
                                            fp.spawnAtForPlayer(player, pLoc);
                                        }
                                    }
                                }
                            }
                        }
                    }
                    continue;
                }
            }

            if (isWand(player.getInventory().getItemInMainHand())) {
                AnimationManager.Selection sel = plugin.getAnimationManager().getSelection(player.getUniqueId());
                BlockRegion region = sel.toRegion();
                if (region != null && region.getWorld() != null && region.getWorld().equals(player.getWorld())) {
                    drawRegionBox(player, region, wandDust, step);
                }
            }
        }
    }

    private void drawRegionBox(Player player, BlockRegion region, Particle.DustOptions dust, double step) {
        World world = region.getWorld();
        if (world == null) {
            return;
        }
        double minX = region.getMinX();
        double minY = region.getMinY();
        double minZ = region.getMinZ();
        double maxX = region.getMaxX() + 1.0;
        double maxY = region.getMaxY() + 1.0;
        double maxZ = region.getMaxZ() + 1.0;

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

    private void spawnDust(Player player, double x, double y, double z, Particle.DustOptions dust) {
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust);
    }

    public static final class EditorSession {
        public final String animationName;
        public final int toolSlot;
        public final ItemStack savedSlotItem;
        public int currentFrameIndex = 0;
        public int lastParticleIndex = -1;

        public EditorSession(String animationName, int toolSlot, ItemStack savedSlotItem) {
            this.animationName = animationName;
            this.toolSlot = toolSlot;
            this.savedSlotItem = savedSlotItem;
        }
    }
}
