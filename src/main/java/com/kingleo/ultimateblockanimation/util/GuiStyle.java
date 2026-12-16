package com.kingleo.ultimateblockanimation.util;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Shared visual styling helper that gives every UBA menu a consistent purple-blue framed look,
 * with a clean mirror-symmetrical purple-to-blue gradient border for the Main Menu.
 */
public final class GuiStyle {

    private GuiStyle() {
    }

    /**
     * Fills the 54-slot Main Menu with a mirror-symmetrical Purple-Blue gradient border
     * and a sleek dark interior so animation items stand out clearly.
     */
    public static void fillColorfulMainBorder(Inventory inv) {
        int size = inv.getSize();
        ItemStack inner = pane(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < size; i++) {
            inv.setItem(i, inner);
        }

        ItemStack purple = pane(Material.PURPLE_STAINED_GLASS_PANE);
        ItemStack blue = pane(Material.BLUE_STAINED_GLASS_PANE);
        ItemStack lightBlue = pane(Material.LIGHT_BLUE_STAINED_GLASS_PANE);

        // Top row (0..8): Purple -> Purple -> Blue -> Light Blue -> [Header 4] -> Light Blue -> Blue -> Purple -> Purple
        inv.setItem(0, purple);
        inv.setItem(1, purple);
        inv.setItem(2, blue);
        inv.setItem(3, lightBlue);
        inv.setItem(4, lightBlue);
        inv.setItem(5, lightBlue);
        inv.setItem(6, blue);
        inv.setItem(7, purple);
        inv.setItem(8, purple);

        // Side columns (mirror-symmetrical vertical gradient: Purple -> Blue -> Light Blue -> Blue)
        inv.setItem(9, purple);
        inv.setItem(17, purple);
        inv.setItem(18, blue);
        inv.setItem(26, blue);
        inv.setItem(27, lightBlue);
        inv.setItem(35, lightBlue);
        inv.setItem(36, blue);
        inv.setItem(44, blue);

        // Bottom row (45..53): mirror-symmetrical purple-blue bar behind control buttons
        inv.setItem(45, purple);
        inv.setItem(46, purple);
        inv.setItem(47, blue);
        inv.setItem(48, lightBlue);
        inv.setItem(49, lightBlue);
        inv.setItem(50, lightBlue);
        inv.setItem(51, blue);
        inv.setItem(52, purple);
        inv.setItem(53, purple);
    }

    /**
     * Fills any 27/36/45/54-slot menu with a sleek dark outer frame, purple-blue mirror accents
     * (or a themed accent pane), and a soft gray interior.
     */
    public static void fillFramed(Inventory inv, Material accentPane) {
        int size = inv.getSize();
        int rows = size / 9;
        ItemStack inner = pane(Material.GRAY_STAINED_GLASS_PANE);
        ItemStack border = pane(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack primary = pane(accentPane != null ? accentPane : Material.PURPLE_STAINED_GLASS_PANE);
        ItemStack secondary = pane(accentPane == Material.PURPLE_STAINED_GLASS_PANE
                ? Material.BLUE_STAINED_GLASS_PANE
                : (accentPane != null ? accentPane : Material.BLUE_STAINED_GLASS_PANE));

        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            boolean isEdge = (row == 0 || row == rows - 1 || col == 0 || col == 8);
            inv.setItem(i, isEdge ? border : inner);
        }

        if (size >= 27) {
            inv.setItem(0, primary);
            inv.setItem(1, secondary);
            inv.setItem(3, secondary);
            inv.setItem(5, secondary);
            inv.setItem(7, secondary);
            inv.setItem(8, primary);

            int lastRowStart = (rows - 1) * 9;
            inv.setItem(lastRowStart, primary);
            inv.setItem(lastRowStart + 1, secondary);
            inv.setItem(lastRowStart + 7, secondary);
            inv.setItem(lastRowStart + 8, primary);
        }
    }

    public static ItemStack emptySlotPane(String label) {
        return new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .name(label != null ? label : " ")
                .build();
    }

    private static ItemStack pane(Material mat) {
        return new ItemBuilder(mat).name(" ").build();
    }
}
