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
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dedicated 54-slot X / Y / Z Axis Extends GUI for stretching or flattening any particle pattern
 * along X (Width), Y (Height), and Z (Depth) independently, with 7 quick stretch presets and 2s live preview.
 */
public final class ParticleExtendsGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final int particleIndex;
    private final boolean returnToAnimationGui;
    private final String presetName;
    private final String worldEffectId;
    private final Inventory inventory;

    public ParticleExtendsGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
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

        String title = presetName != null
                ? SmallCapsUtil.toSmallCaps("preset extends") + ": &f" + presetName
                : SmallCapsUtil.toSmallCaps("particle extends #" + (particleIndex + 1));
        this.inventory = Bukkit.createInventory(this, 54, ColorUtil.colorize("&#9B5DE5&l" + title));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation,
                            int frameIndex, int particleIndex, boolean returnToAnimationGui) {
        if (resolveParticle(animation, frameIndex, particleIndex) == null) {
            ParticleListGui.open(plugin, player, animation, frameIndex, 0, returnToAnimationGui);
            return;
        }
        ParticleExtendsGui gui = new ParticleExtendsGui(plugin, player, animation, frameIndex, particleIndex,
                returnToAnimationGui, null, null);
        player.openInventory(gui.getInventory());
    }

    public static void openPreset(UltimateBlockAnimation plugin, Player player, String presetName, String worldEffectId) {
        if (plugin.getParticlePresetManager().getPreset(presetName) == null) {
            ParticlePresetGui.openStandalone(plugin, player, 0);
            return;
        }
        ParticleExtendsGui gui = new ParticleExtendsGui(plugin, player, null, -1, -1, false, presetName, worldEffectId);
        player.openInventory(gui.getInventory());
    }

    private static FrameParticle resolveParticle(BlockAnimation animation, int frameIndex, int particleIndex) {
        if (animation == null) return null;
        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) return null;
        List<FrameParticle> list = frame.getParticles();
        if (particleIndex < 0 || particleIndex >= list.size()) return null;
        return list.get(particleIndex);
    }

    private FrameParticle getParticle() {
        if (presetName != null) {
            return plugin.getParticlePresetManager().getPreset(presetName);
        }
        return resolveParticle(animation, frameIndex, particleIndex);
    }

    private Location getPreviewOrigin(FrameParticle fp) {
        if (presetName != null) {
            ParticlePresetManager pm = plugin.getParticlePresetManager();
            ParticlePresetManager.WorldPresetEffect wpe = worldEffectId != null
                    ? pm.getWorldEffectById(worldEffectId)
                    : pm.findNearestWorldEffectForPreset(presetName, viewer.getLocation(), 32.0);
            if (wpe != null) {
                Location loc = wpe.toLocation();
                if (loc != null) return loc;
            }
        }
        if (presetName == null && animation != null) {
            Location loc = fp.toWorldLocation(animation.getRegion());
            if (loc != null) return loc;
        }
        return viewer.getLocation().clone().add(0, 1.2, 0);
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        FrameParticle fp = getParticle();
        if (fp == null) return;

        // Slot 4: Header
        inventory.setItem(4, new ItemBuilder(Material.PISTON)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("x / y / z axis extends"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("pattern") + ": &b" + fp.getPattern().getDisplayName(),
                        "&7" + SmallCapsUtil.toSmallCaps("extend x (width)") + ": &c" + formatScale(fp.getExtendX()),
                        "&7" + SmallCapsUtil.toSmallCaps("extend y (height)") + ": &a" + formatScale(fp.getExtendY()),
                        "&7" + SmallCapsUtil.toSmallCaps("extend z (depth)") + ": &b" + formatScale(fp.getExtendZ()),
                        "",
                        "&8" + SmallCapsUtil.toSmallCaps("range: 0.1x to 10.0x (1.0x = normal size).")
                )
                .glow(fp.hasExtends())
                .hideFlags()
                .build());

        // Row 2: X Extend (Width)
        renderAxisRow(10, "extend x (width)", fp.getExtendX(), Material.RED_CONCRETE);
        // Row 3: Y Extend (Height)
        renderAxisRow(19, "extend y (height)", fp.getExtendY(), Material.LIME_CONCRETE);
        // Row 4: Z Extend (Depth)
        renderAxisRow(28, "extend z (depth)", fp.getExtendZ(), Material.LIGHT_BLUE_CONCRETE);

        // Row 5 (Slots 37..43): 7 Quick Stretch Presets
        setPreset(37, Material.SMOOTH_STONE_SLAB, "normal (1x / 1x / 1x)", "Default balanced proportions",
                fp, 1.0, 1.0, 1.0);
        setPreset(38, Material.QUARTZ_PILLAR, "tall pillar (1x / 2.5x / 1x)", "Stretches height 2.5x taller",
                fp, 1.0, 2.5, 1.0);
        setPreset(39, Material.HEAVY_WEIGHTED_PRESSURE_PLATE, "flat wide (2x / 0.3x / 2x)", "Flattens vertically & widens X/Z",
                fp, 2.0, 0.3, 2.0);
        setPreset(40, Material.IRON_BARS, "wide wall x (2.5x / 1.5x / 0.5x)", "Wide along X-axis, slim along Z",
                fp, 2.5, 1.5, 0.5);
        setPreset(41, Material.OAK_FENCE, "wide wall z (0.5x / 1.5x / 2.5x)", "Wide along Z-axis, slim along X",
                fp, 0.5, 1.5, 2.5);
        setPreset(42, Material.DIAMOND_BLOCK, "giant 2x (2x / 2x / 2x)", "Doubles size on all 3 axes",
                fp, 2.0, 2.0, 2.0);
        setPreset(43, Material.AMETHYST_SHARD, "mini 0.5x (0.5x / 0.5x / 0.5x)", "Shrinks to half size on all axes",
                fp, 0.5, 0.5, 0.5);

        // Bottom Row
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to particle editor"))
                .build());

        inventory.setItem(47, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("reset extends"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("resets x, y, and z extends back to 1.0x."))
                .build());

        inventory.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("preview extends (2s)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("pauses other particles and shows this"),
                        "&7" + SmallCapsUtil.toSmallCaps("extended pattern live for 2 seconds,"),
                        "&7" + SmallCapsUtil.toSmallCaps("then reopens this menu automatically."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to preview")
                )
                .glow(true)
                .build());

        if (presetName == null) {
            boolean liveVisible = plugin.getEditorManager().isEditorParticlesVisible(viewer.getUniqueId());
            inventory.setItem(51, new ItemBuilder(liveVisible ? Material.ENDER_EYE : Material.ENDER_PEARL)
                    .name((liveVisible ? "&a&l" : "&c&l") + SmallCapsUtil.toSmallCaps("live particles") + ": "
                            + (liveVisible ? "&a" + SmallCapsUtil.toSmallCaps("shown") : "&c" + SmallCapsUtil.toSmallCaps("hidden")))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("shows or hides existing frame particles"),
                            "&7" + SmallCapsUtil.toSmallCaps("while editing."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to " + (liveVisible ? "hide" : "show"))
                    )
                    .glow(liveVisible)
                    .build());
        }
    }

    private void renderAxisRow(int startSlot, String label, double currentScale, Material centerIcon) {
        inventory.setItem(startSlot, stepButton(Material.RED_DYE, "&c-1.0x", label));
        inventory.setItem(startSlot + 1, stepButton(Material.ORANGE_DYE, "&6-0.5x", label));
        inventory.setItem(startSlot + 2, stepButton(Material.YELLOW_DYE, "&e-0.1x", label));
        inventory.setItem(startSlot + 3, new ItemBuilder(centerIcon)
                .name("&b&l" + SmallCapsUtil.toSmallCaps(label) + ": &f" + formatScale(currentScale))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to reset this axis to 1.0x."))
                .glow(Math.abs(currentScale - 1.0) > 0.01)
                .build());
        inventory.setItem(startSlot + 4, stepButton(Material.LIME_DYE, "&a+0.1x", label));
        inventory.setItem(startSlot + 5, stepButton(Material.GREEN_DYE, "&2+0.5x", label));
        inventory.setItem(startSlot + 6, stepButton(Material.CYAN_DYE, "&b+1.0x", label));
    }

    private ItemStack stepButton(Material mat, String deltaLabel, String axisLabel) {
        return new ItemBuilder(mat)
                .name(deltaLabel + " &7" + SmallCapsUtil.toSmallCaps(axisLabel))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to adjust axis extend."))
                .build();
    }

    private void setPreset(int slot, Material icon, String title, String desc,
                           FrameParticle fp, double ex, double ey, double ez) {
        boolean active = Math.abs(fp.getExtendX() - ex) < 0.05
                && Math.abs(fp.getExtendY() - ey) < 0.05
                && Math.abs(fp.getExtendZ() - ez) < 0.05;
        inventory.setItem(slot, new ItemBuilder(icon)
                .name((active ? "&a&l" : "&e&l") + SmallCapsUtil.toSmallCaps(title))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps(desc),
                        "",
                        active ? "&a✔ " + SmallCapsUtil.toSmallCaps("active preset")
                               : "&e▸ " + SmallCapsUtil.toSmallCaps("click to apply preset")
                )
                .glow(active)
                .hideFlags()
                .build());
    }

    private String formatScale(double scale) {
        return String.format("%.1fx", scale);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == 45) {
            clickSound();
            if (presetName != null) {
                ParticleEditGui.openPlacedPreset(plugin, viewer, presetName, worldEffectId);
            } else {
                ParticleEditGui.open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
            }
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        FrameParticle fp = getParticle();
        if (fp == null) {
            if (presetName != null) {
                ParticlePresetGui.openStandalone(plugin, viewer, 0);
            } else {
                ParticleListGui.open(plugin, viewer, animation, frameIndex, 0, returnToAnimationGui);
            }
            return;
        }

        switch (slot) {
            // X Extend
            case 10 -> adjust(fp, -1.0, 0.0, 0.0);
            case 11 -> adjust(fp, -0.5, 0.0, 0.0);
            case 12 -> adjust(fp, -0.1, 0.0, 0.0);
            case 13 -> setExact(fp, 1.0, fp.getExtendY(), fp.getExtendZ());
            case 14 -> adjust(fp, 0.1, 0.0, 0.0);
            case 15 -> adjust(fp, 0.5, 0.0, 0.0);
            case 16 -> adjust(fp, 1.0, 0.0, 0.0);

            // Y Extend
            case 19 -> adjust(fp, 0.0, -1.0, 0.0);
            case 20 -> adjust(fp, 0.0, -0.5, 0.0);
            case 21 -> adjust(fp, 0.0, -0.1, 0.0);
            case 22 -> setExact(fp, fp.getExtendX(), 1.0, fp.getExtendZ());
            case 23 -> adjust(fp, 0.0, 0.1, 0.0);
            case 24 -> adjust(fp, 0.0, 0.5, 0.0);
            case 25 -> adjust(fp, 0.0, 1.0, 0.0);

            // Z Extend
            case 28 -> adjust(fp, 0.0, 0.0, -1.0);
            case 29 -> adjust(fp, 0.0, 0.0, -0.5);
            case 30 -> adjust(fp, 0.0, 0.0, -0.1);
            case 31 -> setExact(fp, fp.getExtendX(), fp.getExtendY(), 1.0);
            case 32 -> adjust(fp, 0.0, 0.0, 0.1);
            case 33 -> adjust(fp, 0.0, 0.0, 0.5);
            case 34 -> adjust(fp, 0.0, 0.0, 1.0);

            // Presets
            case 37, 47 -> setExact(fp, 1.0, 1.0, 1.0);
            case 38 -> setExact(fp, 1.0, 2.5, 1.0);
            case 39 -> setExact(fp, 2.0, 0.3, 2.0);
            case 40 -> setExact(fp, 2.5, 1.5, 0.5);
            case 41 -> setExact(fp, 0.5, 1.5, 2.5);
            case 42 -> setExact(fp, 2.0, 2.0, 2.0);
            case 43 -> setExact(fp, 0.5, 0.5, 0.5);

            case 49 -> {
                Location origin = getPreviewOrigin(fp);
                plugin.getMessageManager().send(viewer, "particle.previewed",
                        "%particle%", ParticleCatalog.formatName(fp.getParticleKey()));
                fp.previewForTwoSeconds(plugin, viewer,
                        presetName != null ? null : animation.getName(),
                        origin, () -> {
                            if (presetName != null) {
                                openPreset(plugin, viewer, presetName, worldEffectId);
                            } else {
                                open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
                            }
                        });
            }
            case 51 -> {
                if (presetName == null) {
                    clickSound();
                    plugin.getEditorManager().toggleEditorParticlesVisible(viewer.getUniqueId());
                    render();
                }
            }
            default -> {
            }
        }
    }

    private void adjust(FrameParticle fp, double dx, double dy, double dz) {
        setExact(fp, fp.getExtendX() + dx, fp.getExtendY() + dy, fp.getExtendZ() + dz);
    }

    private void setExact(FrameParticle fp, double ex, double ey, double ez) {
        fp.setExtendX(ex);
        fp.setExtendY(ey);
        fp.setExtendZ(ez);
        if (presetName != null) {
            plugin.getParticlePresetManager().save();
        } else {
            plugin.getAnimationManager().save(animation);
        }
        clickSound();
        render();
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
