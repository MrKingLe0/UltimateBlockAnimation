package com.kingleo.ultimateblockanimation.gui;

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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clean, reusable visual option picker GUI so users never have to loop-click through settings.
 */
public final class OptionPickerGui implements MenuHolder {

    public record OptionEntry(Material icon, String title, List<String> lore, boolean selected, Runnable onSelect) {
    }

    private final Player viewer;
    private final Inventory inventory;
    private final Map<Integer, Runnable> slotActions = new HashMap<>();
    private final Runnable onBack;
    private final int backSlot;

    public OptionPickerGui(Player viewer, String title, List<OptionEntry> options, Runnable onBack) {
        this.viewer = viewer;
        this.onBack = onBack;

        int rows = options.size() <= 7 ? 3 : (options.size() <= 14 ? 4 : (options.size() <= 21 ? 5 : 6));
        int size = rows * 9;
        this.backSlot = size - 9;
        this.inventory = Bukkit.createInventory(this, size,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(title)));

        render(size, options);
    }

    public static void open(Player player, String title, List<OptionEntry> options, Runnable onBack) {
        OptionPickerGui gui = new OptionPickerGui(player, title, options, onBack);
        player.openInventory(gui.getInventory());
    }

    private void render(int size, List<OptionEntry> options) {
        GuiStyle.fillFramed(inventory, Material.MAGENTA_STAINED_GLASS_PANE);

        int[] slots = computeCenteredSlots(options.size());
        for (int i = 0; i < options.size() && i < slots.length; i++) {
            OptionEntry entry = options.get(i);
            int slot = slots[i];
            List<String> fullLore = new ArrayList<>(entry.lore());
            fullLore.add("");
            fullLore.add(entry.selected()
                    ? "&a✔ " + SmallCapsUtil.toSmallCaps("currently selected")
                    : "&e▸ " + SmallCapsUtil.toSmallCaps("click to select"));

            inventory.setItem(slot, new ItemBuilder(entry.icon())
                    .name((entry.selected() ? "&a&l" : "&f&l") + entry.title())
                    .lore(fullLore)
                    .glow(entry.selected())
                    .hideFlags()
                    .build());
            slotActions.put(slot, entry.onSelect());
        }

        inventory.setItem(backSlot, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back"))
                .build());
    }

    private int[] computeCenteredSlots(int count) {
        return switch (count) {
            case 1 -> new int[]{13};
            case 2 -> new int[]{11, 15};
            case 3 -> new int[]{11, 13, 15};
            case 4 -> new int[]{10, 12, 14, 16};
            case 5 -> new int[]{11, 12, 13, 14, 15};
            case 6 -> new int[]{10, 11, 12, 14, 15, 16};
            case 7 -> new int[]{10, 11, 12, 13, 14, 15, 16};
            case 8 -> new int[]{10, 11, 12, 13, 14, 15, 16, 22};
            case 9 -> new int[]{10, 11, 12, 13, 14, 15, 16, 21, 23};
            default -> {
                int[] arr = new int[Math.min(count, 28)];
                for (int i = 0; i < arr.length; i++) {
                    int row = i / 7;
                    int col = i % 7;
                    arr[i] = (row + 1) * 9 + 1 + col;
                }
                yield arr;
            }
        };
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == backSlot) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            if (onBack != null) onBack.run();
            return;
        }
        Runnable action = slotActions.get(slot);
        if (action != null) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.3f);
            action.run();
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
