package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameConditionAction;
import com.kingleo.ultimateblockanimation.model.FrameConditionType;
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
import java.util.List;

/**
 * Dedicated Frame Jump / Skip Rule Editor GUI using visual sub-pickers instead of loop-clicking.
 */
public final class FrameRuleGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final Inventory inventory;

    public FrameRuleGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, int frameIndex) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.inventory = Bukkit.createInventory(this, 36,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1) + " rule")));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int frameIndex) {
        if (frameIndex < 0 || frameIndex >= animation.getFrameCount()) {
            FrameListGui.open(plugin, player, animation, 0);
            return;
        }
        FrameRuleGui gui = new FrameRuleGui(plugin, player, animation, frameIndex);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.LIME_STAINED_GLASS_PANE);

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) return;

        FrameConditionAction action = frame.getConditionAction();
        FrameConditionType condType = frame.getConditionType();

        // Slot 10: Action Selector
        Material actionIcon = switch (action) {
            case NONE -> Material.BARRIER;
            case SKIP -> Material.FEATHER;
            case JUMP -> Material.ENDER_PEARL;
        };
        inventory.setItem(10, new ItemBuilder(actionIcon)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("rule action") + ": &f" + action.getDisplayName())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("choose what happens when triggered:"),
                        "&7None, Skip Frame, or Jump to Frame.",
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose action")
                )
                .glow(action != FrameConditionAction.NONE)
                .build());

        // Slot 12: Condition Type Selector
        inventory.setItem(12, new ItemBuilder(iconForConditionType(condType))
                .name("&b&l" + SmallCapsUtil.toSmallCaps("condition type") + ": &f" + condType.getDisplayName())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("choose when this rule triggers."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose condition")
                )
                .glow(condType != FrameConditionType.NONE)
                .hideFlags()
                .build());

        // Slot 14: Condition Value
        String valDisplay = frame.getConditionValue().isEmpty()
                ? "&7(" + SmallCapsUtil.toSmallCaps("default / empty") + ")"
                : "&a" + frame.getConditionValue();
        boolean isItemCond = condType == FrameConditionType.HAS_ITEM;
        Material valIcon = Material.NAME_TAG;
        if (isItemCond && !frame.getConditionValue().isEmpty()) {
            Material matched = com.kingleo.ultimateblockanimation.model.PlayCondition.ItemSlotRule.parseMaterial(frame.getConditionValue().split(",")[0]);
            if (matched != null && !matched.isAir()) valIcon = matched;
        }
        inventory.setItem(14, new ItemBuilder(valIcon)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("condition value") + ": " + valDisplay)
                .lore(isItemCond
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("item required for this frame rule."),
                                "",
                                "&e▸ " + SmallCapsUtil.toSmallCaps("left-click: open item picker"),
                                "&c▸ " + SmallCapsUtil.toSmallCaps("right-click: clear")
                        }
                        : new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("distance, permission, item, or % chance"),
                                "",
                                "&a" + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("type value in chat"),
                                "&d" + SmallCapsUtil.toSmallCaps("shift + left") + ": &f" + SmallCapsUtil.toSmallCaps("open item picker"),
                                "&c" + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("clear")
                        })
                .hideFlags()
                .build());

        // Slot 16: Jump Target Frame
        inventory.setItem(16, new ItemBuilder(Material.COMPASS)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("jump target") + ": &fFrame #" + (frame.getJumpTargetFrame() + 1))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("destination frame when action is jump."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to pick target frame")
                )
                .glow(action == FrameConditionAction.JUMP)
                .build());

        // Bottom Row
        inventory.setItem(27, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to frame #" + (frameIndex + 1)))
                .build());

        inventory.setItem(31, new ItemBuilder(Material.PAPER)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("active rule summary"))
                .lore("&f" + frame.describeConditionRule())
                .build());

        inventory.setItem(35, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("clear rule"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("resets action, condition & value"))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 27) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            SingleFrameEditGui.open(plugin, viewer, animation, frameIndex);
            return;
        }
        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) {
            FrameListGui.open(plugin, viewer, animation, 0);
            return;
        }

        switch (slot) {
            case 10 -> openActionPicker(frame);
            case 12 -> openConditionTypePicker(frame);
            case 14 -> handleValueClick(event, frame);
            case 16 -> openJumpTargetPicker(frame);
            case 35 -> {
                frame.setConditionAction(FrameConditionAction.NONE);
                frame.setConditionType(FrameConditionType.NONE);
                frame.setConditionValue("");
                frame.setJumpTargetFrame(0);
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.9f);
                render();
            }
            default -> {
            }
        }
    }

    private void openActionPicker(AnimationFrame frame) {
        List<OptionPickerGui.OptionEntry> options = List.of(
                new OptionPickerGui.OptionEntry(Material.BARRIER, "None (Play Normally)",
                        List.of("&7No jump or skip happens on this frame."),
                        frame.getConditionAction() == FrameConditionAction.NONE, () -> {
                    frame.setConditionAction(FrameConditionAction.NONE);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation, frameIndex);
                }),
                new OptionPickerGui.OptionEntry(Material.FEATHER, "Skip Frame",
                        List.of("&7Skips rendering this frame when the", "&7condition below is met."),
                        frame.getConditionAction() == FrameConditionAction.SKIP, () -> {
                    frame.setConditionAction(FrameConditionAction.SKIP);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation, frameIndex);
                }),
                new OptionPickerGui.OptionEntry(Material.ENDER_PEARL, "Jump to Target Frame",
                        List.of("&7Jumps playback directly to the selected", "&7target frame when the condition is met."),
                        frame.getConditionAction() == FrameConditionAction.JUMP, () -> {
                    frame.setConditionAction(FrameConditionAction.JUMP);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation, frameIndex);
                })
        );
        OptionPickerGui.open(viewer, "Select Rule Action", options,
                () -> open(plugin, viewer, animation, frameIndex));
    }

    private void openConditionTypePicker(AnimationFrame frame) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (FrameConditionType type : FrameConditionType.values()) {
            options.add(new OptionPickerGui.OptionEntry(
                    iconForConditionType(type),
                    type.getDisplayName(),
                    List.of("&7" + describeType(type)),
                    frame.getConditionType() == type,
                    () -> {
                        frame.setConditionType(type);
                        plugin.getAnimationManager().save(animation);
                        open(plugin, viewer, animation, frameIndex);
                    }
            ));
        }
        OptionPickerGui.open(viewer, "Select Condition Type", options,
                () -> open(plugin, viewer, animation, frameIndex));
    }

    private void openJumpTargetPicker(AnimationFrame frame) {
        int count = Math.max(1, animation.getFrameCount());
        if (count <= 14) {
            List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                final int targetIdx = i;
                options.add(new OptionPickerGui.OptionEntry(
                        i == frameIndex ? Material.GOLD_BLOCK : Material.ITEM_FRAME,
                        "Frame #" + (i + 1),
                        List.of(i == frameIndex ? "&e(Current Frame)" : "&7Jump playback to Frame #" + (i + 1)),
                        frame.getJumpTargetFrame() == i,
                        () -> {
                            frame.setJumpTargetFrame(targetIdx);
                            plugin.getAnimationManager().save(animation);
                            open(plugin, viewer, animation, frameIndex);
                        }
                ));
            }
            OptionPickerGui.open(viewer, "Pick Jump Target Frame", options,
                    () -> open(plugin, viewer, animation, frameIndex));
        } else {
            List<NumberPickerGui.Preset> presets = List.of(
                    new NumberPickerGui.Preset(1, "Frame #1 (Start)", Material.RECOVERY_COMPASS),
                    new NumberPickerGui.Preset(Math.max(1, count / 4), "Frame #" + Math.max(1, count / 4), Material.ITEM_FRAME),
                    new NumberPickerGui.Preset(Math.max(1, count / 2), "Frame #" + Math.max(1, count / 2) + " (Mid)", Material.ITEM_FRAME),
                    new NumberPickerGui.Preset(count, "Frame #" + count + " (Last)", Material.ENDER_EYE)
            );
            NumberPickerGui.open(plugin, viewer, "Jump Target Frame", "frame",
                    1, count, 1, 5, presets,
                    () -> frame.getJumpTargetFrame() + 1,
                    val -> {
                        frame.setJumpTargetFrame(val - 1);
                        plugin.getAnimationManager().save(animation);
                    },
                    () -> open(plugin, viewer, animation, frameIndex));
        }
    }

    private void handleValueClick(InventoryClickEvent event, AnimationFrame frame) {
        if (event.isRightClick()) {
            frame.setConditionValue("");
            plugin.getAnimationManager().save(animation);
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.9f);
            render();
            return;
        }
        if (event.isShiftClick() || frame.getConditionType() == FrameConditionType.HAS_ITEM) {
            ItemPickerGui.open(plugin, viewer, "Frame Rule Items",
                    () -> {
                        List<String> list = new java.util.ArrayList<>();
                        String raw = frame.getConditionValue();
                        if (raw != null && !raw.isBlank()) {
                            for (String part : raw.split(",")) {
                                String t = part.trim().toUpperCase();
                                if (!t.isEmpty() && com.kingleo.ultimateblockanimation.model.PlayCondition.ItemSlotRule.parseMaterial(t) != null) list.add(t);
                            }
                        }
                        return list;
                    },
                    list -> {
                        if (!list.isEmpty()) {
                            frame.setConditionType(FrameConditionType.HAS_ITEM);
                        }
                        frame.setConditionValue(String.join(",", list));
                        plugin.getAnimationManager().save(animation);
                    },
                    false, () -> false, ignored -> {},
                    () -> open(plugin, viewer, animation, frameIndex));
            return;
        }
        viewer.closeInventory();
        plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "Frame Condition Value");
        plugin.getChatInputManager().requestInput(viewer, input -> {
            frame.setConditionValue(input.equalsIgnoreCase("clear") ? "" : input);
            plugin.getAnimationManager().save(animation);
            open(plugin, viewer, animation, frameIndex);
        }, () -> open(plugin, viewer, animation, frameIndex));
    }

    private Material iconForConditionType(FrameConditionType type) {
        return switch (type) {
            case NONE -> Material.GRAY_DYE;
            case NIGHT -> Material.BLACK_BED;
            case DAY -> Material.SUNFLOWER;
            case PLAYER_NEARBY -> Material.SPYGLASS;
            case HAS_PERMISSION -> Material.NAME_TAG;
            case HAS_ITEM -> Material.DIAMOND_SWORD;
            case RANDOM_CHANCE -> Material.RABBIT_FOOT;
        };
    }

    private String describeType(FrameConditionType type) {
        return switch (type) {
            case NONE -> "Always triggers the action (unconditional).";
            case NIGHT -> "Triggers when world time is nighttime.";
            case DAY -> "Triggers when world time is daytime.";
            case PLAYER_NEARBY -> "Triggers when a player is within Value blocks (default 16).";
            case HAS_PERMISSION -> "Triggers when a nearby player has Value permission.";
            case HAS_ITEM -> "Triggers when a nearby player holds/wears Value item.";
            case RANDOM_CHANCE -> "Triggers randomly at Value% chance (e.g. 50).";
        };
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
