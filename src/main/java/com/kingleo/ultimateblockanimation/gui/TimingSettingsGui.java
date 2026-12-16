package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dedicated Timing, Opening/Closing & Performance GUI using visual NumberPickerGui and OptionPickerGui sub-menus.
 */
public final class TimingSettingsGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final Inventory inventory;

    public TimingSettingsGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.inventory = Bukkit.createInventory(this, 45,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("timing & open/close") + ": &f" + animation.getName()));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation) {
        TimingSettingsGui gui = new TimingSettingsGui(plugin, player, animation);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.CYAN_STAINED_GLASS_PANE);

        // Row 2: Opening Speed, Start Delay, Delay After End (Stay Open), Closing Speed
        inventory.setItem(10, new ItemBuilder(Material.CLOCK)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("opening frame delay") + ": &f" + formatTicks(animation.getDefaultDelayTicks()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("time between frames while opening."),
                        "&7" + SmallCapsUtil.toSmallCaps("(20 ticks = 1 second)"),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open delay picker")
                )
                .build());

        inventory.setItem(12, new ItemBuilder(Material.HOPPER)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("start delay (before open)") + ": &f" + formatTicks(animation.getStartDelayTicks()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("wait time before frame #1 begins."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open start delay picker")
                )
                .glow(animation.getStartDelayTicks() > 0)
                .build());

        inventory.setItem(14, new ItemBuilder(Material.BELL)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("delay after end (stay open)") + ": &f" + formatTicks(animation.getEndDelayTicks()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("hold time at the last frame after opening"),
                        "&7" + SmallCapsUtil.toSmallCaps("before closing, reversing, or looping."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open end delay picker")
                )
                .glow(animation.getEndDelayTicks() > 0)
                .build());

        String closeSpeedText = animation.getCloseDelayTicks() <= 0
                ? "&7" + SmallCapsUtil.toSmallCaps("same as opening")
                : "&f" + formatTicks(animation.getCloseDelayTicks());
        inventory.setItem(16, new ItemBuilder(Material.SOUL_LANTERN)
                .name("&3&l" + SmallCapsUtil.toSmallCaps("closing / reverse speed") + ": " + closeSpeedText)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("separate frame speed when closing"),
                        "&7" + SmallCapsUtil.toSmallCaps("(ping-pong, reverse-close, or auto-close)."),
                        "&7" + SmallCapsUtil.toSmallCaps("set to 0 to match opening speed."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open close speed picker")
                )
                .glow(animation.getCloseDelayTicks() > 0)
                .build());

        // Row 3: After-End Action, Loop Pause, Auto-Close on Condition Lost, Condition-Lost Close Delay
        inventory.setItem(19, new ItemBuilder(Material.IRON_DOOR)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("after-end action (once)") + ": &f" + animation.getEndAction().getDisplayName())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("what happens after delay-after-end"),
                        "&7" + SmallCapsUtil.toSmallCaps("finishes in once playback mode."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose end action")
                )
                .glow(animation.getEndAction() != BlockAnimation.EndAction.STAY)
                .build());

        inventory.setItem(21, new ItemBuilder(Material.COMPARATOR)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("loop pause (stay closed)") + ": &f" + formatTicks(animation.getLoopPauseTicks()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("extra pause at frame #1 after closing"),
                        "&7" + SmallCapsUtil.toSmallCaps("before the next cycle opens."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open loop pause picker")
                )
                .glow(animation.getLoopPauseTicks() > 0)
                .build());

        inventory.setItem(23, new ItemBuilder(animation.isCloseOnConditionLost() ? Material.TRIPWIRE_HOOK : Material.LEVER)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("auto-close on cond. lost") + ": " + (animation.isCloseOnConditionLost() ? "&aON" : "&cOFF"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("great for proximity doors & gates!"),
                        "&7" + SmallCapsUtil.toSmallCaps("smoothly plays in reverse to frame #1"),
                        "&7" + SmallCapsUtil.toSmallCaps("when play conditions become false."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle")
                )
                .glow(animation.isCloseOnConditionLost())
                .build());

        inventory.setItem(25, new ItemBuilder(Material.REDSTONE_TORCH)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("close delay (cond. lost)") + ": &f" + formatTicks(animation.getConditionLostDelayTicks()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("wait time after play condition is lost"),
                        "&7" + SmallCapsUtil.toSmallCaps("before auto-closing back to frame #1."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open close delay picker")
                )
                .glow(animation.isCloseOnConditionLost() && animation.getConditionLostDelayTicks() > 0)
                .build());

        // Bottom Row: Back + Performance Settings
        inventory.setItem(36, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to animation gui"))
                .build());

        inventory.setItem(39, new ItemBuilder(Material.SPYGLASS)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("client view distance") + ": &f" + animation.getViewDistance() + " blocks")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("used when block update mode is client-side."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open distance picker")
                )
                .build());

        inventory.setItem(41, new ItemBuilder(animation.isApplyPhysics() ? Material.SAND : Material.BEDROCK)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("block physics") + ": " + (animation.isApplyPhysics() ? "&aON" : "&cOFF"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("keep off so sand, water, & redstone"),
                        "&7" + SmallCapsUtil.toSmallCaps("do not break during animation playback."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle")
                )
                .glow(animation.isApplyPhysics())
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 36) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            AnimationEditGui.open(plugin, viewer, animation);
            return;
        }
        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        switch (slot) {
            case 10 -> openDefaultDelayPicker();
            case 12 -> openStartDelayPicker();
            case 14 -> openEndDelayPicker();
            case 16 -> openCloseDelayPicker();
            case 19 -> openEndActionPicker();
            case 21 -> openLoopPausePicker();
            case 23 -> {
                animation.setCloseOnConditionLost(!animation.isCloseOnConditionLost());
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                render();
            }
            case 25 -> openConditionLostDelayPicker();
            case 39 -> openViewDistancePicker();
            case 41 -> {
                animation.setApplyPhysics(!animation.isApplyPhysics());
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                render();
            }
            default -> {
            }
        }
    }

    private void openDefaultDelayPicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(1, "1 Tick (20 FPS)", Material.SUGAR),
                new NumberPickerGui.Preset(2, "2 Ticks (10 FPS)", Material.FEATHER),
                new NumberPickerGui.Preset(5, "5 Ticks (0.25s)", Material.CLOCK),
                new NumberPickerGui.Preset(10, "10 Ticks (0.5s)", Material.CLOCK),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.BELL),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.OBSIDIAN),
                new NumberPickerGui.Preset(100, "100 Ticks (5s)", Material.BEDROCK)
        );
        NumberPickerGui.open(plugin, viewer, "Opening Frame Delay", "ticks",
                1, 12000, 1, 10, presets,
                animation::getDefaultDelayTicks,
                val -> {
                    animation.setDefaultDelayTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openStartDelayPicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Instant (0t)", Material.LIME_DYE),
                new NumberPickerGui.Preset(10, "10 Ticks (0.5s)", Material.CLOCK),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.CLOCK),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.BELL),
                new NumberPickerGui.Preset(100, "100 Ticks (5s)", Material.HOPPER),
                new NumberPickerGui.Preset(200, "200 Ticks (10s)", Material.OBSIDIAN)
        );
        NumberPickerGui.open(plugin, viewer, "Start Delay (Before Open)", "ticks",
                0, 12000, 5, 20, presets,
                animation::getStartDelayTicks,
                val -> {
                    animation.setStartDelayTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openEndDelayPicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "No Hold (0t)", Material.LIME_DYE),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.CLOCK),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.CLOCK),
                new NumberPickerGui.Preset(60, "60 Ticks (3s)", Material.BELL),
                new NumberPickerGui.Preset(100, "100 Ticks (5s)", Material.GOLD_BLOCK),
                new NumberPickerGui.Preset(200, "200 Ticks (10s)", Material.OBSIDIAN),
                new NumberPickerGui.Preset(600, "600 Ticks (30s)", Material.BEDROCK)
        );
        NumberPickerGui.open(plugin, viewer, "Delay After End (Stay Open)", "ticks",
                0, 12000, 5, 20, presets,
                animation::getEndDelayTicks,
                val -> {
                    animation.setEndDelayTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openCloseDelayPicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Same as Opening (0)", Material.LIME_DYE),
                new NumberPickerGui.Preset(1, "1 Tick (Slam Shut)", Material.SUGAR),
                new NumberPickerGui.Preset(2, "2 Ticks (Fast Close)", Material.FEATHER),
                new NumberPickerGui.Preset(5, "5 Ticks (0.25s)", Material.CLOCK),
                new NumberPickerGui.Preset(10, "10 Ticks (0.5s)", Material.CLOCK),
                new NumberPickerGui.Preset(20, "20 Ticks (1s Slow)", Material.SOUL_LANTERN),
                new NumberPickerGui.Preset(40, "40 Ticks (2s Heavy)", Material.OBSIDIAN)
        );
        NumberPickerGui.open(plugin, viewer, "Closing / Reverse Speed", "ticks",
                0, 12000, 1, 10, presets,
                animation::getCloseDelayTicks,
                val -> {
                    animation.setCloseDelayTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openEndActionPicker() {
        List<OptionPickerGui.OptionEntry> options = List.of(
                new OptionPickerGui.OptionEntry(Material.OAK_DOOR, "Stay at Last Frame",
                        List.of("&7Stays open on the last frame", "&7after Delay After End finishes."),
                        animation.getEndAction() == BlockAnimation.EndAction.STAY, () -> {
                    animation.setEndAction(BlockAnimation.EndAction.STAY);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                }),
                new OptionPickerGui.OptionEntry(Material.RECOVERY_COMPASS, "Snap Back to Frame #1",
                        List.of("&7Waits Delay After End, then instantly", "&7resets back to Frame #1 and stops."),
                        animation.getEndAction() == BlockAnimation.EndAction.RESET_FIRST, () -> {
                    animation.setEndAction(BlockAnimation.EndAction.RESET_FIRST);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                }),
                new OptionPickerGui.OptionEntry(Material.IRON_DOOR, "Play Reverse to Close",
                        List.of("&7Waits Delay After End, then smoothly", "&7plays backwards to Frame #1 and stops."),
                        animation.getEndAction() == BlockAnimation.EndAction.REVERSE_CLOSE, () -> {
                    animation.setEndAction(BlockAnimation.EndAction.REVERSE_CLOSE);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                })
        );
        OptionPickerGui.open(viewer, "After-End Action (Once Mode)", options, () -> open(plugin, viewer, animation));
    }

    private void openLoopPausePicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "No Pause (0t)", Material.LIME_DYE),
                new NumberPickerGui.Preset(10, "10 Ticks (0.5s)", Material.CLOCK),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.CLOCK),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.BELL),
                new NumberPickerGui.Preset(100, "100 Ticks (5s)", Material.COMPARATOR),
                new NumberPickerGui.Preset(200, "200 Ticks (10s)", Material.OBSIDIAN)
        );
        NumberPickerGui.open(plugin, viewer, "Loop Pause (Stay Closed)", "ticks",
                0, 12000, 5, 20, presets,
                animation::getLoopPauseTicks,
                val -> {
                    animation.setLoopPauseTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openConditionLostDelayPicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Instant Close (0t)", Material.LIME_DYE),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.CLOCK),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.CLOCK),
                new NumberPickerGui.Preset(60, "60 Ticks (3s)", Material.BELL),
                new NumberPickerGui.Preset(100, "100 Ticks (5s)", Material.REDSTONE_TORCH),
                new NumberPickerGui.Preset(200, "200 Ticks (10s)", Material.OBSIDIAN)
        );
        NumberPickerGui.open(plugin, viewer, "Close Delay (Condition Lost)", "ticks",
                0, 12000, 5, 20, presets,
                animation::getConditionLostDelayTicks,
                val -> {
                    animation.setConditionLostDelayTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openViewDistancePicker() {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(16, "16 Blocks", Material.LEATHER_BOOTS),
                new NumberPickerGui.Preset(32, "32 Blocks", Material.IRON_BOOTS),
                new NumberPickerGui.Preset(48, "48 Blocks", Material.GOLDEN_BOOTS),
                new NumberPickerGui.Preset(64, "64 Blocks (Default)", Material.SPYGLASS),
                new NumberPickerGui.Preset(96, "96 Blocks", Material.ENDER_EYE),
                new NumberPickerGui.Preset(128, "128 Blocks", Material.BEACON)
        );
        NumberPickerGui.open(plugin, viewer, "Client View Distance", "blocks",
                8, 256, 4, 16, presets,
                animation::getViewDistance,
                val -> {
                    animation.setViewDistance(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private String formatTicks(int ticks) {
        if (ticks == 0) return "0t";
        double secs = ticks / 20.0;
        if (ticks % 20 == 0) {
            return ticks + "t (" + (ticks / 20) + "s)";
        }
        return ticks + "t (" + String.format("%.2fs", secs) + ")";
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
