package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Clean dedicated number / preset picker GUI with quick presets, fine-tune +/- buttons, and chat input.
 */
public final class NumberPickerGui implements MenuHolder {

    public record Preset(int value, String label, Material icon) {
    }

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final String title;
    private final String unitLabel;
    private final int minValue;
    private final int maxValue;
    private final int smallStep;
    private final int largeStep;
    private final List<Preset> presets;
    private final Supplier<Integer> getter;
    private final Consumer<Integer> setter;
    private final Runnable onBack;
    private final Inventory inventory;
    private final Map<Integer, Integer> presetSlots = new HashMap<>();

    public NumberPickerGui(UltimateBlockAnimation plugin, Player viewer, String title, String unitLabel,
                           int minValue, int maxValue, int smallStep, int largeStep,
                           List<Preset> presets, Supplier<Integer> getter, Consumer<Integer> setter, Runnable onBack) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.title = title;
        this.unitLabel = unitLabel;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.smallStep = smallStep;
        this.largeStep = largeStep;
        this.presets = presets;
        this.getter = getter;
        this.setter = setter;
        this.onBack = onBack;
        this.inventory = Bukkit.createInventory(this, 45,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(title)));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player viewer, String title, String unitLabel,
                            int minValue, int maxValue, int smallStep, int largeStep,
                            List<Preset> presets, Supplier<Integer> getter, Consumer<Integer> setter, Runnable onBack) {
        NumberPickerGui gui = new NumberPickerGui(plugin, viewer, title, unitLabel,
                minValue, maxValue, smallStep, largeStep, presets, getter, setter, onBack);
        viewer.openInventory(gui.getInventory());
    }

    private void render() {
        presetSlots.clear();
        GuiStyle.fillFramed(inventory, Material.YELLOW_STAINED_GLASS_PANE);

        int current = getter.get();

        // Row 2: Fine-tune controls around current value display
        inventory.setItem(10, new ItemBuilder(Material.RED_CONCRETE)
                .name("&c&l-" + largeStep + " " + SmallCapsUtil.toSmallCaps(unitLabel))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to decrease by " + largeStep))
                .build());

        inventory.setItem(11, new ItemBuilder(Material.ORANGE_CONCRETE)
                .name("&6&l-" + smallStep + " " + SmallCapsUtil.toSmallCaps(unitLabel))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to decrease by " + smallStep))
                .build());

        String displayVal = (minValue < 0 && current < 0) ? "Default"
                : (minValue == 0 && current == 0 ? "Disabled / 0" : (current + " " + unitLabel));
        inventory.setItem(13, new ItemBuilder(Material.NETHER_STAR)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("current") + ": &f" + displayVal)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("range") + ": &f" + minValue + " &8- &f" + maxValue,
                        "&7" + SmallCapsUtil.toSmallCaps("pick a preset below or fine-tune")
                )
                .glow(true)
                .build());

        inventory.setItem(15, new ItemBuilder(Material.LIME_CONCRETE)
                .name("&a&l+" + smallStep + " " + SmallCapsUtil.toSmallCaps(unitLabel))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to increase by " + smallStep))
                .build());

        inventory.setItem(16, new ItemBuilder(Material.GREEN_CONCRETE)
                .name("&2&l+" + largeStep + " " + SmallCapsUtil.toSmallCaps(unitLabel))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to increase by " + largeStep))
                .build());

        // Row 3: Quick Presets (up to 7 slots: 19..25)
        for (int i = 0; i < presets.size() && i < 7; i++) {
            Preset preset = presets.get(i);
            int slot = 19 + i;
            boolean active = current == preset.value();
            inventory.setItem(slot, new ItemBuilder(preset.icon())
                    .name((active ? "&a&l" : "&f&l") + preset.label())
                    .lore(active
                            ? "&a✔ " + SmallCapsUtil.toSmallCaps("currently active")
                            : "&e▸ " + SmallCapsUtil.toSmallCaps("click to apply"))
                    .glow(active)
                    .hideFlags()
                    .build());
            presetSlots.put(slot, preset.value());
        }

        // Bottom Row: Back + Chat Input
        inventory.setItem(36, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back"))
                .build());

        inventory.setItem(40, new ItemBuilder(Material.OAK_SIGN)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("type exact value in chat"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("enter any number between " + minValue + " and " + maxValue))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 36) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            if (onBack != null) onBack.run();
            return;
        }
        if (slot == 40) {
            viewer.closeInventory();
            plugin.getMessageManager().send(viewer, "chat-input.prompt-number", "%label%", title);
            plugin.getChatInputManager().requestInput(viewer, input -> {
                try {
                    int parsed = Integer.parseInt(input.trim());
                    applyValue(parsed);
                } catch (NumberFormatException ex) {
                    plugin.getMessageManager().send(viewer, "general.invalid-number", "%value%", input);
                }
                open(plugin, viewer, title, unitLabel, minValue, maxValue, smallStep, largeStep,
                        presets, getter, setter, onBack);
            }, () -> open(plugin, viewer, title, unitLabel, minValue, maxValue, smallStep, largeStep,
                    presets, getter, setter, onBack));
            return;
        }

        if (presetSlots.containsKey(slot)) {
            applyValue(presetSlots.get(slot));
            render();
            return;
        }

        int current = getter.get();
        switch (slot) {
            case 10 -> {
                applyValue(current - largeStep);
                render();
            }
            case 11 -> {
                applyValue(current - smallStep);
                render();
            }
            case 15 -> {
                applyValue(current + smallStep);
                render();
            }
            case 16 -> {
                applyValue(current + largeStep);
                render();
            }
            default -> {
            }
        }
    }

    private void applyValue(int raw) {
        int clamped = Math.max(minValue, Math.min(maxValue, raw));
        setter.accept(clamped);
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.25f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
