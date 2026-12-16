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
 * Dedicated 54-slot 3D Particle Pattern Rotation GUI with Pitch (X), Yaw (Y), Roll (Z) step controls,
 * 7 quick rotation presets, live particle visibility toggle, and 2-second isolated preview.
 */
public final class ParticleRotationGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final int particleIndex;
    private final boolean returnToAnimationGui;
    private final String presetName;
    private final String worldEffectId;
    private final Inventory inventory;

    public ParticleRotationGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
                               int frameIndex, int particleIndex, boolean returnToAnimationGui) {
        this(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui, null, null);
    }

    public ParticleRotationGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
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
        String rotTitle = presetName != null
                ? SmallCapsUtil.toSmallCaps("preset rotation") + ": &f" + presetName
                : SmallCapsUtil.toSmallCaps("pattern rotation #" + (particleIndex + 1));
        this.inventory = Bukkit.createInventory(this, 54, ColorUtil.colorize("&#9B5DE5&l" + rotTitle));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation,
                            int frameIndex, int particleIndex, boolean returnToAnimationGui) {
        if (resolveParticle(animation, frameIndex, particleIndex) == null) {
            ParticleListGui.open(plugin, player, animation, frameIndex, 0, returnToAnimationGui);
            return;
        }
        ParticleRotationGui gui = new ParticleRotationGui(plugin, player, animation, frameIndex, particleIndex, returnToAnimationGui, null, null);
        player.openInventory(gui.getInventory());
    }

    public static void openPreset(UltimateBlockAnimation plugin, Player player, String presetName) {
        openPreset(plugin, player, presetName, null);
    }

    public static void openPreset(UltimateBlockAnimation plugin, Player player, String presetName, String worldEffectId) {
        if (plugin.getParticlePresetManager().getPreset(presetName) == null) {
            ParticlePresetGui.openStandalone(plugin, player, 0);
            return;
        }
        ParticleRotationGui gui = new ParticleRotationGui(plugin, player, null, -1, -1, false, presetName, worldEffectId);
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
        inventory.setItem(4, new ItemBuilder(fp.getPattern().getIcon())
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("3d pattern rotation"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("pattern") + ": &b" + fp.getPattern().getDisplayName(),
                        "&7" + SmallCapsUtil.toSmallCaps("pitch (x)") + ": &f" + formatDeg(fp.getRotX()),
                        "&7" + SmallCapsUtil.toSmallCaps("yaw (y)") + ": &f" + formatDeg(fp.getRotY()),
                        "&7" + SmallCapsUtil.toSmallCaps("roll (z)") + ": &f" + formatDeg(fp.getRotZ()),
                        "",
                        "&8" + SmallCapsUtil.toSmallCaps("use presets below or fine-tune each axis.")
                )
                .glow(fp.hasRotation())
                .hideFlags()
                .build());

        // Row 2: Pitch (X-axis tilt)
        renderAxisRow(10, "pitch (x-tilt)", fp.getRotX(), Material.COMPASS);
        // Row 3: Yaw (Y-axis spin)
        renderAxisRow(19, "yaw (y-spin)", fp.getRotY(), Material.CLOCK);
        // Row 4: Roll (Z-axis tilt)
        renderAxisRow(28, "roll (z-tilt)", fp.getRotZ(), Material.RECOVERY_COMPASS);

        // Row 5 (Slots 37..43): 7 Rotation Presets
        setPreset(37, Material.SMOOTH_STONE_SLAB, "flat / default", "0° / 0° / 0°",
                fp, 0f, 0f, 0f);
        setPreset(38, Material.IRON_BARS, "upright north / south", "90° / 0° / 0° — stands flat shapes vertically",
                fp, 90f, 0f, 0f);
        setPreset(39, Material.OAK_FENCE, "upright east / west", "90° / 90° / 0° — stands shapes facing east/west",
                fp, 90f, 90f, 0f);
        setPreset(40, Material.STONE_STAIRS, "45° diagonal tilt", "45° / 0° / 0° — angled half-tilt",
                fp, 45f, 0f, 0f);
        setPreset(41, Material.PRISMARINE_STAIRS, "45° diamond angle", "45° / 45° / 0° — tilted & spun diagonally",
                fp, 45f, 45f, 0f);
        setPreset(42, Material.HOPPER, "upside-down", "180° / 0° / 0° — flips cones, hearts, & spirals",
                fp, 180f, 0f, 0f);

        inventory.setItem(43, new ItemBuilder(Material.PLAYER_HEAD)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("match my facing"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("left-click: match your yaw (spin)."),
                        "&7" + SmallCapsUtil.toSmallCaps("shift+click: match your yaw + pitch."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to align with you")
                )
                .build());

        // Bottom Row
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to particle editor"))
                .build());

        inventory.setItem(47, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("reset rotation"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("resets pitch, yaw, and roll to 0°."))
                .build());

        inventory.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("preview rotation (2s)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("pauses other particles and shows this"),
                        "&7" + SmallCapsUtil.toSmallCaps("rotated pattern live for 2 seconds,"),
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

    private void renderAxisRow(int startSlot, String label, float currentDeg, Material centerIcon) {
        inventory.setItem(startSlot, stepButton(Material.RED_DYE, "&c-90°", label));
        inventory.setItem(startSlot + 1, stepButton(Material.ORANGE_DYE, "&6-45°", label));
        inventory.setItem(startSlot + 2, stepButton(Material.YELLOW_DYE, "&e-15°", label));
        inventory.setItem(startSlot + 3, new ItemBuilder(centerIcon)
                .name("&b&l" + SmallCapsUtil.toSmallCaps(label) + ": &f" + formatDeg(currentDeg))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to reset this axis to 0°."))
                .glow(Math.abs(currentDeg) > 0.01f)
                .build());
        inventory.setItem(startSlot + 4, stepButton(Material.LIME_DYE, "&a+15°", label));
        inventory.setItem(startSlot + 5, stepButton(Material.GREEN_DYE, "&2+45°", label));
        inventory.setItem(startSlot + 6, stepButton(Material.CYAN_DYE, "&b+90°", label));
    }

    private ItemStack stepButton(Material mat, String deltaLabel, String axisLabel) {
        return new ItemBuilder(mat)
                .name(deltaLabel + " &7" + SmallCapsUtil.toSmallCaps(axisLabel))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to adjust rotation."))
                .build();
    }

    private void setPreset(int slot, Material icon, String title, String desc,
                           FrameParticle fp, float px, float py, float pz) {
        boolean active = Math.abs(fp.getRotX() - px) < 0.5f
                && Math.abs(fp.getRotY() - py) < 0.5f
                && Math.abs(fp.getRotZ() - pz) < 0.5f;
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

    private String formatDeg(float deg) {
        return String.format("%.0f°", deg);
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
            // Pitch (X)
            case 10 -> adjust(fp, -90f, 0f, 0f);
            case 11 -> adjust(fp, -45f, 0f, 0f);
            case 12 -> adjust(fp, -15f, 0f, 0f);
            case 13 -> setExact(fp, 0f, fp.getRotY(), fp.getRotZ());
            case 14 -> adjust(fp, 15f, 0f, 0f);
            case 15 -> adjust(fp, 45f, 0f, 0f);
            case 16 -> adjust(fp, 90f, 0f, 0f);

            // Yaw (Y)
            case 19 -> adjust(fp, 0f, -90f, 0f);
            case 20 -> adjust(fp, 0f, -45f, 0f);
            case 21 -> adjust(fp, 0f, -15f, 0f);
            case 22 -> setExact(fp, fp.getRotX(), 0f, fp.getRotZ());
            case 23 -> adjust(fp, 0f, 15f, 0f);
            case 24 -> adjust(fp, 0f, 45f, 0f);
            case 25 -> adjust(fp, 0f, 90f, 0f);

            // Roll (Z)
            case 28 -> adjust(fp, 0f, 0f, -90f);
            case 29 -> adjust(fp, 0f, 0f, -45f);
            case 30 -> adjust(fp, 0f, 0f, -15f);
            case 31 -> setExact(fp, fp.getRotX(), fp.getRotY(), 0f);
            case 32 -> adjust(fp, 0f, 0f, 15f);
            case 33 -> adjust(fp, 0f, 0f, 45f);
            case 34 -> adjust(fp, 0f, 0f, 90f);

            // Presets
            case 37, 47 -> setExact(fp, 0f, 0f, 0f);
            case 38 -> setExact(fp, 90f, 0f, 0f);
            case 39 -> setExact(fp, 90f, 90f, 0f);
            case 40 -> setExact(fp, 45f, 0f, 0f);
            case 41 -> setExact(fp, 45f, 45f, 0f);
            case 42 -> setExact(fp, 180f, 0f, 0f);
            case 43 -> {
                float snapYaw = Math.round(viewer.getLocation().getYaw() / 15.0f) * 15.0f;
                float snapPitch = event.isShiftClick()
                        ? Math.round(viewer.getLocation().getPitch() / 15.0f) * 15.0f
                        : fp.getRotX();
                setExact(fp, snapPitch, snapYaw, 0f);
            }
            case 49 -> {
                Location pLoc = getPreviewOrigin(fp);
                if (pLoc != null) {
                    plugin.getMessageManager().send(viewer, "particle.previewed",
                            "%particle%", ParticleCatalog.formatName(fp.getParticleKey()));
                    fp.previewForTwoSeconds(plugin, viewer,
                            presetName == null && animation != null ? animation.getName() : null,
                            pLoc,
                            () -> {
                                if (presetName != null) {
                                    openPreset(plugin, viewer, presetName, worldEffectId);
                                } else {
                                    open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
                                }
                            });
                }
            }
            case 51 -> {
                if (presetName == null) {
                    plugin.getEditorManager().toggleEditorParticlesVisible(viewer.getUniqueId());
                    clickSound();
                    render();
                }
            }
            default -> {
            }
        }
    }

    private void adjust(FrameParticle fp, float dx, float dy, float dz) {
        setExact(fp, fp.getRotX() + dx, fp.getRotY() + dy, fp.getRotZ() + dz);
    }

    private void setExact(FrameParticle fp, float rx, float ry, float rz) {
        fp.setRotX(rx);
        fp.setRotY(ry);
        fp.setRotZ(rz);
        if (presetName != null) {
            plugin.getParticlePresetManager().save();
        } else if (animation != null) {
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
