package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dedicated Item & Equipment Slot Conditions GUI.
 * Exposes 6 separate multi-slot checkers:
 * Inventory, Hotbar (1-9), Main Hand, Off-Hand, Armor Slots, and Held/Worn (Any).
 */
public final class ItemConditionsGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final Inventory inventory;

    public ItemConditionsGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.inventory = Bukkit.createInventory(this, 36,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("item & equipment slots") + ": &f" + animation.getName()));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation) {
        ItemConditionsGui gui = new ItemConditionsGui(plugin, player, animation);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.LIME_STAINED_GLASS_PANE);

        PlayCondition cond = animation.getPlayCondition();

        inventory.setItem(4, new ItemBuilder(Material.ARMOR_STAND)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("item & equipment checkers"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("active slot rules") + ": &a" + cond.getActiveItemRuleCount() + " / 6",
                        "&7" + SmallCapsUtil.toSmallCaps("each checker supports up to 21 items"),
                        "&7" + SmallCapsUtil.toSmallCaps("picked directly from your inventory.")
                )
                .glow(cond.getActiveItemRuleCount() > 0)
                .build());

        setRuleButton(10, "inventory (anywhere)", "checks anywhere in player's inventory.",
                Material.CHEST, cond.getInventoryRule(), true);

        setRuleButton(11, "hotbar slots (1-9)", "checks only the player's hotbar (slots 1-9).",
                Material.BLAZE_ROD, cond.getHotbarRule(), true);

        setRuleButton(12, "main hand (held)", "checks item held in player's main hand.",
                Material.DIAMOND_SWORD, cond.getMainHandRule(), false);

        setRuleButton(14, "off-hand slot", "checks item held in player's off-hand.",
                Material.SHIELD, cond.getOffHandRule(), false);

        setRuleButton(15, "armor slots", "checks helmet, chestplate, leggings, & boots.",
                Material.DIAMOND_CHESTPLATE, cond.getArmorRule(), true);

        setRuleButton(16, "held or worn (any)", "checks main hand, off-hand, or armor together.",
                Material.GOLDEN_HELMET, cond.getHeldOrWornRule(), true);

        inventory.setItem(27, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to play conditions"))
                .build());

        inventory.setItem(35, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("clear all item rules"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("resets all 6 slot checkers."))
                .build());
    }

    private void setRuleButton(int slot, String title, String subtitle, Material fallbackIcon,
                               PlayCondition.ItemSlotRule rule, boolean supportsAll) {
        Material icon = fallbackIcon;
        if (!rule.isEmpty()) {
            Material first = PlayCondition.ItemSlotRule.parseMaterial(rule.getMaterials().get(0));
            if (first != null && !first.isAir()) icon = first;
        }
        String countText = rule.isEmpty() ? "&7None" : "&a" + rule.size() + " item" + (rule.size() == 1 ? "" : "s");
        String modeLine = supportsAll && rule.size() > 1
                ? "&7" + SmallCapsUtil.toSmallCaps("match mode") + ": " + (rule.isMatchAll() ? "&6ALL (AND)" : "&aANY (OR)")
                : "&7" + SmallCapsUtil.toSmallCaps("items") + ": &f" + rule.summarize(3);
        inventory.setItem(slot, new ItemBuilder(icon)
                .name("&d&l" + SmallCapsUtil.toSmallCaps(title) + ": " + countText)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps(subtitle),
                        modeLine,
                        supportsAll && rule.size() > 1 ? "&7" + SmallCapsUtil.toSmallCaps("items") + ": &f" + rule.summarize(3) : "",
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("left-click: open multi-slot picker"),
                        "&c▸ " + SmallCapsUtil.toSmallCaps("right-click: clear")
                )
                .glow(!rule.isEmpty())
                .hideFlags()
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 27) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            ConditionsGui.open(plugin, viewer, animation);
            return;
        }
        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        PlayCondition cond = animation.getPlayCondition();
        switch (slot) {
            case 10 -> handleRuleClick(event, "Inventory Items", cond.getInventoryRule(), true);
            case 11 -> handleRuleClick(event, "Hotbar Slots (1-9)", cond.getHotbarRule(), true);
            case 12 -> handleRuleClick(event, "Main Hand Item", cond.getMainHandRule(), false);
            case 14 -> handleRuleClick(event, "Off-Hand Slot", cond.getOffHandRule(), false);
            case 15 -> handleRuleClick(event, "Armor Slots", cond.getArmorRule(), true);
            case 16 -> handleRuleClick(event, "Held or Worn Items", cond.getHeldOrWornRule(), true);
            case 35 -> {
                cond.clearItemRules();
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
                render();
            }
            default -> {
            }
        }
    }

    private void handleRuleClick(InventoryClickEvent event, String title, PlayCondition.ItemSlotRule rule, boolean supportsAll) {
        if (event.isRightClick()) {
            rule.clear();
            plugin.getAnimationManager().save(animation);
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.9f);
            render();
            return;
        }
        ItemPickerGui.open(plugin, viewer, title,
                rule::getMaterials,
                list -> {
                    rule.setMaterials(list);
                    plugin.getAnimationManager().save(animation);
                },
                supportsAll,
                rule::isMatchAll,
                all -> {
                    rule.setMatchAll(all);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
