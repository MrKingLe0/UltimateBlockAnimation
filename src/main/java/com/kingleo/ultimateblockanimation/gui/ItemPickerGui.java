package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Interactive 54-slot multi-item GUI picker (21 item slots + per-item stack amounts + optional ANY/ALL match mode).
 * Admins click any item in their own inventory below to add it with its stack amount (or increment it) without ever
 * holding it in hand and without consuming items. Click items inside the grid to adjust quantity (+1 / +16 / -1 / remove).
 */
public final class ItemPickerGui implements MenuHolder {

    private static final int SIZE = 54;
    private static final int MAX_AMOUNT = 2304; // 36 * 64
    private static final int[] ITEM_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final String title;
    private final Supplier<List<String>> listGetter;
    private final Consumer<List<String>> listSetter;
    private final boolean supportsMatchAll;
    private final BooleanSupplier matchAllGetter;
    private final Consumer<Boolean> matchAllSetter;
    private final Runnable onBack;
    private final Inventory inventory;

    public ItemPickerGui(UltimateBlockAnimation plugin, Player viewer, String title,
                         Supplier<List<String>> listGetter, Consumer<List<String>> listSetter,
                         boolean supportsMatchAll, BooleanSupplier matchAllGetter, Consumer<Boolean> matchAllSetter,
                         Runnable onBack) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.title = title;
        this.listGetter = listGetter;
        this.listSetter = listSetter;
        this.supportsMatchAll = supportsMatchAll;
        this.matchAllGetter = matchAllGetter;
        this.matchAllSetter = matchAllSetter;
        this.onBack = onBack;
        this.inventory = Bukkit.createInventory(this, SIZE,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(title)));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, String title,
                            Supplier<List<String>> listGetter, Consumer<List<String>> listSetter,
                            boolean supportsMatchAll, BooleanSupplier matchAllGetter, Consumer<Boolean> matchAllSetter,
                            Runnable onBack) {
        ItemPickerGui gui = new ItemPickerGui(plugin, player, title,
                listGetter, listSetter, supportsMatchAll, matchAllGetter, matchAllSetter, onBack);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.LIME_STAINED_GLASS_PANE);

        List<String> current = new ArrayList<>(listGetter.get());

        // Slot 4: Instructions Header
        inventory.setItem(4, new ItemBuilder(Material.OAK_SIGN)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(title) + " &7(" + current.size() + "/" + ITEM_SLOTS.length + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("click any item in your inventory below"),
                        "&7" + SmallCapsUtil.toSmallCaps("to add it (uses its stack count!)."),
                        "&7" + SmallCapsUtil.toSmallCaps("click grid items to adjust amount or remove."),
                        "",
                        "&a✓ " + SmallCapsUtil.toSmallCaps("your items are never taken.")
                )
                .build());

        // 21 Picker Slots
        for (int i = 0; i < ITEM_SLOTS.length; i++) {
            int slot = ITEM_SLOTS[i];
            if (i < current.size()) {
                String entry = current.get(i);
                Material mat = PlayCondition.ItemSlotRule.parseMaterial(entry);
                int amount = PlayCondition.ItemSlotRule.parseAmount(entry);
                if (mat == null || mat.isAir()) mat = Material.PAPER;
                ItemStack icon = new ItemBuilder(mat)
                        .name("&a&l" + amount + "x &f" + mat.name())
                        .lore(
                                "&7" + SmallCapsUtil.toSmallCaps("required amount") + ": &e" + amount,
                                "",
                                "&a" + SmallCapsUtil.toSmallCaps("left-click") + ": &f+1   &a" + SmallCapsUtil.toSmallCaps("shift+left") + ": &f+16",
                                "&c" + SmallCapsUtil.toSmallCaps("right-click") + ": &f-1  &c" + SmallCapsUtil.toSmallCaps("shift+right") + ": &f" + SmallCapsUtil.toSmallCaps("remove")
                        )
                        .glow(true)
                        .hideFlags()
                        .build();
                icon.setAmount(Math.max(1, Math.min(64, amount)));
                inventory.setItem(slot, icon);
            } else {
                inventory.setItem(slot, new ItemBuilder(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                        .name("&7" + SmallCapsUtil.toSmallCaps("empty slot"))
                        .lore("&8" + SmallCapsUtil.toSmallCaps("click an item below to add"))
                        .build());
            }
        }

        // Bottom Row Controls
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back"))
                .build());

        inventory.setItem(47, new ItemBuilder(Material.NAME_TAG)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("add via chat"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("type material or material:amount"),
                        "&7" + SmallCapsUtil.toSmallCaps("(e.g. diamond 16 or gold_ingot:5)."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to type")
                )
                .build());

        if (supportsMatchAll) {
            boolean all = matchAllGetter.getAsBoolean();
            inventory.setItem(49, new ItemBuilder(all ? Material.REPEATER : Material.COMPARATOR)
                    .name("&b&l" + SmallCapsUtil.toSmallCaps("match mode") + ": " + (all ? "&6ALL (AND)" : "&aANY (OR)"))
                    .lore(
                            all
                                    ? "&7" + SmallCapsUtil.toSmallCaps("player must have every item & amount.")
                                    : "&7" + SmallCapsUtil.toSmallCaps("player only needs 1 matching item."),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle any / all")
                    )
                    .glow(all)
                    .build());
        }

        inventory.setItem(51, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("clear all items"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("removes all " + current.size() + " selected items."))
                .build());

        inventory.setItem(53, new ItemBuilder(Material.LIME_DYE)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("done"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("changes are saved automatically."))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int rawSlot = event.getRawSlot();
        if (rawSlot < 0) {
            return;
        }

        // Clicking an item in the player's own inventory (bottom panel) adds or increments that material
        if (rawSlot >= SIZE) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) {
                return;
            }
            addOrIncrementMaterial(clicked.getType(), clicked.getAmount(), event.isShiftClick());
            return;
        }

        // Check if player clicked one of the 21 item slots
        for (int i = 0; i < ITEM_SLOTS.length; i++) {
            if (ITEM_SLOTS[i] == rawSlot) {
                List<String> current = new ArrayList<>(listGetter.get());
                if (i < current.size()) {
                    String entry = current.get(i);
                    Material mat = PlayCondition.ItemSlotRule.parseMaterial(entry);
                    int amt = PlayCondition.ItemSlotRule.parseAmount(entry);

                    if (event.isRightClick() && event.isShiftClick()) {
                        current.remove(i);
                        listSetter.accept(current);
                        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
                        render();
                        return;
                    }
                    int delta;
                    if (event.isRightClick()) {
                        delta = -1;
                    } else {
                        delta = event.isShiftClick() ? 16 : 1;
                    }
                    int nextAmt = amt + delta;
                    if (nextAmt <= 0) {
                        current.remove(i);
                        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
                    } else {
                        nextAmt = Math.min(MAX_AMOUNT, nextAmt);
                        String matName = mat != null ? mat.name() : PlayCondition.ItemSlotRule.parseMaterialName(entry);
                        current.set(i, PlayCondition.ItemSlotRule.formatEntry(matName, nextAmt));
                        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, delta > 0 ? 1.3f : 0.95f);
                    }
                    listSetter.accept(current);
                    render();
                } else {
                    ItemStack cursor = event.getCursor();
                    if (cursor != null && !cursor.getType().isAir()) {
                        addOrIncrementMaterial(cursor.getType(), cursor.getAmount(), event.isShiftClick());
                    }
                }
                return;
            }
        }

        switch (rawSlot) {
            case 45, 53 -> {
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.1f);
                onBack.run();
            }
            case 47 -> {
                viewer.closeInventory();
                plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", title + " (e.g. diamond 16)");
                plugin.getChatInputManager().requestInput(viewer, input -> {
                    if (input.equalsIgnoreCase("clear") || input.equalsIgnoreCase("none")) {
                        listSetter.accept(new ArrayList<>());
                    } else {
                        String[] parts = input.trim().split("[:\\s]+");
                        Material mat = Material.matchMaterial(parts[0]);
                        int amount = 1;
                        if (parts.length >= 2) {
                            try {
                                amount = Math.max(1, Math.min(MAX_AMOUNT, Integer.parseInt(parts[1])));
                            } catch (NumberFormatException ignored) {
                            }
                        }
                        if (mat == null || mat.isAir()) {
                            plugin.getMessageManager().send(viewer, "general.invalid-material", "%value%", parts[0]);
                        } else {
                            setOrAddMaterialAmount(mat, amount);
                        }
                    }
                    open(plugin, viewer, title, listGetter, listSetter, supportsMatchAll, matchAllGetter, matchAllSetter, onBack);
                }, () -> open(plugin, viewer, title, listGetter, listSetter, supportsMatchAll, matchAllGetter, matchAllSetter, onBack));
            }
            case 49 -> {
                if (!supportsMatchAll) return;
                matchAllSetter.accept(!matchAllGetter.getAsBoolean());
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                render();
            }
            case 51 -> {
                listSetter.accept(new ArrayList<>());
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
                render();
            }
            default -> {
            }
        }
    }

    private void addOrIncrementMaterial(Material mat, int clickedStackAmount, boolean shift) {
        List<String> current = new ArrayList<>(listGetter.get());
        for (int i = 0; i < current.size(); i++) {
            String existingName = PlayCondition.ItemSlotRule.parseMaterialName(current.get(i));
            if (existingName.equalsIgnoreCase(mat.name())) {
                int existingAmt = PlayCondition.ItemSlotRule.parseAmount(current.get(i));
                int add = shift ? Math.max(1, clickedStackAmount) : 1;
                int nextAmt = Math.min(MAX_AMOUNT, existingAmt + add);
                current.set(i, PlayCondition.ItemSlotRule.formatEntry(mat.name(), nextAmt));
                listSetter.accept(current);
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
                render();
                return;
            }
        }
        if (current.size() >= ITEM_SLOTS.length) {
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.8f);
            return;
        }
        int initialAmt = Math.max(1, Math.min(MAX_AMOUNT, clickedStackAmount));
        current.add(PlayCondition.ItemSlotRule.formatEntry(mat.name(), initialAmt));
        listSetter.accept(current);
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
        render();
    }

    private void setOrAddMaterialAmount(Material mat, int amount) {
        List<String> current = new ArrayList<>(listGetter.get());
        for (int i = 0; i < current.size(); i++) {
            if (PlayCondition.ItemSlotRule.parseMaterialName(current.get(i)).equalsIgnoreCase(mat.name())) {
                current.set(i, PlayCondition.ItemSlotRule.formatEntry(mat.name(), amount));
                listSetter.accept(current);
                return;
            }
        }
        if (current.size() < ITEM_SLOTS.length) {
            current.add(PlayCondition.ItemSlotRule.formatEntry(mat.name(), amount));
            listSetter.accept(current);
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
