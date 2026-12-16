package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.manager.ParticlePresetManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.ParticleCatalog;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Organized 54-slot visual editor for a single FrameParticle or a standalone Particle Preset
 * (including forever-lasting placed world spots), with Previous/Next cycling, current Frame # header,
 * 28-pattern preview picker, 3D rotation, Preset Particle Tool, and 2-second isolated live preview.
 */
public final class ParticleEditGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation; // null when editing a standalone preset
    private final int frameIndex;
    private final int particleIndex;
    private final boolean returnToAnimationGui;
    private final String presetName;        // non-null when editing a standalone preset
    private final String worldEffectId;     // non-null when opened by right-clicking a placed world preset
    private final Inventory inventory;

    public ParticleEditGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
                           int frameIndex, int particleIndex, boolean returnToAnimationGui,
                           String presetName, String worldEffectId) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.particleIndex = particleIndex;
        this.returnToAnimationGui = returnToAnimationGui;
        this.presetName = presetName;
        this.worldEffectId = worldEffectId;

        String title;
        if (isPresetMode()) {
            title = "&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("edit preset") + ": &f" + presetName;
        } else {
            AnimationFrame frame = animation.getFrame(frameIndex);
            int total = frame != null ? frame.getParticles().size() : 0;
            title = "&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("particle #" + (particleIndex + 1) + "/" + total)
                    + " &8• &f" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1));
        }
        this.inventory = Bukkit.createInventory(this, 54, ColorUtil.colorize(title));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation,
                            int frameIndex, int particleIndex, boolean returnToAnimationGui) {
        FrameParticle fp = resolveFrameParticle(animation, frameIndex, particleIndex);
        if (fp == null) {
            ParticleListGui.open(plugin, player, animation, frameIndex, 0, returnToAnimationGui);
            return;
        }
        ParticleEditGui gui = new ParticleEditGui(plugin, player, animation, frameIndex, particleIndex, returnToAnimationGui, null, null);
        player.openInventory(gui.getInventory());
    }

    public static void openPreset(UltimateBlockAnimation plugin, Player player, String presetName) {
        openPlacedPreset(plugin, player, presetName, null);
    }

    public static void openPlacedPreset(UltimateBlockAnimation plugin, Player player, String presetName, String worldEffectId) {
        if (plugin.getParticlePresetManager().getPreset(presetName) == null) {
            ParticlePresetGui.openStandalone(plugin, player, 0);
            return;
        }
        ParticleEditGui gui = new ParticleEditGui(plugin, player, null, -1, -1, false, presetName, worldEffectId);
        player.openInventory(gui.getInventory());
    }

    private boolean isPresetMode() {
        return presetName != null;
    }

    private static FrameParticle resolveFrameParticle(BlockAnimation animation, int frameIndex, int particleIndex) {
        if (animation == null) return null;
        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) return null;
        List<FrameParticle> list = frame.getParticles();
        if (particleIndex < 0 || particleIndex >= list.size()) return null;
        return list.get(particleIndex);
    }

    private FrameParticle getParticle() {
        if (isPresetMode()) {
            return plugin.getParticlePresetManager().getPreset(presetName);
        }
        return resolveFrameParticle(animation, frameIndex, particleIndex);
    }

    private void saveOwner() {
        if (isPresetMode()) {
            plugin.getParticlePresetManager().save();
        } else {
            plugin.getAnimationManager().save(animation);
        }
    }

    private Location getPreviewOrigin(FrameParticle fp) {
        if (isPresetMode()) {
            ParticlePresetManager pm = plugin.getParticlePresetManager();
            ParticlePresetManager.WorldPresetEffect wpe = worldEffectId != null
                    ? pm.getWorldEffectById(worldEffectId)
                    : pm.findNearestWorldEffectForPreset(presetName, viewer.getLocation(), 32.0);
            if (wpe != null) {
                Location loc = wpe.toLocation();
                if (loc != null) return loc;
            }
        }
        if (!isPresetMode() && animation != null) {
            Location loc = fp.toWorldLocation(animation.getRegion());
            if (loc != null) return loc;
        }
        return viewer.getLocation().clone().add(0, 1.2, 0);
    }

    private void reopenSelf() {
        if (isPresetMode()) {
            openPlacedPreset(plugin, viewer, presetName, worldEffectId);
        } else {
            open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
        }
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        FrameParticle fp = getParticle();
        if (fp == null) return;

        Material pIcon = ParticleCatalog.iconForKey(fp.getParticleKey());
        String pName = ParticleCatalog.formatName(fp.getParticleKey());
        ParticlePresetManager pm = plugin.getParticlePresetManager();

        // Row 1: Prev Particle/Preset (0), Overview Header (4), Next Particle/Preset (8)
        if (!isPresetMode()) {
            AnimationFrame frame = animation.getFrame(frameIndex);
            int total = frame != null ? frame.getParticles().size() : 1;
            int prevIdx = (particleIndex - 1 + total) % total;
            int nextIdx = (particleIndex + 1) % total;

            inventory.setItem(0, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous particle"))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("frame") + ": &f#" + (frameIndex + 1) + " / " + animation.getFrameCount(),
                            "&7" + SmallCapsUtil.toSmallCaps("switch to") + ": &d#" + (prevIdx + 1) + " &8(" + total + " total)"
                    )
                    .build());

            inventory.setItem(8, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e" + SmallCapsUtil.toSmallCaps("next particle") + " »")
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("frame") + ": &f#" + (frameIndex + 1) + " / " + animation.getFrameCount(),
                            "&7" + SmallCapsUtil.toSmallCaps("switch to") + ": &d#" + (nextIdx + 1) + " &8(" + total + " total)"
                    )
                    .build());
        } else {
            List<String> allPresets = pm.getPresetNames();
            if (allPresets.size() > 1) {
                inventory.setItem(0, new ItemBuilder(Material.SPECTRAL_ARROW)
                        .name("&e« " + SmallCapsUtil.toSmallCaps("previous preset"))
                        .build());
                inventory.setItem(8, new ItemBuilder(Material.SPECTRAL_ARROW)
                        .name("&e" + SmallCapsUtil.toSmallCaps("next preset") + " »")
                        .build());
            }
        }

        List<String> headerLore = new ArrayList<>();
        if (isPresetMode()) {
            int spots = pm.getWorldEffectsForPreset(presetName).size();
            headerLore.add("&7" + SmallCapsUtil.toSmallCaps("mode") + ": &d" + SmallCapsUtil.toSmallCaps("standalone preset"));
            headerLore.add("&7" + SmallCapsUtil.toSmallCaps("preset") + ": &f" + presetName);
            headerLore.add("&7" + SmallCapsUtil.toSmallCaps("forever world spots") + ": " + (spots > 0 ? "&a" + spots + " active" : "&80"));
            if (worldEffectId != null) {
                ParticlePresetManager.WorldPresetEffect wpe = pm.getWorldEffectById(worldEffectId);
                if (wpe != null) {
                    headerLore.add("&7" + SmallCapsUtil.toSmallCaps("selected spot") + ": &b" + wpe.formatCoords());
                }
            }
        } else {
            headerLore.add("&7" + SmallCapsUtil.toSmallCaps("animation") + ": &f" + animation.getName());
            headerLore.add("&7" + SmallCapsUtil.toSmallCaps("editing frame") + ": &e#" + (frameIndex + 1) + " / " + animation.getFrameCount());
            headerLore.add("&7" + SmallCapsUtil.toSmallCaps("coords") + ": &f" + fp.formatCoords());
        }
        headerLore.add("&7" + SmallCapsUtil.toSmallCaps("pattern") + ": &b" + fp.getPattern().getDisplayName()
                + " &8| &7" + SmallCapsUtil.toSmallCaps("rot") + ": &f" + fp.formatRotation());
        headerLore.add("&7" + SmallCapsUtil.toSmallCaps("extends (x/y/z)") + ": &d" + fp.formatExtends());
        headerLore.add("&7" + SmallCapsUtil.toSmallCaps("count") + ": &f" + fp.getCount()
                + " &8| &7" + SmallCapsUtil.toSmallCaps("size") + ": &f" + String.format("%.1f", fp.getRadius())
                + " &8| &7" + SmallCapsUtil.toSmallCaps("duration") + ": &f" + fp.formatDuration());

        inventory.setItem(4, new ItemBuilder(pIcon)
                .name("&#9B5DE5&l" + (isPresetMode() ? SmallCapsUtil.toSmallCaps("preset") + ": &f" + presetName
                        : SmallCapsUtil.toSmallCaps("particle #" + (particleIndex + 1))) + " &8| &f" + pName)
                .lore(headerLore)
                .glow(fp.isEnabled())
                .hideFlags()
                .build());

        // Row 2 — Appearance & Shape: Type (10), Pattern (12), Color & Dust (14), Size/Radius (16)
        inventory.setItem(10, new ItemBuilder(pIcon)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("particle type") + ": &f" + pName)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("key") + ": &f" + fp.getParticleKey(),
                        "&7" + SmallCapsUtil.toSmallCaps("browse all 1.21.11+ particles with icons"),
                        "&7" + SmallCapsUtil.toSmallCaps("or enter any newer particle key via chat."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose particle")
                )
                .glow(true)
                .hideFlags()
                .build());

        inventory.setItem(12, new ItemBuilder(fp.getPattern().getIcon())
                .name("&b&l" + SmallCapsUtil.toSmallCaps("pattern") + ": &f" + fp.getPattern().getDisplayName())
                .lore(
                        "&7" + fp.getPattern().getDescription(),
                        "&7" + SmallCapsUtil.toSmallCaps("supports 42 patterns (with motion!) + live 2s preview!"),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose & preview patterns")
                )
                .hideFlags()
                .build());

        inventory.setItem(14, new ItemBuilder(Material.REDSTONE)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("color & dust size") + ": &f" + fp.getColorHex())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("used by dust & colored particles."),
                        "&7" + SmallCapsUtil.toSmallCaps("dust size") + ": &f" + String.format("%.1f", fp.getDustSize()),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("pick color / hex"),
                        "&b▸ " + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("cycle dust size")
                )
                .build());

        inventory.setItem(16, new ItemBuilder(Material.SPYGLASS)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("size / radius") + ": &f" + String.format("%.1f", fp.getRadius()) + "m")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("controls shape radius or beam length."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to adjust size")
                )
                .build());

        // Row 3 — Motion & Timing: Count (19), Speed (21), Duration (23), Delay Offset (25)
        inventory.setItem(19, new ItemBuilder(Material.FIREWORK_STAR)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("particle count") + ": &f" + fp.getCount())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("how many particles / points to spawn."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to adjust count")
                )
                .hideFlags()
                .build());

        inventory.setItem(21, new ItemBuilder(Material.FEATHER)
                .name("&f&l" + SmallCapsUtil.toSmallCaps("speed") + ": &f" + String.format("%.2f", fp.getSpeed()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("particle motion speed (0.00 = still)."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose speed")
                )
                .build());

        String durationDisplay = (isPresetMode() && fp.getDurationTicks() < 0)
                ? SmallCapsUtil.toSmallCaps("forever / full frame")
                : fp.formatDuration();
        inventory.setItem(23, new ItemBuilder(Material.REPEATER)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("particle duration") + ": &f" + durationDisplay)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("-1 = forever in world / full frame duration."),
                        "&7" + SmallCapsUtil.toSmallCaps("0 = single 1-time burst."),
                        "&7" + SmallCapsUtil.toSmallCaps("1+ = custom duration in ticks."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to set duration")
                )
                .glow(fp.getDurationTicks() != 0)
                .build());

        inventory.setItem(25, new ItemBuilder(Material.CLOCK)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("delay offset") + ": &f" + fp.getDelayTicks() + " ticks")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("waits this many ticks after frame renders"),
                        "&7" + SmallCapsUtil.toSmallCaps("before spawning the particle."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to adjust delay")
                )
                .glow(fp.getDelayTicks() > 0)
                .build());

        // Row 4 — Transform, World Placement & Tools: (28, 30, 32, 34)
        inventory.setItem(28, new ItemBuilder(Material.COMPASS)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("3d pattern rotation") + ": &f" + fp.formatRotation())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("rotate this shape in 3d (pitch, yaw, roll)"),
                        "&7" + SmallCapsUtil.toSmallCaps("with 7 quick presets & live 2s preview."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open rotation gui")
                )
                .glow(fp.hasRotation())
                .build());

        if (!isPresetMode()) {
            inventory.setItem(30, new ItemBuilder(Material.ENDER_PEARL)
                    .name("&b&l" + SmallCapsUtil.toSmallCaps("move to my position"))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("current offset") + ": &f" + fp.formatCoords(),
                            "&7" + SmallCapsUtil.toSmallCaps("moves this particle to where you stand now."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to reposition here")
                    )
                    .build());

            inventory.setItem(32, new ItemBuilder(Material.WRITABLE_BOOK)
                    .name("&a&l" + SmallCapsUtil.toSmallCaps("save as preset"))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("saves all particle, pattern, rotation,"),
                            "&7" + SmallCapsUtil.toSmallCaps("color & timing settings for future reuse."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to save preset")
                    )
                    .build());

            inventory.setItem(34, new ItemBuilder(Material.BOOKSHELF)
                    .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("load preset"))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("apply any saved preset onto this particle"),
                            "&7" + SmallCapsUtil.toSmallCaps("while keeping its placed coordinates."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to browse presets")
                    )
                    .build());
        } else {
            int activeSpots = pm.getWorldEffectsForPreset(presetName).size();
            ParticlePresetManager.WorldPresetEffect selectedSpot =
                    worldEffectId != null ? pm.getWorldEffectById(worldEffectId) : null;

            List<String> foreverLore = new ArrayList<>();
            foreverLore.add("&7" + SmallCapsUtil.toSmallCaps("active forever spots") + ": "
                    + (activeSpots > 0 ? "&a" + activeSpots : "&80"));
            if (selectedSpot != null) {
                foreverLore.add("&7" + SmallCapsUtil.toSmallCaps("this spot") + ": &b" + selectedSpot.formatCoords());
                foreverLore.add("");
                foreverLore.add("&a▸ " + SmallCapsUtil.toSmallCaps("left-click: move this spot to me"));
                foreverLore.add("&b▸ " + SmallCapsUtil.toSmallCaps("right-click: place another forever spot"));
                foreverLore.add("&c▸ " + SmallCapsUtil.toSmallCaps("shift + right: remove this spot"));
            } else {
                foreverLore.add("&7" + SmallCapsUtil.toSmallCaps("places this preset in the world to run"));
                foreverLore.add("&7" + SmallCapsUtil.toSmallCaps("forever, even across server restarts."));
                foreverLore.add("");
                foreverLore.add("&a▸ " + SmallCapsUtil.toSmallCaps("left-click: place forever at me"));
                foreverLore.add("&e▸ " + SmallCapsUtil.toSmallCaps("right-click: remove nearest spot"));
                foreverLore.add("&c▸ " + SmallCapsUtil.toSmallCaps("shift + right: clear all spots"));
            }
            inventory.setItem(30, new ItemBuilder(activeSpots > 0 ? Material.BEACON : Material.ENDER_PEARL)
                    .name("&b&l" + SmallCapsUtil.toSmallCaps("last forever in world")
                            + " &7(" + activeSpots + ")")
                    .lore(foreverLore)
                    .glow(activeSpots > 0)
                    .build());

            inventory.setItem(32, new ItemBuilder(Material.AMETHYST_SHARD)
                    .name("&d&l" + SmallCapsUtil.toSmallCaps("get preset particle tool"))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("bound to") + ": &f" + presetName,
                            "&7" + SmallCapsUtil.toSmallCaps("left-click: place forever at spot."),
                            "&7" + SmallCapsUtil.toSmallCaps("right-click: edit nearest placed preset."),
                            "&7" + SmallCapsUtil.toSmallCaps("drop (q): vanishes instead of dropping."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to receive tool")
                    )
                    .glow(true)
                    .build());

            inventory.setItem(34, new ItemBuilder(Material.WRITABLE_BOOK)
                    .name("&a&l" + SmallCapsUtil.toSmallCaps("save copy as new preset"))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("duplicates this preset under a new name."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to save copy")
                    )
                    .build());
        }

        // Row 5 — X / Y / Z Axis Extends (Centered at Slot 40)
        inventory.setItem(40, new ItemBuilder(Material.PISTON)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("x / y / z extends") + ": &f" + fp.formatExtends())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("stretch or flatten this particle along"),
                        "&7" + SmallCapsUtil.toSmallCaps("x (width), y (height), and z (depth)."),
                        "&7" + SmallCapsUtil.toSmallCaps("includes 7 quick stretch presets & 2s preview!"),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open x / y / z extends gui")
                )
                .glow(fp.hasExtends())
                .build());

        // Row 6 — Bottom Actions: Back (45), Status (48), Preview 2s (49), Live/Presets (50), Delete (53)
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps(isPresetMode() ? "back to presets" : "back to particle list"))
                .build());

        inventory.setItem(48, new ItemBuilder(fp.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name((fp.isEnabled() ? "&a&l" : "&c&l") + SmallCapsUtil.toSmallCaps("status") + ": "
                        + (fp.isEnabled() ? "&a" + SmallCapsUtil.toSmallCaps("enabled") : "&c" + SmallCapsUtil.toSmallCaps("disabled")))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to toggle on or off."))
                .glow(fp.isEnabled())
                .build());

        inventory.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("preview particle (2s)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("pauses existing particles and spawns this"),
                        "&7" + SmallCapsUtil.toSmallCaps("particle live for 2 seconds, then reopens."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to preview")
                )
                .glow(true)
                .build());

        if (!isPresetMode()) {
            boolean liveVisible = plugin.getEditorManager().isEditorParticlesVisible(viewer.getUniqueId());
            inventory.setItem(50, new ItemBuilder(liveVisible ? Material.ENDER_EYE : Material.ENDER_PEARL)
                    .name((liveVisible ? "&a&l" : "&c&l") + SmallCapsUtil.toSmallCaps("live particles") + ": "
                            + (liveVisible ? "&a" + SmallCapsUtil.toSmallCaps("shown") : "&c" + SmallCapsUtil.toSmallCaps("hidden")))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("shows or hides existing frame particles"),
                            "&7" + SmallCapsUtil.toSmallCaps("while editing (auto-paused on preview)."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to " + (liveVisible ? "hide" : "show"))
                    )
                    .glow(liveVisible)
                    .build());
        } else {
            inventory.setItem(50, new ItemBuilder(Material.AMETHYST_CLUSTER)
                    .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("all presets studio"))
                    .lore("&7" + SmallCapsUtil.toSmallCaps("browse all saved particle presets."))
                    .build());
        }

        inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps(isPresetMode() ? "delete preset" : "delete particle"))
                .lore("&4" + SmallCapsUtil.toSmallCaps("shift + click to permanently delete"))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == 45) {
            clickSound();
            if (isPresetMode()) {
                ParticlePresetGui.openStandalone(plugin, viewer, 0);
            } else {
                ParticleListGui.open(plugin, viewer, animation, frameIndex, particleIndex / 21, returnToAnimationGui);
            }
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        FrameParticle fp = getParticle();
        if (fp == null) {
            if (isPresetMode()) {
                ParticlePresetGui.openStandalone(plugin, viewer, 0);
            } else {
                ParticleListGui.open(plugin, viewer, animation, frameIndex, 0, returnToAnimationGui);
            }
            return;
        }

        switch (slot) {
            case 0, 8 -> {
                int delta = (slot == 0) ? -1 : 1;
                if (isPresetMode()) {
                    List<String> names = plugin.getParticlePresetManager().getPresetNames();
                    if (names.size() > 1) {
                        int idx = names.indexOf(presetName);
                        int next = (Math.max(0, idx) + delta + names.size()) % names.size();
                        clickSound();
                        openPreset(plugin, viewer, names.get(next));
                    }
                } else {
                    AnimationFrame frame = animation.getFrame(frameIndex);
                    int total = frame != null ? frame.getParticles().size() : 0;
                    if (total > 1) {
                        int next = (particleIndex + delta + total) % total;
                        EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
                        if (session != null && session.animationName.equalsIgnoreCase(animation.getName())) {
                            session.lastParticleIndex = next;
                        }
                        clickSound();
                        open(plugin, viewer, animation, frameIndex, next, returnToAnimationGui);
                    }
                }
            }
            case 10 -> {
                clickSound();
                if (isPresetMode()) {
                    ParticlePickerGui.openForPreset(plugin, viewer, presetName, worldEffectId, ParticleCatalog.Category.ALL, 0);
                } else {
                    ParticlePickerGui.open(plugin, viewer, animation, frameIndex, particleIndex,
                            ParticleCatalog.Category.ALL, 0, returnToAnimationGui);
                }
            }
            case 12 -> {
                clickSound();
                ParticlePatternPickerGui.open(plugin, viewer, fp,
                        isPresetMode() ? null : animation.getName(),
                        getPreviewOrigin(fp),
                        fp.getPattern().ordinal() / 21,
                        chosen -> {
                            fp.setPattern(chosen);
                            saveOwner();
                            reopenSelf();
                        },
                        this::reopenSelf);
            }
            case 14 -> {
                clickSound();
                if (event.getClick() == ClickType.RIGHT) {
                    float[] sizes = {0.5f, 1.0f, 1.5f, 2.0f, 3.0f};
                    int next = 0;
                    for (int i = 0; i < sizes.length; i++) {
                        if (Math.abs(fp.getDustSize() - sizes[i]) < 0.1f) {
                            next = (i + 1) % sizes.length;
                            break;
                        }
                    }
                    fp.setDustSize(sizes[next]);
                    saveOwner();
                    render();
                } else {
                    openColorPicker(fp);
                }
            }
            case 16 -> {
                clickSound();
                openRadiusPicker(fp);
            }
            case 19 -> {
                clickSound();
                NumberPickerGui.open(plugin, viewer, "Particle Count", "particles", 1, 250, 5, 20,
                        List.of(
                                new NumberPickerGui.Preset(5, "5 (Light)", Material.COAL),
                                new NumberPickerGui.Preset(15, "15 (Normal)", Material.IRON_INGOT),
                                new NumberPickerGui.Preset(30, "30 (Rich)", Material.GOLD_INGOT),
                                new NumberPickerGui.Preset(60, "60 (Dense)", Material.DIAMOND),
                                new NumberPickerGui.Preset(100, "100 (Heavy)", Material.EMERALD),
                                new NumberPickerGui.Preset(160, "160 (Epic)", Material.NETHER_STAR)
                        ),
                        fp::getCount,
                        val -> {
                            fp.setCount(val);
                            saveOwner();
                        },
                        this::reopenSelf);
            }
            case 21 -> {
                clickSound();
                openSpeedPicker(fp);
            }
            case 23 -> {
                clickSound();
                String foreverLabel = isPresetMode() ? "Forever / Full (-1)" : "Full Frame (-1)";
                NumberPickerGui.open(plugin, viewer, "Particle Duration (Ticks)", "ticks", -1, 12000, 4, 20,
                        List.of(
                                new NumberPickerGui.Preset(-1, foreverLabel, Material.NETHER_STAR),
                                new NumberPickerGui.Preset(0, "1-Time Burst (0)", Material.FIREWORK_STAR),
                                new NumberPickerGui.Preset(10, "0.5s (10t)", Material.SUGAR),
                                new NumberPickerGui.Preset(20, "1s (20t)", Material.CLOCK),
                                new NumberPickerGui.Preset(40, "2s (40t)", Material.CLOCK),
                                new NumberPickerGui.Preset(60, "3s (60t)", Material.REPEATER),
                                new NumberPickerGui.Preset(100, "5s (100t)", Material.REPEATER),
                                new NumberPickerGui.Preset(200, "10s (200t)", Material.COMPARATOR)
                        ),
                        fp::getDurationTicks,
                        val -> {
                            fp.setDurationTicks(val);
                            saveOwner();
                        },
                        this::reopenSelf);
            }
            case 25 -> {
                clickSound();
                NumberPickerGui.open(plugin, viewer, "Particle Delay (Ticks)", "ticks", 0, 12000, 1, 20,
                        List.of(
                                new NumberPickerGui.Preset(0, "Instant (0t)", Material.LIME_DYE),
                                new NumberPickerGui.Preset(5, "0.25s (5t)", Material.SUGAR),
                                new NumberPickerGui.Preset(10, "0.5s (10t)", Material.CLOCK),
                                new NumberPickerGui.Preset(20, "1s (20t)", Material.CLOCK),
                                new NumberPickerGui.Preset(40, "2s (40t)", Material.REPEATER),
                                new NumberPickerGui.Preset(100, "5s (100t)", Material.COMPARATOR)
                        ),
                        fp::getDelayTicks,
                        val -> {
                            fp.setDelayTicks(val);
                            saveOwner();
                        },
                        this::reopenSelf);
            }
            case 28 -> {
                clickSound();
                if (isPresetMode()) {
                    ParticleRotationGui.openPreset(plugin, viewer, presetName, worldEffectId);
                } else {
                    ParticleRotationGui.open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
                }
            }
            case 30 -> {
                if (!isPresetMode()) {
                    Location loc = viewer.getLocation().clone().add(0, 1.0, 0);
                    fp.setFromWorldLocation(animation.getRegion(), loc);
                    saveOwner();
                    fp.spawnAtForPlayer(viewer, loc);
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.4f);
                    render();
                } else {
                    handleWorldPlacementClick(event.getClick(), fp);
                }
            }
            case 32 -> {
                if (!isPresetMode()) {
                    promptSaveAsPreset(fp);
                } else {
                    plugin.getEditorManager().givePresetParticleTool(viewer, presetName);
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
                    plugin.getMessageManager().send(viewer, "particle.preset-tool-given", "%preset%", presetName);
                    viewer.closeInventory();
                }
            }
            case 34 -> {
                clickSound();
                if (isPresetMode()) {
                    promptSaveAsPreset(fp);
                } else {
                    ParticlePresetGui.openForFrame(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui, 0);
                }
            }
            case 40 -> {
                clickSound();
                if (isPresetMode()) {
                    ParticleExtendsGui.openPreset(plugin, viewer, presetName, worldEffectId);
                } else {
                    ParticleExtendsGui.open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
                }
            }
            case 48 -> {
                fp.setEnabled(!fp.isEnabled());
                saveOwner();
                clickSound();
                render();
            }
            case 49 -> {
                Location origin = getPreviewOrigin(fp);
                plugin.getMessageManager().send(viewer, "particle.previewed",
                        "%particle%", ParticleCatalog.formatName(fp.getParticleKey()));
                fp.previewForTwoSeconds(plugin, viewer,
                        isPresetMode() ? null : animation.getName(),
                        origin, this::reopenSelf);
            }
            case 50 -> {
                clickSound();
                if (!isPresetMode()) {
                    plugin.getEditorManager().toggleEditorParticlesVisible(viewer.getUniqueId());
                    render();
                } else {
                    ParticlePresetGui.openStandalone(plugin, viewer, 0);
                }
            }
            case 53 -> {
                if (!event.isShiftClick()) return;
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                if (isPresetMode()) {
                    plugin.getParticlePresetManager().deletePreset(presetName);
                    plugin.getMessageManager().send(viewer, "particle.preset-deleted", "%name%", presetName);
                    ParticlePresetGui.openStandalone(plugin, viewer, 0);
                } else {
                    AnimationFrame frame = animation.getFrame(frameIndex);
                    if (frame != null) frame.removeParticle(particleIndex);
                    saveOwner();
                    ParticleListGui.open(plugin, viewer, animation, frameIndex, 0, returnToAnimationGui);
                }
            }
            default -> {
            }
        }
    }

    private void handleWorldPlacementClick(ClickType click, FrameParticle fp) {
        ParticlePresetManager pm = plugin.getParticlePresetManager();
        Location loc = viewer.getLocation().clone().add(0, 1.0, 0);
        ParticlePresetManager.WorldPresetEffect selectedSpot =
                worldEffectId != null ? pm.getWorldEffectById(worldEffectId) : null;

        if (selectedSpot != null) {
            if (click == ClickType.SHIFT_RIGHT) {
                pm.removeWorldEffect(selectedSpot.getId());
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                plugin.getMessageManager().send(viewer, "particle.preset-world-removed", "%name%", presetName);
                openPreset(plugin, viewer, presetName);
                return;
            }
            if (click == ClickType.RIGHT) {
                ParticlePresetManager.WorldPresetEffect placed = pm.placeWorldEffect(presetName, loc);
                if (placed != null) {
                    fp.spawnAt(loc);
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
                    plugin.getMessageManager().send(viewer, "particle.preset-placed-forever",
                            "%name%", presetName, "%coords%", placed.formatCoords());
                    render();
                }
                return;
            }
            // Left-Click: Move selected spot to player
            pm.moveWorldEffect(selectedSpot.getId(), loc);
            fp.spawnAt(loc);
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.4f);
            plugin.getMessageManager().send(viewer, "particle.preset-world-moved",
                    "%name%", presetName, "%coords%", selectedSpot.formatCoords());
            render();
        } else {
            if (click == ClickType.SHIFT_RIGHT) {
                int removed = pm.removeAllWorldEffectsForPreset(presetName);
                if (removed > 0) {
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.0f);
                    plugin.getMessageManager().send(viewer, "particle.preset-world-cleared",
                            "%count%", String.valueOf(removed), "%name%", presetName);
                    render();
                }
                return;
            }
            if (click == ClickType.RIGHT) {
                ParticlePresetManager.WorldPresetEffect nearest =
                        pm.findNearestWorldEffectForPreset(presetName, viewer.getLocation(), 24.0);
                if (nearest != null) {
                    pm.removeWorldEffect(nearest.getId());
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    plugin.getMessageManager().send(viewer, "particle.preset-world-removed", "%name%", presetName);
                    render();
                } else {
                    plugin.getMessageManager().send(viewer, "particle.preset-none-nearby");
                }
                return;
            }
            // Left-Click: Place forever at player location
            ParticlePresetManager.WorldPresetEffect placed = pm.placeWorldEffect(presetName, loc);
            if (placed != null) {
                fp.spawnAt(loc);
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
                plugin.getMessageManager().send(viewer, "particle.preset-placed-forever",
                        "%name%", presetName, "%coords%", placed.formatCoords());
                render();
            }
        }
    }

    private void promptSaveAsPreset(FrameParticle fp) {
        viewer.closeInventory();
        plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "particle preset name");
        plugin.getChatInputManager().requestInput(viewer, rawName -> {
            String savedKey = plugin.getParticlePresetManager().savePreset(rawName, fp);
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
            plugin.getMessageManager().send(viewer, "particle.preset-saved", "%name%", savedKey);
            reopenSelf();
        }, this::reopenSelf);
    }

    private void openRadiusPicker(FrameParticle fp) {
        double[] values = {0.5, 1.0, 1.5, 2.0, 3.0, 4.0, 6.0, 8.0, 12.0};
        Material[] icons = {
                Material.GOLD_NUGGET, Material.IRON_NUGGET, Material.SNOWBALL,
                Material.SLIME_BALL, Material.ENDER_PEARL, Material.HEART_OF_THE_SEA,
                Material.MAGMA_CREAM, Material.FIRE_CHARGE, Material.NETHER_STAR
        };
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            double v = values[i];
            options.add(new OptionPickerGui.OptionEntry(
                    icons[i],
                    String.format("%.1f Blocks", v),
                    List.of("&7Sets pattern radius / beam length to " + v + "."),
                    Math.abs(fp.getRadius() - v) < 0.05,
                    () -> {
                        fp.setRadius(v);
                        saveOwner();
                        reopenSelf();
                    }));
        }
        OptionPickerGui.open(viewer, "Select Pattern Size", options, this::reopenSelf);
    }

    private void openSpeedPicker(FrameParticle fp) {
        double[] speeds = {0.0, 0.02, 0.05, 0.1, 0.2, 0.4, 0.8};
        String[] labels = {"0.00 (Still)", "0.02 (Gentle)", "0.05 (Slow)", "0.10 (Normal)", "0.20 (Fast)", "0.40 (Burst)", "0.80 (Hyper)"};
        Material[] icons = {Material.SOUL_SAND, Material.FEATHER, Material.SUGAR, Material.RABBIT_FOOT, Material.BLAZE_POWDER, Material.FIREWORK_ROCKET, Material.WIND_CHARGE};
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (int i = 0; i < speeds.length; i++) {
            double s = speeds[i];
            options.add(new OptionPickerGui.OptionEntry(
                    icons[i],
                    labels[i],
                    List.of("&7Sets particle velocity to " + s + "."),
                    Math.abs(fp.getSpeed() - s) < 0.005,
                    () -> {
                        fp.setSpeed(s);
                        saveOwner();
                        reopenSelf();
                    }));
        }
        OptionPickerGui.open(viewer, "Select Particle Speed", options, this::reopenSelf);
    }

    private void openColorPicker(FrameParticle fp) {
        String[][] presets = {
                {"Purple (#9B5DE5)", "#9B5DE5", "PURPLE_DYE"},
                {"Red (#FF3B30)", "#FF3B30", "RED_DYE"},
                {"Orange (#FF9500)", "#FF9500", "ORANGE_DYE"},
                {"Gold (#FFD60A)", "#FFD60A", "YELLOW_DYE"},
                {"Lime (#34C759)", "#34C759", "LIME_DYE"},
                {"Cyan (#00E5FF)", "#00E5FF", "CYAN_DYE"},
                {"Blue (#0A84FF)", "#0A84FF", "BLUE_DYE"},
                {"Pink (#FF2D55)", "#FF2D55", "PINK_DYE"},
                {"White (#FFFFFF)", "#FFFFFF", "WHITE_DYE"},
                {"Black (#111111)", "#111111", "BLACK_DYE"}
        };
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (String[] row : presets) {
            String hex = row[1];
            Material mat = Material.matchMaterial(row[2]);
            options.add(new OptionPickerGui.OptionEntry(
                    mat != null ? mat : Material.REDSTONE,
                    row[0],
                    List.of("&7Applies RGB hex color " + hex + "."),
                    fp.getColorHex().equalsIgnoreCase(hex),
                    () -> {
                        fp.setColorHex(hex);
                        saveOwner();
                        reopenSelf();
                    }));
        }
        options.add(new OptionPickerGui.OptionEntry(
                Material.NAME_TAG,
                "Custom Hex via Chat",
                List.of("&7Type any #RRGGBB hex color in chat."),
                false,
                () -> {
                    viewer.closeInventory();
                    plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "hex color (e.g. #00FFAA)");
                    plugin.getChatInputManager().requestInput(viewer, input -> {
                        fp.setColorHex(input);
                        saveOwner();
                        reopenSelf();
                    }, this::reopenSelf);
                }));
        OptionPickerGui.open(viewer, "Select Particle Color", options, this::reopenSelf);
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
