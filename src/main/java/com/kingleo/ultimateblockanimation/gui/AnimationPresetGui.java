package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.AnimationManager;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.storage.AnimationStorage;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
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
 * Framed 54-slot GUI listing saved Animation Presets (presets/*.ubapack).
 * Selecting a preset launches interactive Placement Mode with a clickable Chat Controller.
 */
public final class AnimationPresetGui implements MenuHolder {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final List<AnimationStorage.PackInfo> presets;
    private final int page;
    private final Inventory inventory;

    public AnimationPresetGui(UltimateBlockAnimation plugin, Player viewer, int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.presets = plugin.getAnimationManager().listAnimationPresets();
        int totalPages = Math.max(1, (int) Math.ceil((double) presets.size() / GRID_SLOTS.length));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("animation presets")
                        + " &8(" + (this.page + 1) + "/" + totalPages + ")"));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, int page) {
        AnimationPresetGui gui = new AnimationPresetGui(plugin, player, page);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.MAGENTA_STAINED_GLASS_PANE);

        int totalPages = Math.max(1, (int) Math.ceil((double) presets.size() / GRID_SLOTS.length));
        int start = page * GRID_SLOTS.length;

        inventory.setItem(4, new ItemBuilder(Material.BOOKSHELF)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("animation presets library") + " &7(" + presets.size() + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("reusable animations saved from any editor."),
                        "&7" + SmallCapsUtil.toSmallCaps("placing opens a live ghost preview & chat"),
                        "&7" + SmallCapsUtil.toSmallCaps("controller to nudge +/- 1 block before confirm!")
                )
                .glow(!presets.isEmpty())
                .build());

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            int slot = GRID_SLOTS[i];
            if (idx >= presets.size()) {
                inventory.setItem(slot, GuiStyle.emptySlotPane(
                        presets.isEmpty() && i == 10 ? "&8" + SmallCapsUtil.toSmallCaps("no animation presets saved yet") : " "));
                continue;
            }
            AnimationStorage.PackInfo info = presets.get(idx);
            String sizeKb = String.format("%.1f KB", Math.max(0.1, info.fileSizeBytes() / 1024.0));
            inventory.setItem(slot, new ItemBuilder(Material.STRUCTURE_BLOCK)
                    .name("&d&l" + info.animationName())
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("frames") + ": &e" + info.frameCount()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("size") + ": &f"
                                    + info.width() + "x" + info.height() + "x" + info.length(),
                            "&7" + SmallCapsUtil.toSmallCaps("file size") + ": &b" + sizeKb,
                            "",
                            "&a▸ " + SmallCapsUtil.toSmallCaps("left-click: place at my position (chat controller)"),
                            "&e▸ " + SmallCapsUtil.toSmallCaps("right-click: place at pos1 (chat controller)"),
                            "&b▸ " + SmallCapsUtil.toSmallCaps("shift + left: place at original coords"),
                            "&c▸ " + SmallCapsUtil.toSmallCaps("shift + right: delete preset")
                    )
                    .glow(true)
                    .build());
        }

        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to main menu"))
                .build());

        if (page > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

        inventory.setItem(49, new ItemBuilder(Material.SUNFLOWER)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("refresh presets"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("re-scans the presets/ folder."))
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
            MainMenuGui.open(plugin, viewer, 0);
            return;
        }
        if (slot == 47 && page > 0) {
            clickSound();
            open(plugin, viewer, page - 1);
            return;
        }
        if (slot == 49) {
            clickSound();
            open(plugin, viewer, page);
            return;
        }
        if (slot == 51) {
            int totalPages = Math.max(1, (int) Math.ceil((double) presets.size() / GRID_SLOTS.length));
            if (page + 1 < totalPages) {
                clickSound();
                open(plugin, viewer, page + 1);
            }
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                int idx = page * GRID_SLOTS.length + i;
                if (idx < 0 || idx >= presets.size()) return;
                AnimationStorage.PackInfo info = presets.get(idx);

                if (event.getClick() == ClickType.SHIFT_RIGHT) {
                    plugin.getAnimationManager().deleteAnimationPreset(info.file());
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    plugin.getMessageManager().send(viewer, "placement.preset-deleted", "%name%", info.animationName());
                    open(plugin, viewer, 0);
                    return;
                }

                Location anchor;
                if (event.getClick() == ClickType.SHIFT_LEFT) {
                    anchor = null; // Original coordinates
                } else if (event.getClick() == ClickType.RIGHT) {
                    AnimationManager.Selection sel = plugin.getAnimationManager().getSelection(viewer.getUniqueId());
                    if (sel.pos1 == null) {
                        plugin.getMessageManager().send(viewer, "pack.no-pos1");
                        return;
                    }
                    anchor = sel.pos1.getBlock().getLocation();
                } else {
                    anchor = viewer.getLocation().getBlock().getLocation();
                }

                try {
                    BlockAnimation loaded = plugin.getAnimationManager().loadPackForPlacement(info.file(), info.animationName(), anchor);
                    if (loaded == null) {
                        plugin.getMessageManager().send(viewer, "pack.failed", "%error%", "invalid preset or missing world");
                        return;
                    }
                    viewer.closeInventory();
                    plugin.getPlacementManager().startPlacement(viewer, loaded);
                } catch (Exception ex) {
                    plugin.getMessageManager().send(viewer, "pack.failed", "%error%",
                            ex.getMessage() != null ? ex.getMessage() : "IO error");
                }
                return;
            }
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
