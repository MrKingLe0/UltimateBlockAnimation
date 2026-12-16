package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Live Rotation (Yaw / Pitch / Face Me) & Fine Position Nudge GUI for entities inside an animation frame.
 */
public final class EntityRotationGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final Entity target;
    private final Inventory inventory;

    public EntityRotationGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, Entity target) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.target = target;
        this.inventory = Bukkit.createInventory(this, 45,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("rotation & position")));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, Entity target) {
        if (target == null || !target.isValid()) {
            player.closeInventory();
            return;
        }
        EntityRotationGui gui = new EntityRotationGui(plugin, player, animation, target);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.ORANGE_STAINED_GLASS_PANE);

        Location loc = target.getLocation();
        float yaw = normalizeYaw(loc.getYaw());
        float pitch = loc.getPitch();

        // Slot 4: Current Transform Readout
        inventory.setItem(4, new ItemBuilder(Material.COMPASS)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("current transform"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("yaw") + ": &e" + String.format("%.1f°", yaw)
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("pitch") + ": &b" + String.format("%.1f°", pitch),
                        "&7X: &f" + String.format("%.2f", loc.getX())
                                + " &7Y: &f" + String.format("%.2f", loc.getY())
                                + " &7Z: &f" + String.format("%.2f", loc.getZ())
                )
                .glow(true)
                .build());

        // Row 2: Yaw Controls
        inventory.setItem(10, new ItemBuilder(Material.RED_CONCRETE)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("yaw -45°"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("shift-click: -90°"))
                .build());

        inventory.setItem(11, new ItemBuilder(Material.ORANGE_CONCRETE)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("yaw -15°"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("shift-click: -5°"))
                .build());

        inventory.setItem(12, new ItemBuilder(Material.ENDER_EYE)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("face me"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("rotates entity to look directly at you."))
                .glow(true)
                .build());

        inventory.setItem(13, new ItemBuilder(Material.SPYGLASS)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("match my direction"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("copies your exact yaw & pitch."))
                .build());

        inventory.setItem(14, new ItemBuilder(Material.CLOCK)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("pitch") + ": &f" + String.format("%.1f°", pitch))
                .lore(
                        "&a" + SmallCapsUtil.toSmallCaps("left-click") + ": &f+15° (look down)",
                        "&c" + SmallCapsUtil.toSmallCaps("right-click") + ": &f-15° (look up)",
                        "&e" + SmallCapsUtil.toSmallCaps("shift-click") + ": &f0° (level)"
                )
                .build());

        inventory.setItem(15, new ItemBuilder(Material.LIME_CONCRETE)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("yaw +15°"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("shift-click: +5°"))
                .build());

        inventory.setItem(16, new ItemBuilder(Material.GREEN_CONCRETE)
                .name("&2&l" + SmallCapsUtil.toSmallCaps("yaw +45°"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("shift-click: +90°"))
                .build());

        // Row 3: Fine Position Nudge
        inventory.setItem(19, new ItemBuilder(Material.RED_WOOL)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("nudge x"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current x") + ": &f" + String.format("%.2f", loc.getX()),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+0.1  &c" + SmallCapsUtil.toSmallCaps("right") + ": &f-0.1",
                        "&e" + SmallCapsUtil.toSmallCaps("shift") + ": &f±0.5"
                )
                .build());

        inventory.setItem(21, new ItemBuilder(Material.LIME_WOOL)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("nudge y"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current y") + ": &f" + String.format("%.2f", loc.getY()),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+0.1  &c" + SmallCapsUtil.toSmallCaps("right") + ": &f-0.1",
                        "&e" + SmallCapsUtil.toSmallCaps("shift") + ": &f±0.5"
                )
                .build());

        inventory.setItem(23, new ItemBuilder(Material.BLUE_WOOL)
                .name("&9&l" + SmallCapsUtil.toSmallCaps("nudge z"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current z") + ": &f" + String.format("%.2f", loc.getZ()),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+0.1  &c" + SmallCapsUtil.toSmallCaps("right") + ": &f-0.1",
                        "&e" + SmallCapsUtil.toSmallCaps("shift") + ": &f±0.5"
                )
                .build());

        inventory.setItem(25, new ItemBuilder(Material.LODESTONE)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("center on block"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("snaps entity to block center (.5, y, .5)"))
                .build());

        // Bottom Row
        inventory.setItem(36, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to entity editor"))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!target.isValid()) {
            viewer.closeInventory();
            return;
        }
        int slot = event.getRawSlot();
        if (slot == 36) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            EntityEditorGui.open(plugin, viewer, animation, target);
            return;
        }

        Location loc = target.getLocation();
        switch (slot) {
            case 10 -> applyTransform(loc, loc.getYaw() - (event.isShiftClick() ? 90f : 45f), loc.getPitch());
            case 11 -> applyTransform(loc, loc.getYaw() - (event.isShiftClick() ? 5f : 15f), loc.getPitch());
            case 12 -> {
                Location eye = viewer.getEyeLocation();
                Location targetEye = target instanceof LivingEntity le ? le.getEyeLocation() : loc.clone().add(0, 1.0, 0);
                org.bukkit.util.Vector dir = eye.toVector().subtract(targetEye.toVector());
                Location look = loc.clone().setDirection(dir);
                applyTransform(loc, look.getYaw(), look.getPitch());
            }
            case 13 -> applyTransform(loc, viewer.getLocation().getYaw(), viewer.getLocation().getPitch());
            case 14 -> {
                float nextPitch = event.isShiftClick() ? 0f : (loc.getPitch() + (event.isRightClick() ? -15f : 15f));
                nextPitch = Math.max(-90f, Math.min(90f, nextPitch));
                applyTransform(loc, loc.getYaw(), nextPitch);
            }
            case 15 -> applyTransform(loc, loc.getYaw() + (event.isShiftClick() ? 5f : 15f), loc.getPitch());
            case 16 -> applyTransform(loc, loc.getYaw() + (event.isShiftClick() ? 90f : 45f), loc.getPitch());
            case 19 -> {
                double step = (event.isShiftClick() ? 0.5 : 0.1) * (event.isRightClick() ? -1 : 1);
                applyTransform(loc.clone().add(step, 0, 0), loc.getYaw(), loc.getPitch());
            }
            case 21 -> {
                double step = (event.isShiftClick() ? 0.5 : 0.1) * (event.isRightClick() ? -1 : 1);
                applyTransform(loc.clone().add(0, step, 0), loc.getYaw(), loc.getPitch());
            }
            case 23 -> {
                double step = (event.isShiftClick() ? 0.5 : 0.1) * (event.isRightClick() ? -1 : 1);
                applyTransform(loc.clone().add(0, 0, step), loc.getYaw(), loc.getPitch());
            }
            case 25 -> {
                Location centered = new Location(loc.getWorld(),
                        loc.getBlockX() + 0.5, loc.getBlockY(), loc.getBlockZ() + 0.5,
                        loc.getYaw(), loc.getPitch());
                applyTransform(centered, loc.getYaw(), loc.getPitch());
            }
            default -> {
                return;
            }
        }
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.25f);
        render();
    }

    private void applyTransform(Location dest, float yaw, float pitch) {
        Location next = dest.clone();
        next.setYaw(normalizeYaw(yaw));
        next.setPitch(Math.max(-90f, Math.min(90f, pitch)));
        target.teleport(next);
        target.setRotation(next.getYaw(), next.getPitch());
        if (target instanceof LivingEntity le) {
            le.setBodyYaw(next.getYaw());
        }
    }

    private static float normalizeYaw(float yaw) {
        float y = yaw % 360f;
        if (y > 180f) y -= 360f;
        if (y < -180f) y += 360f;
        return y;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
