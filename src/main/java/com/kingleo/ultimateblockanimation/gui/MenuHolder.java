package com.kingleo.ultimateblockanimation.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Common interface for all UltimateBlockAnimation interactive GUI menus.
 */
public interface MenuHolder extends InventoryHolder {

    void handleClick(InventoryClickEvent event);
}
