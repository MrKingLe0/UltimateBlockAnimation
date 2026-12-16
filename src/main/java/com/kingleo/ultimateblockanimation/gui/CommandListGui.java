package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.CommandAction;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Paginated 54-slot GUI for viewing, adding, toggling, testing, and deleting
 * per-animation (frameIndex == -1) or per-frame (frameIndex >= 0) CommandActions.
 */
public final class CommandListGui implements MenuHolder {

    private static final int[] ITEM_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex; // -1 = animation-level, >= 0 = frame-level
    private final int page;
    private final Inventory inventory;

    public CommandListGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, int frameIndex, int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        int totalPages = Math.max(1, (int) Math.ceil((double) getCommands().size() / ITEM_SLOTS.length));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        String scopeTitle = isFrameScope()
                ? ("frame #" + (frameIndex + 1) + " commands")
                : ("animation commands");
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(scopeTitle) + " &8| &f" + animation.getName()));
        render();
    }

    public static void openForAnimation(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int page) {
        CommandListGui gui = new CommandListGui(plugin, player, animation, -1, page);
        player.openInventory(gui.getInventory());
    }

    public static void openForFrame(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int frameIndex, int page) {
        if (frameIndex < 0 || frameIndex >= animation.getFrameCount()) {
            FrameListGui.open(plugin, player, animation, 0);
            return;
        }
        CommandListGui gui = new CommandListGui(plugin, player, animation, frameIndex, page);
        player.openInventory(gui.getInventory());
    }

    private boolean isFrameScope() {
        return frameIndex >= 0;
    }

    private List<CommandAction> getCommands() {
        if (isFrameScope()) {
            AnimationFrame frame = animation.getFrame(frameIndex);
            return frame != null ? frame.getCommands() : List.of();
        }
        return animation.getCommands();
    }

    private void addCommand(CommandAction action) {
        if (isFrameScope()) {
            AnimationFrame frame = animation.getFrame(frameIndex);
            if (frame != null) frame.addCommand(action);
        } else {
            animation.addCommand(action);
        }
    }

    private void removeCommand(int idx) {
        if (isFrameScope()) {
            AnimationFrame frame = animation.getFrame(frameIndex);
            if (frame != null) frame.removeCommand(idx);
        } else {
            animation.removeCommand(idx);
        }
    }

    private void clearCommands() {
        if (isFrameScope()) {
            AnimationFrame frame = animation.getFrame(frameIndex);
            if (frame != null) frame.clearCommands();
        } else {
            animation.clearCommands();
        }
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.BLUE_STAINED_GLASS_PANE);

        List<CommandAction> commands = getCommands();
        int perPage = ITEM_SLOTS.length;
        int totalPages = Math.max(1, (int) Math.ceil((double) commands.size() / perPage));
        int safePage = Math.min(page, totalPages - 1);
        int start = safePage * perPage;

        // Slot 4: Header
        String scopeLabel = isFrameScope()
                ? "Frame #" + (frameIndex + 1) + " of " + animation.getName()
                : "Animation: " + animation.getName();
        inventory.setItem(4, new ItemBuilder(Material.COMMAND_BLOCK)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(isFrameScope() ? "frame commands" : "animation commands")
                        + " &7(" + commands.size() + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("scope") + ": &f" + scopeLabel,
                        "&7" + SmallCapsUtil.toSmallCaps("placeholders") + ": &b%player%&7, &b%animation%&7, &b%frame%&7, &b%frames%",
                        "&7" + SmallCapsUtil.toSmallCaps("coords") + ": &b%world%&7, &b%x%&7, &b%y%&7, &b%z%",
                        "",
                        "&7" + SmallCapsUtil.toSmallCaps("each command has its own trigger, delay, executor, & filter.")
                )
                .glow(!commands.isEmpty())
                .build());

        // Populate command slots
        for (int slotIdx = 0; slotIdx < perPage; slotIdx++) {
            int cmdIdx = start + slotIdx;
            int guiSlot = ITEM_SLOTS[slotIdx];
            if (cmdIdx >= commands.size()) {
                inventory.setItem(guiSlot, new ItemBuilder(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                        .name("&8" + SmallCapsUtil.toSmallCaps("empty slot"))
                        .build());
                continue;
            }
            CommandAction action = commands.get(cmdIdx);
            Material icon = action.isEnabled() ? action.getExecutor().getIcon() : Material.GRAY_DYE;
            String radiusLabel = action.getRadius() <= 0.0 ? "Auto" : ((int) action.getRadius() + "m");

            inventory.setItem(guiSlot, new ItemBuilder(icon)
                    .name((action.isEnabled() ? "&a&l" : "&8&l") + "#" + (cmdIdx + 1) + " &f" + action.getShortCommandPreview(32))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("status") + ": " + (action.isEnabled() ? "&aEnabled" : "&cDisabled"),
                            "&7" + SmallCapsUtil.toSmallCaps("trigger") + ": &d" + action.getTrigger().getDisplayName(),
                            "&7" + SmallCapsUtil.toSmallCaps("executor") + ": &e" + action.getExecutor().getDisplayName(),
                            "&7" + SmallCapsUtil.toSmallCaps("target") + ": &b" + action.getTargetScope().getDisplayName(),
                            "&7" + SmallCapsUtil.toSmallCaps("delay") + ": &f" + action.getDelayTicks() + "t &8| &7"
                                    + SmallCapsUtil.toSmallCaps("radius") + ": &f" + radiusLabel + " &8| &7"
                                    + SmallCapsUtil.toSmallCaps("chance") + ": &f" + action.getChance() + "%",
                            "&7" + SmallCapsUtil.toSmallCaps("filter") + ": &6" + action.describeExtraCondition(),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("edit settings"),
                            "&a▸ " + SmallCapsUtil.toSmallCaps("shift + left") + ": &f" + SmallCapsUtil.toSmallCaps("test run now"),
                            "&b▸ " + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("toggle on / off"),
                            "&c▸ " + SmallCapsUtil.toSmallCaps("shift + right") + ": &f" + SmallCapsUtil.toSmallCaps("delete")
                    )
                    .glow(action.isEnabled())
                    .hideFlags()
                    .build());
        }

        // Bottom row controls
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps(isFrameScope() ? "back to frame editor" : "back to animation"))
                .build());

        if (safePage > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page") + " &7(" + safePage + "/" + totalPages + ")")
                    .build());
        }

        inventory.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&l+ " + SmallCapsUtil.toSmallCaps("add new command"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("type any minecraft command in chat."),
                        "&7" + SmallCapsUtil.toSmallCaps("example: ") + "&fparticle flame %x% %y% %z% 1 1 1 0.05 20",
                        "&7" + SmallCapsUtil.toSmallCaps("example: ") + "&fgive %player% diamond 1",
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to add command")
                )
                .glow(true)
                .build());

        if (safePage + 1 < totalPages) {
            inventory.setItem(51, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e" + SmallCapsUtil.toSmallCaps("next page") + " » &7(" + (safePage + 2) + "/" + totalPages + ")")
                    .build());
        }

        if (!commands.isEmpty()) {
            inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                    .name("&c&l" + SmallCapsUtil.toSmallCaps("clear all commands"))
                    .lore("&4" + SmallCapsUtil.toSmallCaps("shift + click to remove all " + commands.size() + " commands"))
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
            openParent();
            return;
        }
        if (slot == 47 && page > 0) {
            clickSound();
            reopen(page - 1);
            return;
        }
        if (slot == 51) {
            int totalPages = Math.max(1, (int) Math.ceil((double) getCommands().size() / ITEM_SLOTS.length));
            if (page + 1 < totalPages) {
                clickSound();
                reopen(page + 1);
            }
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        if (slot == 49) {
            clickSound();
            viewer.closeInventory();
            viewer.sendMessage(ColorUtil.colorize("&#9B5DE5&lᴜʙᴀ &8» " + SmallCapsUtil.toSmallCaps("&etype the command in chat &7(without leading '/', or type '&ccancel&7'):")));
            viewer.sendMessage(ColorUtil.colorize(SmallCapsUtil.toSmallCaps("&7placeholders: ") + "&b%player%&7, &b%animation%&7, &b%frame%&7, &b%frames%&7, &b%world%&7, &b%x%&7, &b%y%&7, &b%z%"));
            plugin.getChatInputManager().requestInput(viewer, input -> {
                String normalized = CommandAction.normalizeCommand(input);
                if (normalized.isEmpty()) {
                    viewer.sendMessage(ColorUtil.colorize("&#9B5DE5&lᴜʙᴀ &8» " + SmallCapsUtil.toSmallCaps("&ccommand cannot be empty.")));
                    reopen(page);
                    return;
                }
                CommandAction.CommandTrigger defaultTrigger = isFrameScope()
                        ? CommandAction.CommandTrigger.ON_FRAME_RENDER
                        : CommandAction.CommandTrigger.ON_PLAY_START;
                CommandAction action = new CommandAction(normalized, defaultTrigger);
                addCommand(action);
                plugin.getAnimationManager().save(animation);
                int newIndex = getCommands().size() - 1;
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                CommandEditGui.open(plugin, viewer, animation, frameIndex, newIndex);
            }, () -> reopen(page));
            return;
        }

        if (slot == 53 && event.getClick() == ClickType.SHIFT_LEFT || (slot == 53 && event.getClick() == ClickType.SHIFT_RIGHT)) {
            if (!getCommands().isEmpty()) {
                clearCommands();
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.0f);
                reopen(0);
            }
            return;
        }

        // Check command grid slots
        for (int slotIdx = 0; slotIdx < ITEM_SLOTS.length; slotIdx++) {
            if (ITEM_SLOTS[slotIdx] == slot) {
                int cmdIdx = page * ITEM_SLOTS.length + slotIdx;
                List<CommandAction> list = getCommands();
                if (cmdIdx < 0 || cmdIdx >= list.size()) return;
                CommandAction action = list.get(cmdIdx);

                if (event.getClick() == ClickType.LEFT) {
                    clickSound();
                    CommandEditGui.open(plugin, viewer, animation, frameIndex, cmdIdx);
                } else if (event.getClick() == ClickType.SHIFT_LEFT) {
                    plugin.getCommandExecutionManager().testRun(viewer, animation, Math.max(0, frameIndex), action);
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.4f);
                    viewer.sendMessage(ColorUtil.colorize("&#9B5DE5&lᴜʙᴀ &8» " + SmallCapsUtil.toSmallCaps("&atest-ran command: ") + "&f/" + action.getCommand()));
                } else if (event.getClick() == ClickType.RIGHT) {
                    action.setEnabled(!action.isEnabled());
                    plugin.getAnimationManager().save(animation);
                    clickSound();
                    render();
                } else if (event.getClick() == ClickType.SHIFT_RIGHT) {
                    removeCommand(cmdIdx);
                    plugin.getAnimationManager().save(animation);
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    reopen(page);
                }
                return;
            }
        }
    }

    private void openParent() {
        if (isFrameScope()) {
            SingleFrameEditGui.open(plugin, viewer, animation, frameIndex);
        } else {
            AnimationEditGui.open(plugin, viewer, animation);
        }
    }

    private void reopen(int targetPage) {
        if (isFrameScope()) {
            openForFrame(plugin, viewer, animation, frameIndex, targetPage);
        } else {
            openForAnimation(plugin, viewer, animation, targetPage);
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
