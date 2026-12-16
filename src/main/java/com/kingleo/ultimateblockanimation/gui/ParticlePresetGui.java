package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.ParticlePresetManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.ParticleCatalog;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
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
 * Paginated 54-slot Particle Presets Library & Standalone Particle Studio.
 * Works both outside animations (from /uba menu or /uba presets) and inside frames (apply/load preset).
 */
public final class ParticlePresetGui implements MenuHolder {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation targetAnim; // null when opened standalone from MainMenuGui
    private final int targetFrameIdx;
    private final int targetParticleIdx;     // >= 0 when replacing/applying to existing particle, -1 when adding new
    private final boolean returnToAnimationGui;
    private final int page;
    private final List<String> presetNames;
    private final Inventory inventory;

    public ParticlePresetGui(UltimateBlockAnimation plugin, Player viewer,
                             BlockAnimation targetAnim, int targetFrameIdx, int targetParticleIdx,
                             boolean returnToAnimationGui, int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.targetAnim = targetAnim;
        this.targetFrameIdx = targetFrameIdx;
        this.targetParticleIdx = targetParticleIdx;
        this.returnToAnimationGui = returnToAnimationGui;
        this.presetNames = plugin.getParticlePresetManager().getPresetNames();
        int totalPages = Math.max(1, (int) Math.ceil((double) presetNames.size() / GRID_SLOTS.length));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        String title = targetAnim == null
                ? SmallCapsUtil.toSmallCaps("particle presets studio")
                : SmallCapsUtil.toSmallCaps("load particle preset");
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + title + " &8(" + (this.page + 1) + "/" + totalPages + ")"));
        render();
    }

    public static void openStandalone(UltimateBlockAnimation plugin, Player player, int page) {
        ParticlePresetGui gui = new ParticlePresetGui(plugin, player, null, -1, -1, false, page);
        player.openInventory(gui.getInventory());
    }

    public static void openForFrame(UltimateBlockAnimation plugin, Player player, BlockAnimation anim,
                                    int frameIdx, int particleIdx, boolean returnToAnimationGui, int page) {
        ParticlePresetGui gui = new ParticlePresetGui(plugin, player, anim, frameIdx, particleIdx, returnToAnimationGui, page);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        int totalPages = Math.max(1, (int) Math.ceil((double) presetNames.size() / GRID_SLOTS.length));
        int start = page * GRID_SLOTS.length;
        int totalWorldSpots = plugin.getParticlePresetManager().getTotalWorldEffectsCount();

        inventory.setItem(4, new ItemBuilder(Material.AMETHYST_CLUSTER)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("particle presets") + " &7(" + presetNames.size() + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("create, edit, preview, and place forever"),
                        "&7" + SmallCapsUtil.toSmallCaps("particle effects in the world or animations."),
                        "&7" + SmallCapsUtil.toSmallCaps("active forever world spots") + ": &b" + totalWorldSpots
                )
                .glow(!presetNames.isEmpty())
                .build());

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            int slot = GRID_SLOTS[i];
            if (idx >= presetNames.size()) {
                inventory.setItem(slot, GuiStyle.emptySlotPane(
                        presetNames.isEmpty() && i == 10 ? "&8" + SmallCapsUtil.toSmallCaps("no presets saved yet") : " "));
                continue;
            }
            String pName = presetNames.get(idx);
            FrameParticle fp = plugin.getParticlePresetManager().getPreset(pName);
            if (fp == null) continue;

            int activeSpots = plugin.getParticlePresetManager().getWorldEffectsForPreset(pName).size();
            Material icon = ParticleCatalog.iconForKey(fp.getParticleKey());
            String actionLine = targetAnim != null
                    ? "&a▸ " + SmallCapsUtil.toSmallCaps("left-click: apply preset to frame")
                    : "&a▸ " + SmallCapsUtil.toSmallCaps("left-click: edit preset");
            String rightLine = targetAnim != null
                    ? "&e▸ " + SmallCapsUtil.toSmallCaps("right-click: edit preset")
                    : "&b▸ " + SmallCapsUtil.toSmallCaps("right-click: place forever at me");

            inventory.setItem(slot, new ItemBuilder(icon)
                    .name("&d&l" + pName)
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("particle") + ": &f" + ParticleCatalog.formatName(fp.getParticleKey()),
                            "&7" + SmallCapsUtil.toSmallCaps("pattern") + ": &b" + fp.getPattern().getDisplayName(),
                            "&7" + SmallCapsUtil.toSmallCaps("count") + ": &f" + fp.getCount()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("size") + ": &f" + String.format("%.1f", fp.getRadius())
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("rot") + ": &f" + fp.formatRotation(),
                            "&7" + SmallCapsUtil.toSmallCaps("forever world spots") + ": " + (activeSpots > 0 ? "&a" + activeSpots + " active" : "&80"),
                            "",
                            actionLine,
                            rightLine,
                            "&d▸ " + SmallCapsUtil.toSmallCaps("shift + left: preview 2s at me"),
                            "&c▸ " + SmallCapsUtil.toSmallCaps("shift + right: delete preset")
                    )
                    .glow(activeSpots > 0 || fp.isEnabled())
                    .hideFlags()
                    .build());
        }

        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back"))
                .build());

        if (page > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

        inventory.setItem(48, new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("get preset particle tool"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("left-click: place preset forever at your spot."),
                        "&7" + SmallCapsUtil.toSmallCaps("right-click: edit nearest placed preset."),
                        "&7" + SmallCapsUtil.toSmallCaps("shift + left: remove nearest placed preset."),
                        "&7" + SmallCapsUtil.toSmallCaps("drop (q): vanishes instead of dropping."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to receive tool")
                )
                .glow(true)
                .build());

        inventory.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&l+ " + SmallCapsUtil.toSmallCaps("create new preset"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("create and customize a brand-new"),
                        "&7" + SmallCapsUtil.toSmallCaps("particle preset outside any animation.")
                )
                .build());

        if (page + 1 < totalPages) {
            inventory.setItem(51, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e" + SmallCapsUtil.toSmallCaps("next page") + " »")
                    .build());
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == 45) {
            clickSound();
            goBack();
            return;
        }
        if (slot == 47 && page > 0) {
            clickSound();
            reopen(page - 1);
            return;
        }
        if (slot == 51) {
            int totalPages = Math.max(1, (int) Math.ceil((double) presetNames.size() / GRID_SLOTS.length));
            if (page + 1 < totalPages) {
                clickSound();
                reopen(page + 1);
            }
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        if (slot == 48) {
            String defaultPreset = presetNames.isEmpty() ? null : presetNames.get(0);
            plugin.getEditorManager().givePresetParticleTool(viewer, defaultPreset);
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
            plugin.getMessageManager().send(viewer, "particle.preset-tool-given",
                    "%preset%", defaultPreset != null ? defaultPreset : "any");
            viewer.closeInventory();
            return;
        }

        if (slot == 49) {
            viewer.closeInventory();
            plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "new particle preset name");
            plugin.getChatInputManager().requestInput(viewer, rawName -> {
                String savedKey = plugin.getParticlePresetManager().savePreset(rawName, new FrameParticle(0, 0, 0));
                plugin.getMessageManager().send(viewer, "particle.preset-saved", "%name%", savedKey);
                ParticleEditGui.openPreset(plugin, viewer, savedKey);
            }, () -> reopen(page));
            return;
        }

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                int idx = page * GRID_SLOTS.length + i;
                if (idx < 0 || idx >= presetNames.size()) return;
                String pName = presetNames.get(idx);
                FrameParticle preset = plugin.getParticlePresetManager().getPreset(pName);
                if (preset == null) return;

                ClickType click = event.getClick();
                if (click == ClickType.SHIFT_LEFT) {
                    Location loc = null;
                    if (targetAnim != null && targetParticleIdx >= 0) {
                        AnimationFrame f = targetAnim.getFrame(targetFrameIdx);
                        if (f != null && targetParticleIdx < f.getParticles().size()) {
                            loc = f.getParticles().get(targetParticleIdx).toWorldLocation(targetAnim.getRegion());
                        }
                    } else {
                        ParticlePresetManager.WorldPresetEffect near =
                                plugin.getParticlePresetManager().findNearestWorldEffectForPreset(pName, viewer.getLocation(), 32.0);
                        if (near != null) {
                            loc = near.toLocation();
                        }
                    }
                    if (loc == null) {
                        loc = viewer.getLocation().clone().add(0, 1.2, 0);
                    }
                    plugin.getMessageManager().send(viewer, "particle.previewed", "%particle%", pName);
                    preset.previewForTwoSeconds(plugin, viewer,
                            targetAnim != null ? targetAnim.getName() : null,
                            loc, () -> reopen(page));
                    return;
                }
                if (click == ClickType.SHIFT_RIGHT) {
                    plugin.getParticlePresetManager().deletePreset(pName);
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    plugin.getMessageManager().send(viewer, "particle.preset-deleted", "%name%", pName);
                    reopen(0);
                    return;
                }
                if (click == ClickType.RIGHT) {
                    if (targetAnim != null) {
                        clickSound();
                        ParticleEditGui.openPreset(plugin, viewer, pName);
                    } else {
                        Location loc = viewer.getLocation().clone().add(0, 1.0, 0);
                        ParticlePresetManager.WorldPresetEffect placed =
                                plugin.getParticlePresetManager().placeWorldEffect(pName, loc);
                        if (placed != null) {
                            preset.spawnAt(loc);
                            viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
                            plugin.getMessageManager().send(viewer, "particle.preset-placed-forever",
                                    "%name%", pName,
                                    "%coords%", placed.formatCoords());
                            render();
                        }
                    }
                    return;
                }

                // Left-Click
                if (targetAnim != null) {
                    applyPresetToFrame(pName, preset);
                } else {
                    clickSound();
                    ParticleEditGui.openPreset(plugin, viewer, pName);
                }
                return;
            }
        }
    }

    private void applyPresetToFrame(String presetName, FrameParticle preset) {
        AnimationFrame frame = targetAnim.getFrame(targetFrameIdx);
        if (frame == null) {
            goBack();
            return;
        }
        int finalIdx;
        if (targetParticleIdx >= 0 && targetParticleIdx < frame.getParticles().size()) {
            FrameParticle existing = frame.getParticles().get(targetParticleIdx);
            ParticlePresetManager.applyProperties(existing, preset);
            finalIdx = targetParticleIdx;
        } else {
            FrameParticle created = preset.copy();
            created.setFromWorldLocation(targetAnim.getRegion(), viewer.getLocation().clone().add(0, 1.0, 0));
            frame.addParticle(created);
            finalIdx = frame.getParticles().size() - 1;
        }
        plugin.getAnimationManager().save(targetAnim);
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
        plugin.getMessageManager().send(viewer, "particle.preset-loaded", "%name%", presetName);
        ParticleEditGui.open(plugin, viewer, targetAnim, targetFrameIdx, finalIdx, returnToAnimationGui);
    }

    private void goBack() {
        if (targetAnim == null) {
            MainMenuGui.open(plugin, viewer, 0);
        } else if (targetParticleIdx >= 0) {
            ParticleEditGui.open(plugin, viewer, targetAnim, targetFrameIdx, targetParticleIdx, returnToAnimationGui);
        } else {
            ParticleListGui.open(plugin, viewer, targetAnim, targetFrameIdx, 0, returnToAnimationGui);
        }
    }

    private void reopen(int newPage) {
        if (targetAnim == null) {
            openStandalone(plugin, viewer, newPage);
        } else {
            openForFrame(plugin, viewer, targetAnim, targetFrameIdx, targetParticleIdx, returnToAnimationGui, newPage);
        }
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
