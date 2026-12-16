package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.CommandAction;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.ArrayList;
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
 * Dedicated 45-slot visual editor for a single CommandAction (text, trigger, executor,
 * target scope, tick delay, radius, chance, extra condition filter, enable toggle, and test run).
 */
public final class CommandEditGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex; // -1 = animation-level, >= 0 = frame-level
    private final int commandIndex;
    private final Inventory inventory;

    public CommandEditGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, int frameIndex, int commandIndex) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.commandIndex = commandIndex;
        this.inventory = Bukkit.createInventory(this, 45,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("edit command #" + (commandIndex + 1))));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int frameIndex, int commandIndex) {
        CommandAction action = resolveAction(animation, frameIndex, commandIndex);
        if (action == null) {
            if (frameIndex >= 0) {
                CommandListGui.openForFrame(plugin, player, animation, frameIndex, 0);
            } else {
                CommandListGui.openForAnimation(plugin, player, animation, 0);
            }
            return;
        }
        CommandEditGui gui = new CommandEditGui(plugin, player, animation, frameIndex, commandIndex);
        player.openInventory(gui.getInventory());
    }

    private static CommandAction resolveAction(BlockAnimation animation, int frameIndex, int commandIndex) {
        List<CommandAction> list;
        if (frameIndex >= 0) {
            AnimationFrame frame = animation.getFrame(frameIndex);
            if (frame == null) return null;
            list = frame.getCommands();
        } else {
            list = animation.getCommands();
        }
        if (commandIndex < 0 || commandIndex >= list.size()) return null;
        return list.get(commandIndex);
    }

    private boolean isFrameScope() {
        return frameIndex >= 0;
    }

    private CommandAction getAction() {
        return resolveAction(animation, frameIndex, commandIndex);
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.BLUE_STAINED_GLASS_PANE);

        CommandAction action = getAction();
        if (action == null) return;

        String radiusText = action.getRadius() <= 0.0 ? "Auto (PlayCondition / View)" : ((int) action.getRadius() + " blocks");

        // Slot 4: Overview Header
        inventory.setItem(4, new ItemBuilder(Material.COMMAND_BLOCK)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("command #" + (commandIndex + 1))
                        + " " + (action.isEnabled() ? "&a(ON)" : "&c(OFF)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("command") + ": &f/" + action.getCommand(),
                        "&7" + SmallCapsUtil.toSmallCaps("trigger") + ": &d" + action.getTrigger().getDisplayName(),
                        "&7" + SmallCapsUtil.toSmallCaps("executor") + ": &e" + action.getExecutor().getDisplayName(),
                        "&7" + SmallCapsUtil.toSmallCaps("target") + ": &b" + action.getTargetScope().getDisplayName(),
                        "&7" + SmallCapsUtil.toSmallCaps("delay") + ": &f" + action.getDelayTicks() + "t &8| &7"
                                + SmallCapsUtil.toSmallCaps("chance") + ": &f" + action.getChance() + "%"
                )
                .glow(action.isEnabled())
                .build());

        // Row 2: Command Text, Trigger, Executor, Target Scope
        inventory.setItem(10, new ItemBuilder(Material.NAME_TAG)
                .name("&f&l" + SmallCapsUtil.toSmallCaps("command text"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current") + ": &f/" + action.getCommand(),
                        "&7" + SmallCapsUtil.toSmallCaps("placeholders") + ": &b%player% %animation% %frame%",
                        "&7&b%frames% %world% %x% %y% %z%",
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to edit via chat")
                )
                .build());

        inventory.setItem(12, new ItemBuilder(action.getTrigger().getIcon())
                .name("&d&l" + SmallCapsUtil.toSmallCaps("trigger") + ": &f" + action.getTrigger().getDisplayName())
                .lore(
                        "&7" + action.getTrigger().getDescription(),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose trigger")
                )
                .glow(true)
                .build());

        inventory.setItem(14, new ItemBuilder(action.getExecutor().getIcon())
                .name("&e&l" + SmallCapsUtil.toSmallCaps("executor") + ": &f" + action.getExecutor().getDisplayName())
                .lore(
                        "&7" + action.getExecutor().getDescription(),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose executor")
                )
                .build());

        inventory.setItem(16, new ItemBuilder(action.getTargetScope().getIcon())
                .name("&b&l" + SmallCapsUtil.toSmallCaps("target scope") + ": &f" + action.getTargetScope().getDisplayName())
                .lore(
                        "&7" + action.getTargetScope().getDescription(),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose target scope")
                )
                .build());

        // Row 3: Delay, Radius, Chance, Extra Condition Filter
        inventory.setItem(19, new ItemBuilder(Material.CLOCK)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("delay offset") + ": &f" + action.getDelayTicks() + " ticks")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("waits this many ticks after the trigger"),
                        "&7" + SmallCapsUtil.toSmallCaps("before executing (20 ticks = 1 sec)."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to adjust delay")
                )
                .glow(action.getDelayTicks() > 0)
                .build());

        inventory.setItem(21, new ItemBuilder(Material.SPYGLASS)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("target radius") + ": &f" + radiusText)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("max distance from region to target players."),
                        "&7" + SmallCapsUtil.toSmallCaps("set 0 to auto-use animation distance."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to adjust radius")
                )
                .build());

        inventory.setItem(23, new ItemBuilder(Material.RABBIT_FOOT)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("execution chance") + ": &f" + action.getChance() + "%")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("probability this command runs when triggered."),
                        "&7" + SmallCapsUtil.toSmallCaps("100% = always runs."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to adjust chance")
                )
                .build());

        boolean hasExtra = action.getExtraCondition() != CommandAction.ExtraCondition.NONE;
        boolean needsValue = action.getExtraCondition() == CommandAction.ExtraCondition.HAS_PERMISSION
                || action.getExtraCondition() == CommandAction.ExtraCondition.HAS_ITEM;
        List<String> filterLore = new ArrayList<>();
        filterLore.add("&7" + SmallCapsUtil.toSmallCaps("current") + ": &f" + action.describeExtraCondition());
        filterLore.add("&7" + action.getExtraCondition().getDescription());
        filterLore.add("");
        filterLore.add("&e▸ " + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("choose filter type"));
        if (needsValue) {
            filterLore.add("&b▸ " + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("edit filter value"));
        }
        inventory.setItem(25, new ItemBuilder(action.getExtraCondition().getIcon())
                .name("&6&l" + SmallCapsUtil.toSmallCaps("extra condition") + (hasExtra ? " &a(Active)" : " &7(None)"))
                .lore(filterLore)
                .glow(hasExtra)
                .build());

        // Bottom Row
        inventory.setItem(36, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to command list"))
                .build());

        inventory.setItem(39, new ItemBuilder(action.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name((action.isEnabled() ? "&a&l" : "&c&l") + SmallCapsUtil.toSmallCaps("status") + ": "
                        + (action.isEnabled() ? "&aENABLED" : "&cDISABLED"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("click to toggle this command on or off."))
                .glow(action.isEnabled())
                .build());

        inventory.setItem(41, new ItemBuilder(Material.EMERALD)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("test run command now"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("immediately runs this command targeting you"),
                        "&7" + SmallCapsUtil.toSmallCaps("so you can verify syntax & placeholders."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to test run")
                )
                .glow(true)
                .build());

        inventory.setItem(44, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("delete command"))
                .lore("&4" + SmallCapsUtil.toSmallCaps("shift + click to permanently delete"))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 45) return;

        if (slot == 36) {
            clickSound();
            openList();
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        CommandAction action = getAction();
        if (action == null) {
            openList();
            return;
        }

        switch (slot) {
            case 10 -> {
                clickSound();
                viewer.closeInventory();
                viewer.sendMessage(ColorUtil.colorize("&#9B5DE5&lᴜʙᴀ &8» " + SmallCapsUtil.toSmallCaps("&etype the new command in chat &7(or '&ccancel&7'):")));
                viewer.sendMessage(ColorUtil.colorize(SmallCapsUtil.toSmallCaps("&7current: ") + "&f/" + action.getCommand()));
                plugin.getChatInputManager().requestInput(viewer, input -> {
                    String normalized = CommandAction.normalizeCommand(input);
                    if (!normalized.isEmpty()) {
                        action.setCommand(normalized);
                        plugin.getAnimationManager().save(animation);
                        viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                    }
                    open(plugin, viewer, animation, frameIndex, commandIndex);
                }, () -> open(plugin, viewer, animation, frameIndex, commandIndex));
            }
            case 12 -> {
                clickSound();
                openTriggerPicker(action);
            }
            case 14 -> {
                clickSound();
                openExecutorPicker(action);
            }
            case 16 -> {
                clickSound();
                openTargetScopePicker(action);
            }
            case 19 -> {
                clickSound();
                NumberPickerGui.open(plugin, viewer, "Command Delay (Ticks)", "ticks", 0, 12000, 1, 20,
                        List.of(
                                new NumberPickerGui.Preset(0, "Instant (0t)", Material.LIME_DYE),
                                new NumberPickerGui.Preset(5, "0.25s (5t)", Material.SUGAR),
                                new NumberPickerGui.Preset(10, "0.5s (10t)", Material.CLOCK),
                                new NumberPickerGui.Preset(20, "1s (20t)", Material.CLOCK),
                                new NumberPickerGui.Preset(40, "2s (40t)", Material.CLOCK),
                                new NumberPickerGui.Preset(60, "3s (60t)", Material.REPEATER),
                                new NumberPickerGui.Preset(100, "5s (100t)", Material.REPEATER),
                                new NumberPickerGui.Preset(200, "10s (200t)", Material.COMPARATOR),
                                new NumberPickerGui.Preset(600, "30s (600t)", Material.COMPARATOR)
                        ),
                        action::getDelayTicks,
                        val -> {
                            action.setDelayTicks(val);
                            plugin.getAnimationManager().save(animation);
                        },
                        () -> open(plugin, viewer, animation, frameIndex, commandIndex));
            }
            case 21 -> {
                clickSound();
                NumberPickerGui.open(plugin, viewer, "Target Radius (Blocks)", "blocks", 0, 256, 1, 10,
                        List.of(
                                new NumberPickerGui.Preset(0, "Auto (0)", Material.COMPASS),
                                new NumberPickerGui.Preset(5, "5 blocks", Material.SPYGLASS),
                                new NumberPickerGui.Preset(10, "10 blocks", Material.SPYGLASS),
                                new NumberPickerGui.Preset(16, "16 blocks", Material.SPYGLASS),
                                new NumberPickerGui.Preset(24, "24 blocks", Material.ENDER_PEARL),
                                new NumberPickerGui.Preset(32, "32 blocks", Material.ENDER_PEARL),
                                new NumberPickerGui.Preset(48, "48 blocks", Material.ENDER_EYE),
                                new NumberPickerGui.Preset(64, "64 blocks", Material.ENDER_EYE),
                                new NumberPickerGui.Preset(128, "128 blocks", Material.BEACON)
                        ),
                        () -> (int) Math.round(action.getRadius()),
                        val -> {
                            action.setRadius(val);
                            plugin.getAnimationManager().save(animation);
                        },
                        () -> open(plugin, viewer, animation, frameIndex, commandIndex));
            }
            case 23 -> {
                clickSound();
                NumberPickerGui.open(plugin, viewer, "Execution Chance (%)", "%", 1, 100, 1, 10,
                        List.of(
                                new NumberPickerGui.Preset(5, "5% (Rare)", Material.COAL),
                                new NumberPickerGui.Preset(10, "10%", Material.IRON_INGOT),
                                new NumberPickerGui.Preset(25, "25%", Material.GOLD_INGOT),
                                new NumberPickerGui.Preset(50, "50% (Half)", Material.DIAMOND),
                                new NumberPickerGui.Preset(75, "75%", Material.EMERALD),
                                new NumberPickerGui.Preset(100, "100% (Always)", Material.NETHER_STAR)
                        ),
                        action::getChance,
                        val -> {
                            action.setChance(val);
                            plugin.getAnimationManager().save(animation);
                        },
                        () -> open(plugin, viewer, animation, frameIndex, commandIndex));
            }
            case 25 -> {
                clickSound();
                if (event.getClick() == ClickType.RIGHT && action.getExtraCondition() == CommandAction.ExtraCondition.HAS_PERMISSION) {
                    promptExtraPermission(action);
                } else if (event.getClick() == ClickType.RIGHT && action.getExtraCondition() == CommandAction.ExtraCondition.HAS_ITEM) {
                    openExtraItemPicker(action);
                } else {
                    openExtraConditionPicker(action);
                }
            }
            case 39 -> {
                action.setEnabled(!action.isEnabled());
                plugin.getAnimationManager().save(animation);
                clickSound();
                render();
            }
            case 41 -> {
                plugin.getCommandExecutionManager().testRun(viewer, animation, Math.max(0, frameIndex), action);
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.4f);
                viewer.sendMessage(ColorUtil.colorize("&#9B5DE5&lᴜʙᴀ &8» " + SmallCapsUtil.toSmallCaps("&atest-ran command: ") + "&f/" + action.getCommand()));
            }
            case 44 -> {
                if (event.isShiftClick()) {
                    if (isFrameScope()) {
                        AnimationFrame frame = animation.getFrame(frameIndex);
                        if (frame != null) frame.removeCommand(commandIndex);
                    } else {
                        animation.removeCommand(commandIndex);
                    }
                    plugin.getAnimationManager().save(animation);
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    openList();
                }
            }
            default -> {
            }
        }
    }

    private void openTriggerPicker(CommandAction action) {
        List<CommandAction.CommandTrigger> valid = CommandAction.CommandTrigger.valuesForScope(isFrameScope());
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (CommandAction.CommandTrigger t : valid) {
            options.add(new OptionPickerGui.OptionEntry(
                    t.getIcon(),
                    t.getDisplayName(),
                    List.of("&7" + t.getDescription()),
                    action.getTrigger() == t,
                    () -> {
                        action.setTrigger(t);
                        plugin.getAnimationManager().save(animation);
                        open(plugin, viewer, animation, frameIndex, commandIndex);
                    }));
        }
        OptionPickerGui.open(viewer, "Select Command Trigger", options,
                () -> open(plugin, viewer, animation, frameIndex, commandIndex));
    }

    private void openExecutorPicker(CommandAction action) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (CommandAction.ExecutorType exec : CommandAction.ExecutorType.values()) {
            options.add(new OptionPickerGui.OptionEntry(
                    exec.getIcon(),
                    exec.getDisplayName(),
                    List.of("&7" + exec.getDescription()),
                    action.getExecutor() == exec,
                    () -> {
                        action.setExecutor(exec);
                        plugin.getAnimationManager().save(animation);
                        open(plugin, viewer, animation, frameIndex, commandIndex);
                    }));
        }
        OptionPickerGui.open(viewer, "Select Command Executor", options,
                () -> open(plugin, viewer, animation, frameIndex, commandIndex));
    }

    private void openTargetScopePicker(CommandAction action) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (CommandAction.TargetScope scope : CommandAction.TargetScope.values()) {
            options.add(new OptionPickerGui.OptionEntry(
                    scope.getIcon(),
                    scope.getDisplayName(),
                    List.of("&7" + scope.getDescription()),
                    action.getTargetScope() == scope,
                    () -> {
                        action.setTargetScope(scope);
                        plugin.getAnimationManager().save(animation);
                        open(plugin, viewer, animation, frameIndex, commandIndex);
                    }));
        }
        OptionPickerGui.open(viewer, "Select Target Scope", options,
                () -> open(plugin, viewer, animation, frameIndex, commandIndex));
    }

    private void openExtraConditionPicker(CommandAction action) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (CommandAction.ExtraCondition cond : CommandAction.ExtraCondition.values()) {
            options.add(new OptionPickerGui.OptionEntry(
                    cond.getIcon(),
                    cond.getDisplayName(),
                    List.of("&7" + cond.getDescription()),
                    action.getExtraCondition() == cond,
                    () -> {
                        action.setExtraCondition(cond);
                        if (cond == CommandAction.ExtraCondition.NONE
                                || cond == CommandAction.ExtraCondition.NIGHT
                                || cond == CommandAction.ExtraCondition.DAY) {
                            action.setExtraConditionValue("");
                            plugin.getAnimationManager().save(animation);
                            open(plugin, viewer, animation, frameIndex, commandIndex);
                        } else if (cond == CommandAction.ExtraCondition.HAS_PERMISSION) {
                            plugin.getAnimationManager().save(animation);
                            promptExtraPermission(action);
                        } else if (cond == CommandAction.ExtraCondition.HAS_ITEM) {
                            plugin.getAnimationManager().save(animation);
                            openExtraItemPicker(action);
                        }
                    }));
        }
        OptionPickerGui.open(viewer, "Select Extra Condition", options,
                () -> open(plugin, viewer, animation, frameIndex, commandIndex));
    }

    private void promptExtraPermission(CommandAction action) {
        viewer.closeInventory();
        viewer.sendMessage(ColorUtil.colorize("&#9B5DE5&lᴜʙᴀ &8» " + SmallCapsUtil.toSmallCaps("&etype the required permission node in chat &7(or '&ccancel&7'):")));
        plugin.getChatInputManager().requestInput(viewer, input -> {
            action.setExtraConditionValue(input.trim());
            plugin.getAnimationManager().save(animation);
            open(plugin, viewer, animation, frameIndex, commandIndex);
        }, () -> open(plugin, viewer, animation, frameIndex, commandIndex));
    }

    private void openExtraItemPicker(CommandAction action) {
        PlayCondition.ItemSlotRule tempRule = new PlayCondition.ItemSlotRule();
        tempRule.setSingle(action.getExtraConditionValue());
        ItemPickerGui.open(plugin, viewer, "Command Item Filter",
                tempRule::getMaterials,
                list -> {
                    tempRule.setMaterials(list);
                    action.setExtraConditionValue(tempRule.toSingleString());
                    plugin.getAnimationManager().save(animation);
                },
                false,
                () -> false,
                ignored -> {
                },
                () -> open(plugin, viewer, animation, frameIndex, commandIndex));
    }

    private void openList() {
        if (isFrameScope()) {
            CommandListGui.openForFrame(plugin, viewer, animation, frameIndex, commandIndex / 21);
        } else {
            CommandListGui.openForAnimation(plugin, viewer, animation, commandIndex / 21);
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
