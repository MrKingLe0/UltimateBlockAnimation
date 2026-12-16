package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Interactive Entity Equipment Editor GUI.
 * Select any of the 6 equipment slots (Helmet, Chestplate, Leggings, Boots, Main Hand, Off-Hand),
 * then click any item in your own inventory below to equip a copy (preserving enchantments, trims, names, and dye)
 * without taking or consuming your item.
 */
public final class EntityEquipmentGui implements MenuHolder {

    private static final int SIZE = 36;

    private enum EquipSlot {
        HELMET(10, "Helmet", Material.LEATHER_HELMET),
        CHESTPLATE(11, "Chestplate", Material.LEATHER_CHESTPLATE),
        LEGGINGS(12, "Leggings", Material.LEATHER_LEGGINGS),
        BOOTS(13, "Boots", Material.LEATHER_BOOTS),
        MAIN_HAND(15, "Main Hand", Material.IRON_SWORD),
        OFF_HAND(16, "Off-Hand", Material.SHIELD);

        final int guiSlot;
        final String label;
        final Material placeholder;

        EquipSlot(int guiSlot, String label, Material placeholder) {
            this.guiSlot = guiSlot;
            this.label = label;
            this.placeholder = placeholder;
        }
    }

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final LivingEntity target;
    private final Inventory inventory;
    private EquipSlot selectedSlot = EquipSlot.MAIN_HAND;

    public EntityEquipmentGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, LivingEntity target) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.target = target;
        this.inventory = Bukkit.createInventory(this, SIZE,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("entity equipment")));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, LivingEntity target) {
        if (target == null || !target.isValid() || target.getEquipment() == null) {
            player.closeInventory();
            return;
        }
        EntityEquipmentGui gui = new EntityEquipmentGui(plugin, player, animation, target);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.ORANGE_STAINED_GLASS_PANE);

        inventory.setItem(4, new ItemBuilder(Material.OAK_SIGN)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("editing") + ": &a" + selectedSlot.label)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("1. left-click an equipment slot below"),
                        "&7" + SmallCapsUtil.toSmallCaps("2. click any item in your inventory"),
                        "&7" + SmallCapsUtil.toSmallCaps("   to equip a copy onto this entity!"),
                        "",
                        "&a✓ " + SmallCapsUtil.toSmallCaps("keeps enchants, trims, & dye.")
                )
                .build());

        EntityEquipment eq = target.getEquipment();
        for (EquipSlot es : EquipSlot.values()) {
            boolean isSelected = es == selectedSlot;
            ItemStack current = getEquipItem(eq, es);
            boolean hasItem = current != null && !current.getType().isAir();

            ItemStack display;
            if (hasItem) {
                display = new ItemBuilder(current.getType())
                        .name((isSelected ? "&a&l▸ " : "&e&l") + SmallCapsUtil.toSmallCaps(es.label) + ": &f" + current.getType().name())
                        .lore(
                                isSelected
                                        ? "&a" + SmallCapsUtil.toSmallCaps("selected — click any inventory item to replace")
                                        : "&7" + SmallCapsUtil.toSmallCaps("left-click to select this slot"),
                                "&c" + SmallCapsUtil.toSmallCaps("right-click: clear slot")
                        )
                        .glow(isSelected)
                        .hideFlags()
                        .build();
            } else {
                display = new ItemBuilder(isSelected ? Material.LIME_STAINED_GLASS_PANE : Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                        .name((isSelected ? "&a&l▸ " : "&7&l") + SmallCapsUtil.toSmallCaps(es.label) + " &7(Empty)")
                        .lore(
                                isSelected
                                        ? "&a" + SmallCapsUtil.toSmallCaps("selected — click any item below to equip!")
                                        : "&e" + SmallCapsUtil.toSmallCaps("left-click to select this slot")
                        )
                        .glow(isSelected)
                        .build();
            }
            inventory.setItem(es.guiSlot, display);
        }

        inventory.setItem(27, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to entity editor"))
                .build());

        inventory.setItem(35, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("clear all equipment"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("removes all armor & held items."))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!target.isValid() || target.getEquipment() == null) {
            viewer.closeInventory();
            return;
        }

        int rawSlot = event.getRawSlot();
        if (rawSlot < 0) return;

        // Clicking an item in the player's own inventory equips a copy to the selected slot
        if (rawSlot >= SIZE) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) {
                clicked = event.getCursor();
            }
            if (clicked == null || clicked.getType().isAir()) return;
            ItemStack copy = clicked.clone();
            setEquipItem(target, target.getEquipment(), selectedSlot, copy);
            viewer.playSound(viewer.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 0.8f, 1.2f);
            refreshNowAndNextTick();
            return;
        }

        if (rawSlot == 27) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            EntityEditorGui.open(plugin, viewer, animation, target);
            return;
        }

        if (rawSlot == 35) {
            target.getEquipment().clear();
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            refreshNowAndNextTick();
            return;
        }

        for (EquipSlot es : EquipSlot.values()) {
            if (es.guiSlot == rawSlot) {
                if (event.isRightClick()) {
                    setEquipItem(target, target.getEquipment(), es, null);
                    viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.9f);
                } else {
                    selectedSlot = es;
                    ItemStack cursor = event.getCursor();
                    if (cursor != null && !cursor.getType().isAir()) {
                        setEquipItem(target, target.getEquipment(), es, cursor.clone());
                        viewer.playSound(viewer.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 0.8f, 1.2f);
                    } else {
                        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.25f);
                    }
                }
                refreshNowAndNextTick();
                return;
            }
        }
    }

    private void refreshNowAndNextTick() {
        render();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (viewer.isOnline() && viewer.getOpenInventory().getTopInventory().equals(inventory)) {
                render();
                viewer.updateInventory();
            }
        });
    }

    private static ItemStack getEquipItem(EntityEquipment eq, EquipSlot slot) {
        if (eq == null) return null;
        return switch (slot) {
            case HELMET -> eq.getHelmet();
            case CHESTPLATE -> eq.getChestplate();
            case LEGGINGS -> eq.getLeggings();
            case BOOTS -> eq.getBoots();
            case MAIN_HAND -> eq.getItemInMainHand();
            case OFF_HAND -> eq.getItemInOffHand();
        };
    }

    private static void setEquipItem(LivingEntity target, EntityEquipment eq, EquipSlot slot, ItemStack item) {
        if (eq == null) return;
        boolean isMob = target instanceof org.bukkit.entity.Mob;
        switch (slot) {
            case HELMET -> { eq.setHelmet(item); if (isMob) eq.setHelmetDropChance(0f); }
            case CHESTPLATE -> { eq.setChestplate(item); if (isMob) eq.setChestplateDropChance(0f); }
            case LEGGINGS -> { eq.setLeggings(item); if (isMob) eq.setLeggingsDropChance(0f); }
            case BOOTS -> { eq.setBoots(item); if (isMob) eq.setBootsDropChance(0f); }
            case MAIN_HAND -> { eq.setItemInMainHand(item); if (isMob) eq.setItemInMainHandDropChance(0f); }
            case OFF_HAND -> { eq.setItemInOffHand(item); if (isMob) eq.setItemInOffHandDropChance(0f); }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
