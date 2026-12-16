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
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Live Entity Attributes GUI (Scale, Max Health, Movement Speed, Gravity, Jump Strength, Attack Damage, Step Height).
 */
public final class EntityAttributesGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final LivingEntity target;
    private final Inventory inventory;

    public EntityAttributesGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, LivingEntity target) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.target = target;
        this.inventory = Bukkit.createInventory(this, 36,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("scale & attributes")));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, LivingEntity target) {
        if (target == null || !target.isValid()) {
            player.closeInventory();
            return;
        }
        EntityAttributesGui gui = new EntityAttributesGui(plugin, player, animation, target);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.ORANGE_STAINED_GLASS_PANE);

        inventory.setItem(4, new ItemBuilder(Material.GOLDEN_APPLE)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("entity attributes"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("left-click: increase  |  right-click: decrease"),
                        "&7" + SmallCapsUtil.toSmallCaps("shift-click: larger step  |  middle/q: reset")
                )
                .build());

        setAttrButton(10, Attribute.SCALE, "scale (size)", Material.PUFFERFISH, 0.1, 0.5, 0.0625, 16.0, "x");
        setAttrButton(11, Attribute.MAX_HEALTH, "max health", Material.GLISTERING_MELON_SLICE, 2.0, 10.0, 1.0, 1024.0, " HP");
        setAttrButton(12, Attribute.MOVEMENT_SPEED, "movement speed", Material.SUGAR, 0.05, 0.2, 0.0, 2.0, "");
        setAttrButton(13, Attribute.GRAVITY, "gravity strength", Material.FEATHER, 0.02, 0.08, 0.0, 1.0, "");
        setAttrButton(14, Attribute.JUMP_STRENGTH, "jump strength", Material.RABBIT_FOOT, 0.1, 0.3, 0.0, 3.0, "");
        setAttrButton(15, Attribute.STEP_HEIGHT, "step height", Material.OAK_STAIRS, 0.5, 1.0, 0.0, 5.0, "m");
        setAttrButton(16, Attribute.ATTACK_DAMAGE, "attack damage", Material.DIAMOND_SWORD, 1.0, 5.0, 0.0, 200.0, "");

        inventory.setItem(27, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to entity editor"))
                .build());

        inventory.setItem(31, new ItemBuilder(Material.NETHER_STAR)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("quick scale presets"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("left-click: cycle 0.5x / 1.0x / 1.5x / 2.0x / 3.0x"),
                        "&7" + SmallCapsUtil.toSmallCaps("right-click: reset scale to 1.0x")
                )
                .glow(true)
                .build());

        inventory.setItem(35, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("reset all attributes"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("restores default base values."))
                .build());
    }

    private void setAttrButton(int slot, Attribute attr, String label, Material icon,
                               double smallStep, double bigStep, double min, double max, String suffix) {
        AttributeInstance inst = target.getAttribute(attr);
        if (inst == null) {
            inventory.setItem(slot, new ItemBuilder(Material.GRAY_DYE)
                    .name("&7&l" + SmallCapsUtil.toSmallCaps(label) + ": &8N/A")
                    .lore("&8" + SmallCapsUtil.toSmallCaps("not supported by this entity type."))
                    .build());
            return;
        }
        double val = inst.getBaseValue();
        double def = inst.getDefaultValue();
        boolean modified = Math.abs(val - def) > 0.0001;
        String formatted = String.format("%.2f%s", val, suffix);
        String defFmt = String.format("%.2f%s", def, suffix);
        inventory.setItem(slot, new ItemBuilder(icon)
                .name((modified ? "&a&l" : "&b&l") + SmallCapsUtil.toSmallCaps(label) + ": &f" + formatted)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("default") + ": &8" + defFmt,
                        "",
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+" + smallStep + "  &a" + SmallCapsUtil.toSmallCaps("shift+left") + ": &f+" + bigStep,
                        "&c" + SmallCapsUtil.toSmallCaps("right") + ": &f-" + smallStep + "  &c" + SmallCapsUtil.toSmallCaps("shift+right") + ": &f-" + bigStep
                )
                .glow(modified)
                .hideFlags()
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
        if (slot == 27) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            EntityEditorGui.open(plugin, viewer, animation, target);
            return;
        }
        if (slot == 31) {
            AttributeInstance scale = target.getAttribute(Attribute.SCALE);
            if (scale != null) {
                if (event.isRightClick()) {
                    scale.setBaseValue(1.0);
                } else {
                    double cur = scale.getBaseValue();
                    double next = cur < 0.75 ? 1.0 : (cur < 1.25 ? 1.5 : (cur < 1.75 ? 2.0 : (cur < 2.5 ? 3.0 : 0.5)));
                    scale.setBaseValue(next);
                }
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.3f);
                render();
            }
            return;
        }
        if (slot == 35) {
            resetAttribute(Attribute.SCALE);
            resetAttribute(Attribute.MAX_HEALTH);
            resetAttribute(Attribute.MOVEMENT_SPEED);
            resetAttribute(Attribute.GRAVITY);
            resetAttribute(Attribute.JUMP_STRENGTH);
            resetAttribute(Attribute.STEP_HEIGHT);
            resetAttribute(Attribute.ATTACK_DAMAGE);
            AttributeInstance hp = target.getAttribute(Attribute.MAX_HEALTH);
            if (hp != null && hp.getValue() > 0) target.setHealth(Math.max(1.0, Math.min(target.getHealth(), hp.getValue())));
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.9f);
            render();
            return;
        }

        switch (slot) {
            case 10 -> adjustAttr(event, Attribute.SCALE, 0.1, 0.5, 0.0625, 16.0);
            case 11 -> {
                adjustAttr(event, Attribute.MAX_HEALTH, 2.0, 10.0, 1.0, 1024.0);
                AttributeInstance hp = target.getAttribute(Attribute.MAX_HEALTH);
                if (hp != null) target.setHealth(hp.getValue());
            }
            case 12 -> adjustAttr(event, Attribute.MOVEMENT_SPEED, 0.05, 0.2, 0.0, 2.0);
            case 13 -> adjustAttr(event, Attribute.GRAVITY, 0.02, 0.08, 0.0, 1.0);
            case 14 -> adjustAttr(event, Attribute.JUMP_STRENGTH, 0.1, 0.3, 0.0, 3.0);
            case 15 -> adjustAttr(event, Attribute.STEP_HEIGHT, 0.5, 1.0, 0.0, 5.0);
            case 16 -> adjustAttr(event, Attribute.ATTACK_DAMAGE, 1.0, 5.0, 0.0, 200.0);
            default -> {
                return;
            }
        }
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, event.isRightClick() ? 0.95f : 1.25f);
        render();
    }

    private void adjustAttr(InventoryClickEvent event, Attribute attr, double smallStep, double bigStep, double min, double max) {
        AttributeInstance inst = target.getAttribute(attr);
        if (inst == null) return;
        if (event.getClick() == ClickType.MIDDLE || event.getClick() == ClickType.DROP) {
            inst.setBaseValue(inst.getDefaultValue());
            return;
        }
        double step = (event.isShiftClick() ? bigStep : smallStep) * (event.isRightClick() ? -1.0 : 1.0);
        double next = Math.max(min, Math.min(max, Math.round((inst.getBaseValue() + step) * 1000.0) / 1000.0));
        inst.setBaseValue(next);
    }

    private void resetAttribute(Attribute attr) {
        AttributeInstance inst = target.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(inst.getDefaultValue());
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
