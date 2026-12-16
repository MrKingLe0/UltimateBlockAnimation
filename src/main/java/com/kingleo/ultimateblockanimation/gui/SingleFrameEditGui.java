package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameConditionAction;
import com.kingleo.ultimateblockanimation.model.FrameSound;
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

import java.util.List;

/**
 * Single-frame editor GUI with dedicated sub-GUIs for Duration, Jump/Skip Rules, and Sound System,
 * plus auto-saving Previous / Next Frame navigation buttons.
 */
public final class SingleFrameEditGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final Inventory inventory;

    public SingleFrameEditGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, int frameIndex) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1)) + " &8| &f" + animation.getName()));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int frameIndex) {
        if (frameIndex < 0 || frameIndex >= animation.getFrameCount()) {
            FrameListGui.open(plugin, player, animation, 0);
            return;
        }
        SingleFrameEditGui gui = new SingleFrameEditGui(plugin, player, animation, frameIndex);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.BLUE_STAINED_GLASS_PANE);

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) {
            return;
        }

        String delayLabel = frame.getDelayTicks() < 0
                ? animation.getDefaultDelayTicks() + " ticks (Default)"
                : frame.getDelayTicks() + " ticks (Custom)";

        boolean includeAir = animation.isIncludeAir();
        String blocksText = includeAir
                ? frame.getVolume() + " (" + frame.getNonAirBlockCount() + " solid + " + (frame.getVolume() - frame.getNonAirBlockCount()) + " air)"
                : frame.getNonAirBlockCount() + " solid (Air ignored)";

        FrameSound snd = frame.getSound();
        String soundSummary = snd.isEnabled()
                ? "&a" + snd.getSoundKey() + " &8(v:" + snd.getVolume() + ", p:" + snd.getPitch() + ")"
                : "&7Disabled";

        // Header (slot 4)
        inventory.setItem(4, new ItemBuilder(Material.ITEM_FRAME)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1) + " of " + animation.getFrameCount()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("blocks") + ": &f" + blocksText,
                        "&7" + SmallCapsUtil.toSmallCaps("entities") + ": &f" + frame.getEntities().size(),
                        "&7" + SmallCapsUtil.toSmallCaps("duration") + ": &b" + delayLabel,
                        "&7" + SmallCapsUtil.toSmallCaps("sound") + ": " + soundSummary,
                        "&7" + SmallCapsUtil.toSmallCaps("rule") + ": &d" + frame.describeConditionRule(),
                        "&7" + SmallCapsUtil.toSmallCaps("particles") + ": &d" + frame.getParticles().size()
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("commands") + ": &a" + frame.getCommands().size()
                )
                .glow(true)
                .build());

        // Row 2: Block & Order Actions (Slots 10..16)
        inventory.setItem(10, new ItemBuilder(Material.LIME_CONCRETE)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("load frame into world"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("places this frame in the region so you can edit it."))
                .build());

        inventory.setItem(11, new ItemBuilder(Material.NETHER_STAR)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("save / overwrite from world"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("re-captures current region blocks into frame #" + (frameIndex + 1) + "."))
                .glow(true)
                .build());

        inventory.setItem(12, new ItemBuilder(Material.EMERALD)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("insert new frame before"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("captures world blocks before frame #" + (frameIndex + 1) + "."))
                .build());

        inventory.setItem(13, new ItemBuilder(Material.DIAMOND)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("duplicate frame"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("creates a copy right after frame #" + (frameIndex + 1) + "."))
                .build());

        inventory.setItem(14, new ItemBuilder(Material.CLOCK)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("frame duration") + ": &f" + delayLabel)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("set a custom tick delay for this frame."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open duration picker")
                )
                .build());

        inventory.setItem(15, new ItemBuilder(Material.PISTON)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("move earlier (left)"))
                .lore(frameIndex > 0
                        ? "&7" + SmallCapsUtil.toSmallCaps("swaps with frame #" + frameIndex)
                        : "&c" + SmallCapsUtil.toSmallCaps("already first frame"))
                .build());

        inventory.setItem(16, new ItemBuilder(Material.STICKY_PISTON)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("move later (right)"))
                .lore(frameIndex + 1 < animation.getFrameCount()
                        ? "&7" + SmallCapsUtil.toSmallCaps("swaps with frame #" + (frameIndex + 2))
                        : "&c" + SmallCapsUtil.toSmallCaps("already last frame"))
                .build());

        // Row 4: Clean Sub-GUI Hubs (Slots 28, 30, 32, 34)
        boolean hasRule = frame.getConditionAction() != FrameConditionAction.NONE;
        inventory.setItem(28, new ItemBuilder(hasRule ? Material.ENDER_PEARL : Material.COMPARATOR)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("jump / skip rule") + (hasRule ? " &a(Active)" : " &7(None)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current") + ": &f" + frame.describeConditionRule(),
                        "&7" + SmallCapsUtil.toSmallCaps("configure skip or jump conditions"),
                        "&7" + SmallCapsUtil.toSmallCaps("in a dedicated rule editor gui."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open rule editor")
                )
                .glow(hasRule)
                .build());

        inventory.setItem(30, new ItemBuilder(snd.isEnabled() ? Material.JUKEBOX : Material.NOTE_BLOCK)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("frame sound system") + (snd.isEnabled() ? " &a(ON)" : " &7(OFF)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("sound") + ": &f" + (snd.isEnabled() ? snd.getSoundKey() : "None"),
                        "&7" + SmallCapsUtil.toSmallCaps("volume") + ": &f" + snd.getVolume()
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("pitch") + ": &f" + snd.getPitch(),
                        "&7" + SmallCapsUtil.toSmallCaps("distance") + ": &f" + (snd.getDistance() <= 0 ? "All World" : ((int) snd.getDistance() + "m")),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open sound editor")
                )
                .glow(snd.isEnabled())
                .build());

        int frameParticleCount = frame.getParticles().size();
        inventory.setItem(32, new ItemBuilder(Material.AMETHYST_CLUSTER)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("frame particle effects") + (frameParticleCount > 0 ? " &a(" + frameParticleCount + ")" : " &7(0)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("attach 1.21.11+ particles & 16 patterns"),
                        "&7" + SmallCapsUtil.toSmallCaps("(star, orb, circle, cube, beams, spiral...)"),
                        "&7" + SmallCapsUtil.toSmallCaps("or grab the particle placement tool."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to manage frame particles")
                )
                .glow(frameParticleCount > 0)
                .build());

        int frameCmdCount = frame.getCommands().size();
        inventory.setItem(34, new ItemBuilder(Material.COMMAND_BLOCK)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("frame commands") + (frameCmdCount > 0 ? " &a(" + frameCmdCount + ")" : " &7(0)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("run commands when this frame renders,"),
                        "&7" + SmallCapsUtil.toSmallCaps("opens (forward), or closes (reverse),"),
                        "&7" + SmallCapsUtil.toSmallCaps("with per-command tick delays & filters."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to manage frame commands")
                )
                .glow(frameCmdCount > 0)
                .build());

        // Bottom Row: Back, Previous Frame (auto-save), Next Frame (auto-save), Delete
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to frame list"))
                .build());

        int count = animation.getFrameCount();
        int prevIdx = (frameIndex - 1 + count) % count;
        int nextIdx = (frameIndex + 1) % count;

        inventory.setItem(47, new ItemBuilder(count > 1 ? Material.SPECTRAL_ARROW : Material.GRAY_DYE)
                .name("&b&l« " + SmallCapsUtil.toSmallCaps("previous frame") + (count > 1 ? " &7(#" + (prevIdx + 1) + ")" : ""))
                .lore(count > 1
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("saves changes first, then opens frame #" + (prevIdx + 1) + "."),
                                "&e" + SmallCapsUtil.toSmallCaps("shift-click") + ": &f" + SmallCapsUtil.toSmallCaps("also load into world")
                        }
                        : new String[]{"&7" + SmallCapsUtil.toSmallCaps("only 1 frame in this animation.")})
                .build());

        inventory.setItem(51, new ItemBuilder(count > 1 ? Material.SPECTRAL_ARROW : Material.GRAY_DYE)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("next frame") + (count > 1 ? " &7(#" + (nextIdx + 1) + ")" : "") + " »")
                .lore(count > 1
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("saves changes first, then opens frame #" + (nextIdx + 1) + "."),
                                "&e" + SmallCapsUtil.toSmallCaps("shift-click") + ": &f" + SmallCapsUtil.toSmallCaps("also load into world")
                        }
                        : new String[]{"&7" + SmallCapsUtil.toSmallCaps("only 1 frame in this animation.")})
                .build());

        inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("delete this frame"))
                .lore("&4" + SmallCapsUtil.toSmallCaps("shift + click to delete frame #" + (frameIndex + 1)))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }
        if (slot == 45) {
            plugin.getAnimationManager().save(animation);
            clickSound();
            FrameListGui.open(plugin, viewer, animation, frameIndex / 45);
            return;
        }
        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) {
            FrameListGui.open(plugin, viewer, animation, 0);
            return;
        }

        switch (slot) {
            case 10 -> {
                plugin.getPlaybackManager().stop(animation.getName());
                plugin.getAnimationManager().applyFrameReal(animation, frame, null);
                clickSound();
                plugin.getMessageManager().send(viewer, "frame.loaded",
                        "%index%", String.valueOf(frameIndex + 1),
                        "%name%", animation.getName());
            }
            case 11 -> {
                AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, frame.getDelayTicks());
                if (captured != null) {
                    captured.copyMetaFrom(frame);
                    animation.setFrame(frameIndex, captured);
                    plugin.getAnimationManager().save(animation);
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                    plugin.getMessageManager().send(viewer, "frame.saved",
                            "%index%", String.valueOf(frameIndex + 1),
                            "%name%", animation.getName(),
                            "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                            "%entities%", String.valueOf(captured.getEntities().size()));
                    render();
                }
            }
            case 12 -> {
                AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, -1);
                if (captured != null) {
                    captured.copyParticlesFrom(frame);
                    animation.insertFrame(frameIndex, captured);
                    plugin.getAnimationManager().save(animation);
                    plugin.getMessageManager().send(viewer, "frame.inserted",
                            "%index%", String.valueOf(frameIndex + 1),
                            "%name%", animation.getName());
                    open(plugin, viewer, animation, frameIndex);
                }
            }
            case 13 -> {
                animation.insertFrame(frameIndex + 1, frame.copy());
                plugin.getAnimationManager().save(animation);
                plugin.getMessageManager().send(viewer, "frame.duplicated",
                        "%index%", String.valueOf(frameIndex + 1),
                        "%name%", animation.getName());
                open(plugin, viewer, animation, frameIndex + 1);
            }
            case 14 -> openDurationPicker(frame);
            case 15 -> {
                if (frameIndex > 0) {
                    animation.moveFrame(frameIndex, frameIndex - 1);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation, frameIndex - 1);
                }
            }
            case 16 -> {
                if (frameIndex + 1 < animation.getFrameCount()) {
                    animation.moveFrame(frameIndex, frameIndex + 1);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation, frameIndex + 1);
                }
            }
            case 28 -> {
                clickSound();
                FrameRuleGui.open(plugin, viewer, animation, frameIndex);
            }
            case 30 -> {
                clickSound();
                FrameSoundGui.open(plugin, viewer, animation, frameIndex);
            }
            case 32 -> {
                clickSound();
                ParticleListGui.open(plugin, viewer, animation, frameIndex, 0, false);
            }
            case 34 -> {
                clickSound();
                CommandListGui.openForFrame(plugin, viewer, animation, frameIndex, 0);
            }
            case 47 -> navigateFrame(-1, event.isShiftClick());
            case 51 -> navigateFrame(1, event.isShiftClick());
            case 53 -> {
                if (!event.isShiftClick()) return;
                animation.removeFrame(frameIndex);
                plugin.getAnimationManager().save(animation);
                plugin.getMessageManager().send(viewer, "frame.deleted",
                        "%index%", String.valueOf(frameIndex + 1),
                        "%name%", animation.getName());
                FrameListGui.open(plugin, viewer, animation, Math.max(0, (frameIndex - 1) / 45));
            }
            default -> {
            }
        }
    }

    private void navigateFrame(int delta, boolean loadIntoWorld) {
        int count = animation.getFrameCount();
        if (count <= 1) {
            return;
        }
        // Save all current changes first
        plugin.getAnimationManager().save(animation);

        int targetIdx = (frameIndex + delta + count) % count;

        EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
        if (session != null && session.animationName.equalsIgnoreCase(animation.getName())) {
            session.currentFrameIndex = targetIdx;
            plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
        }

        if (loadIntoWorld) {
            AnimationFrame targetFrame = animation.getFrame(targetIdx);
            if (targetFrame != null) {
                plugin.getPlaybackManager().stop(animation.getName());
                plugin.getAnimationManager().applyFrameReal(animation, targetFrame, null);
                plugin.getMessageManager().send(viewer, "frame.loaded",
                        "%index%", String.valueOf(targetIdx + 1),
                        "%name%", animation.getName());
            }
        }

        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, delta > 0 ? 1.3f : 0.9f);
        open(plugin, viewer, animation, targetIdx);
    }

    private void openDurationPicker(AnimationFrame frame) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(-1, "Default (" + animation.getDefaultDelayTicks() + "t)", Material.BARRIER),
                new NumberPickerGui.Preset(1, "1 Tick (Fastest)", Material.SUGAR),
                new NumberPickerGui.Preset(2, "2 Ticks", Material.FEATHER),
                new NumberPickerGui.Preset(5, "5 Ticks (0.25s)", Material.CLOCK),
                new NumberPickerGui.Preset(10, "10 Ticks (0.5s)", Material.CLOCK),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.BELL),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.OBSIDIAN)
        );
        NumberPickerGui.open(plugin, viewer, "Frame #" + (frameIndex + 1) + " Duration", "ticks",
                -1, 12000, 1, 10, presets,
                frame::getDelayTicks,
                val -> {
                    frame.setDelayTicks(val <= 0 ? (val < 0 ? -1 : 1) : val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation, frameIndex));
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
