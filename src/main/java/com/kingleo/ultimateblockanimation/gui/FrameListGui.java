package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameConditionAction;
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
 * Framed paginated GUI listing every frame of an animation with Small Caps styling,
 * air-aware block counts, durations, particles, and jump/skip badges.
 */
public final class FrameListGui implements MenuHolder {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int page;
    private final Inventory inventory;

    public FrameListGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.page = Math.max(0, page);
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("frames") + ": &f" + animation.getName()
                        + " &7(P" + (this.page + 1) + ")"));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int page) {
        FrameListGui gui = new FrameListGui(plugin, player, animation, page);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.BLUE_STAINED_GLASS_PANE);

        int total = animation.getFrameCount();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) GRID_SLOTS.length));
        int clampedPage = Math.min(page, totalPages - 1);
        int start = clampedPage * GRID_SLOTS.length;

        boolean includeAir = animation.isIncludeAir();

        inventory.setItem(4, new ItemBuilder(Material.BOOKSHELF)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("all frames") + " &7(" + total + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("animation") + ": &f" + animation.getName(),
                        "&7" + SmallCapsUtil.toSmallCaps("click any frame to edit its settings,") ,
                        "&7" + SmallCapsUtil.toSmallCaps("sounds, particles, commands, or rules.")
                )
                .glow(total > 0)
                .build());

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int frameIdx = start + i;
            int slot = GRID_SLOTS[i];
            if (frameIdx >= total) {
                inventory.setItem(slot, GuiStyle.emptySlotPane(
                        total == 0 && i == 10 ? "&8" + SmallCapsUtil.toSmallCaps("no frames captured yet") : " "));
                continue;
            }
            AnimationFrame frame = animation.getFrame(frameIdx);
            String delayText = frame.getDelayTicks() < 0
                    ? animation.getDefaultDelayTicks() + "t &7(" + SmallCapsUtil.toSmallCaps("default") + ")"
                    : frame.getDelayTicks() + "t &b(" + SmallCapsUtil.toSmallCaps("custom") + ")";

            String blocksText = includeAir
                    ? "&f" + frame.getVolume() + " &8(" + frame.getNonAirBlockCount() + " solid + " + (frame.getVolume() - frame.getNonAirBlockCount()) + " air)"
                    : "&f" + frame.getNonAirBlockCount() + " solid &8(" + SmallCapsUtil.toSmallCaps("air ignored") + ")";

            boolean hasRule = frame.getConditionAction() != FrameConditionAction.NONE;

            ItemStack item = new ItemBuilder(hasRule ? Material.GLOW_ITEM_FRAME : Material.ITEM_FRAME)
                    .amount(Math.min(64, frameIdx + 1))
                    .name("&e&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIdx + 1)))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("blocks") + ": " + blocksText,
                            "&7" + SmallCapsUtil.toSmallCaps("entities") + ": &f" + frame.getEntities().size()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("particles") + ": &d" + frame.getParticles().size(),
                            "&7" + SmallCapsUtil.toSmallCaps("duration") + ": &f" + delayText,
                            "&7" + SmallCapsUtil.toSmallCaps("rule") + ": " + (hasRule ? "&d" + frame.describeConditionRule() : "&7" + SmallCapsUtil.toSmallCaps("none")),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("left-click: edit frame / duration / jump"),
                            "&a▸ " + SmallCapsUtil.toSmallCaps("right-click: load into world")
                    )
                    .glow(hasRule)
                    .build();
            inventory.setItem(slot, item);
        }

        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to animation gui"))
                .build());

        if (clampedPage > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

        inventory.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&l+ " + SmallCapsUtil.toSmallCaps("capture new frame"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("captures current world blocks as frame #" + (total + 1)))
                .build());

        if (clampedPage + 1 < totalPages) {
            inventory.setItem(51, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e" + SmallCapsUtil.toSmallCaps("next page") + " »")
                    .build());
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                int frameIndex = page * GRID_SLOTS.length + i;
                if (frameIndex >= animation.getFrameCount()) return;
                if (event.isRightClick()) {
                    if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
                        plugin.getMessageManager().send(viewer, "general.no-permission");
                        return;
                    }
                    plugin.getPlaybackManager().stop(animation.getName());
                    plugin.getAnimationManager().applyFrameReal(animation, animation.getFrame(frameIndex), null);
                    viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
                    plugin.getMessageManager().send(viewer, "frame.loaded",
                            "%index%", String.valueOf(frameIndex + 1),
                            "%name%", animation.getName());
                } else {
                    viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                    SingleFrameEditGui.open(plugin, viewer, animation, frameIndex);
                }
                return;
            }
        }

        switch (slot) {
            case 45 -> {
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                AnimationEditGui.open(plugin, viewer, animation);
            }
            case 47 -> {
                if (page > 0) {
                    viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                    open(plugin, viewer, animation, page - 1);
                }
            }
            case 49 -> {
                if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
                    plugin.getMessageManager().send(viewer, "general.no-permission");
                    return;
                }
                EditorManager.EditorSession editSession = plugin.getEditorManager().getSession(viewer.getUniqueId());
                boolean editingThis = editSession != null && editSession.animationName.equalsIgnoreCase(animation.getName());
                AnimationFrame sourceParticlesFrame = null;
                if (animation.getFrameCount() > 0) {
                    int srcIdx = editingThis
                            ? Math.max(0, Math.min(editSession.currentFrameIndex, animation.getFrameCount() - 1))
                            : animation.getFrameCount() - 1;
                    sourceParticlesFrame = animation.getFrame(srcIdx);
                }
                AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, -1);
                if (captured != null) {
                    captured.copyParticlesFrom(sourceParticlesFrame);
                    animation.addFrame(captured);
                    if (editingThis) {
                        editSession.currentFrameIndex = animation.getFrameCount() - 1;
                        plugin.getEditorManager().refreshEditorItem(viewer, animation, editSession);
                    }
                    plugin.getAnimationManager().save(animation);
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                    plugin.getMessageManager().send(viewer, "frame.added",
                            "%index%", String.valueOf(animation.getFrameCount()),
                            "%name%", animation.getName(),
                            "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                            "%entities%", String.valueOf(captured.getEntities().size()));
                    render();
                }
            }
            case 51 -> {
                int totalPages = Math.max(1, (int) Math.ceil(animation.getFrameCount() / (double) GRID_SLOTS.length));
                if (page + 1 < totalPages) {
                    viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                    open(plugin, viewer, animation, page + 1);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
