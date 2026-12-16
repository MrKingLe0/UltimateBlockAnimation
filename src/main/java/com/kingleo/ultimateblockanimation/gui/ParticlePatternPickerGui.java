package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Paginated 54-slot GUI for choosing among all 28 geometric particle patterns,
 * with Right-Click 2-second isolated live preview before selecting.
 */
public final class ParticlePatternPickerGui implements MenuHolder {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final FrameParticle particle;
    private final String animationName;
    private final Location previewOrigin;
    private final int page;
    private final Consumer<FrameParticle.ParticlePattern> onSelect;
    private final Runnable onBack;
    private final Inventory inventory;

    public ParticlePatternPickerGui(UltimateBlockAnimation plugin, Player viewer, FrameParticle particle,
                                    String animationName, Location previewOrigin, int page,
                                    Consumer<FrameParticle.ParticlePattern> onSelect, Runnable onBack) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.particle = particle;
        this.animationName = animationName;
        this.previewOrigin = previewOrigin;
        this.onSelect = onSelect;
        this.onBack = onBack;
        FrameParticle.ParticlePattern[] all = FrameParticle.ParticlePattern.values();
        int totalPages = Math.max(1, (int) Math.ceil((double) all.length / GRID_SLOTS.length));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("select pattern")
                        + " &8(" + (this.page + 1) + "/" + totalPages + ")"));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player viewer, FrameParticle particle,
                            String animationName, Location previewOrigin, int page,
                            Consumer<FrameParticle.ParticlePattern> onSelect, Runnable onBack) {
        ParticlePatternPickerGui gui = new ParticlePatternPickerGui(
                plugin, viewer, particle, animationName, previewOrigin, page, onSelect, onBack);
        viewer.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        FrameParticle.ParticlePattern[] all = FrameParticle.ParticlePattern.values();
        int totalPages = Math.max(1, (int) Math.ceil((double) all.length / GRID_SLOTS.length));
        int start = page * GRID_SLOTS.length;

        inventory.setItem(4, new ItemBuilder(particle.getPattern().getIcon())
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("particle patterns") + " &7(" + all.length + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current") + ": &b" + particle.getPattern().getDisplayName(),
                        "",
                        "&a▸ " + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("select pattern"),
                        "&d▸ " + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("live 2s preview")
                )
                .glow(true)
                .hideFlags()
                .build());

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            int slot = GRID_SLOTS[i];
            if (idx >= all.length) {
                inventory.setItem(slot, new ItemBuilder(Material.LIGHT_GRAY_STAINED_GLASS_PANE).name(" ").build());
                continue;
            }
            FrameParticle.ParticlePattern pat = all[idx];
            boolean selected = particle.getPattern() == pat;
            inventory.setItem(slot, new ItemBuilder(pat.getIcon())
                    .name((selected ? "&a&l" : "&f&l") + pat.getDisplayName())
                    .lore(
                            "&7" + pat.getDescription(),
                            "",
                            selected ? "&a✔ " + SmallCapsUtil.toSmallCaps("currently selected")
                                     : "&a▸ " + SmallCapsUtil.toSmallCaps("left-click: select"),
                            "&d▸ " + SmallCapsUtil.toSmallCaps("right-click: preview pattern (2s)")
                    )
                    .glow(selected)
                    .hideFlags()
                    .build());
        }

        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back"))
                .build());

        if (page > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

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
            onBack.run();
            return;
        }
        if (slot == 47 && page > 0) {
            clickSound();
            open(plugin, viewer, particle, animationName, previewOrigin, page - 1, onSelect, onBack);
            return;
        }
        if (slot == 51) {
            FrameParticle.ParticlePattern[] all = FrameParticle.ParticlePattern.values();
            int totalPages = Math.max(1, (int) Math.ceil((double) all.length / GRID_SLOTS.length));
            if (page + 1 < totalPages) {
                clickSound();
                open(plugin, viewer, particle, animationName, previewOrigin, page + 1, onSelect, onBack);
            }
            return;
        }

        FrameParticle.ParticlePattern[] all = FrameParticle.ParticlePattern.values();
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                int idx = page * GRID_SLOTS.length + i;
                if (idx < 0 || idx >= all.length) return;
                FrameParticle.ParticlePattern chosen = all[idx];

                if (event.isRightClick()) {
                    FrameParticle previewSnap = particle.copy();
                    previewSnap.setPattern(chosen);
                    Location origin = previewOrigin != null
                            ? previewOrigin
                            : viewer.getLocation().clone().add(0, 1.2, 0);
                    plugin.getMessageManager().send(viewer, "particle.previewed",
                            "%particle%", chosen.getDisplayName());
                    previewSnap.previewForTwoSeconds(plugin, viewer, animationName, origin,
                            () -> open(plugin, viewer, particle, animationName, previewOrigin, page, onSelect, onBack));
                } else {
                    clickSound();
                    onSelect.accept(chosen);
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
