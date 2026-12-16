package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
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

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Clean dedicated sub-GUI for stat bar conditions (Health Bar / Hunger Bar):
 * pick comparison mode (Any, At Least >=, At Most <=, Full Bar) and exact threshold value.
 */
public final class StatConditionGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final String title;
    private final String unitLabel;
    private final Material valueIcon;
    private final int minVal;
    private final int maxVal;
    private final List<NumberPickerGui.Preset> presets;
    private final Supplier<PlayCondition.StatComparison> modeGetter;
    private final Consumer<PlayCondition.StatComparison> modeSetter;
    private final Supplier<Integer> valGetter;
    private final Consumer<Integer> valSetter;
    private final Runnable onBack;
    private final Inventory inventory;

    public StatConditionGui(UltimateBlockAnimation plugin, Player viewer, String title, String unitLabel,
                            Material valueIcon, int minVal, int maxVal, List<NumberPickerGui.Preset> presets,
                            Supplier<PlayCondition.StatComparison> modeGetter, Consumer<PlayCondition.StatComparison> modeSetter,
                            Supplier<Integer> valGetter, Consumer<Integer> valSetter, Runnable onBack) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.title = title;
        this.unitLabel = unitLabel;
        this.valueIcon = valueIcon;
        this.minVal = minVal;
        this.maxVal = maxVal;
        this.presets = presets;
        this.modeGetter = modeGetter;
        this.modeSetter = modeSetter;
        this.valGetter = valGetter;
        this.valSetter = valSetter;
        this.onBack = onBack;
        this.inventory = Bukkit.createInventory(this, 36,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(title)));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player viewer, String title, String unitLabel,
                            Material valueIcon, int minVal, int maxVal, List<NumberPickerGui.Preset> presets,
                            Supplier<PlayCondition.StatComparison> modeGetter, Consumer<PlayCondition.StatComparison> modeSetter,
                            Supplier<Integer> valGetter, Consumer<Integer> valSetter, Runnable onBack) {
        StatConditionGui gui = new StatConditionGui(plugin, viewer, title, unitLabel, valueIcon, minVal, maxVal,
                presets, modeGetter, modeSetter, valGetter, valSetter, onBack);
        viewer.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.LIME_STAINED_GLASS_PANE);

        PlayCondition.StatComparison mode = modeGetter.get();
        int value = valGetter.get();

        // Mode options on Row 2 (slots 10, 11, 12, 13)
        inventory.setItem(10, modeItem(Material.BARRIER, "Any (Disabled)",
                "Ignore this stat bar.", mode == PlayCondition.StatComparison.ANY));
        inventory.setItem(12, modeItem(Material.LIME_CONCRETE, "At Least (>=)",
                "Player must have >= " + value + " " + unitLabel + ".", mode == PlayCondition.StatComparison.AT_LEAST));
        inventory.setItem(14, modeItem(Material.RED_CONCRETE, "At Most (<=)",
                "Player must have <= " + value + " " + unitLabel + ".", mode == PlayCondition.StatComparison.AT_MOST));
        inventory.setItem(16, modeItem(Material.GOLDEN_APPLE, "Full Bar",
                "Player must have a completely full bar.", mode == PlayCondition.StatComparison.FULL));

        // Threshold Value Picker on Slot 16
        inventory.setItem(22, new ItemBuilder(valueIcon)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("threshold value") + ": &f" + value + " " + unitLabel)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("used when mode is at least or at most."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to pick value")
                )
                .glow(mode == PlayCondition.StatComparison.AT_LEAST || mode == PlayCondition.StatComparison.AT_MOST)
                .build());

        inventory.setItem(27, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to conditions"))
                .build());
    }

    private ItemStack modeItem(Material mat, String name, String desc, boolean selected) {
        return new ItemBuilder(mat)
                .name((selected ? "&a&l" : "&f&l") + name)
                .lore(
                        "&7" + desc,
                        "",
                        selected
                                ? "&a✔ " + SmallCapsUtil.toSmallCaps("currently selected")
                                : "&e▸ " + SmallCapsUtil.toSmallCaps("click to select")
                )
                .glow(selected)
                .build();
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 27) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            if (onBack != null) onBack.run();
            return;
        }
        switch (slot) {
            case 10 -> setMode(PlayCondition.StatComparison.ANY);
            case 12 -> setMode(PlayCondition.StatComparison.AT_LEAST);
            case 14 -> setMode(PlayCondition.StatComparison.AT_MOST);
            case 16 -> setMode(PlayCondition.StatComparison.FULL);
            case 22 -> NumberPickerGui.open(plugin, viewer, title + " Value", unitLabel,
                    minVal, maxVal, 1, 4, presets, valGetter, valSetter,
                    () -> open(plugin, viewer, title, unitLabel, valueIcon, minVal, maxVal,
                            presets, modeGetter, modeSetter, valGetter, valSetter, onBack));
            default -> {
            }
        }
    }

    private void setMode(PlayCondition.StatComparison mode) {
        modeSetter.accept(mode);
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.25f);
        render();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
