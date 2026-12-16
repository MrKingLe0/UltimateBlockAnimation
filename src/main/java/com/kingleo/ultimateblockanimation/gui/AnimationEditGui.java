package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.AnimationManager;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.BlockUpdateMode;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import com.kingleo.ultimateblockanimation.model.PlaybackMode;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.io.File;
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
 * Full animation edit GUI (/uba gui <name>) with quick frame controls, air toggle, entity freeze, and play conditions.
 */
public final class AnimationEditGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final Inventory inventory;

    public AnimationEditGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("edit") + ": &f" + animation.getName()));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation) {
        AnimationEditGui gui = new AnimationEditGui(plugin, player, animation);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        boolean playing = plugin.getPlaybackManager().isPlaying(animation.getName());
        boolean paused = plugin.getPlaybackManager().isPaused(animation.getName());
        EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
        boolean editingThis = session != null && session.animationName.equalsIgnoreCase(animation.getName());

        int activeIdx = editingThis ? session.currentFrameIndex : 0;
        String activeFrameLabel = animation.getFrameCount() == 0
                ? "None"
                : ("#" + (Math.min(activeIdx, animation.getFrameCount() - 1) + 1) + " / " + animation.getFrameCount());

        BlockRegion r = animation.getRegion();

        // Slot 4: Info Header
        inventory.setItem(4, new ItemBuilder(Material.STRUCTURE_BLOCK)
                .name("&#9B5DE5&l" + animation.getName())
                .lore(
                        "&7World: &f" + r.getWorldName(),
                        "&7Bounds: &f" + r.getMinX() + "," + r.getMinY() + "," + r.getMinZ()
                                + " &8-> &f" + r.getMaxX() + "," + r.getMaxY() + "," + r.getMaxZ(),
                        "&7Size: &f" + r.getWidth() + "x" + r.getHeight() + "x" + r.getLength()
                                + " &8(" + r.getVolume() + " blocks)",
                        "&7Frames: &e" + animation.getFrameCount() + " &8| &7Active: &f" + activeFrameLabel,
                        "&7Status: " + (playing ? "&aPlaying" : (paused ? "&ePaused" : "&7Stopped"))
                )
                .glow(true)
                .build());

        // Slot 8 (Top-Right Corner): Enter / Exit Editor Mode
        inventory.setItem(8, new ItemBuilder(editingThis ? Material.IRON_DOOR : Material.BLAZE_ROD)
                .name(editingThis
                        ? "&c&l" + SmallCapsUtil.toSmallCaps("exit editor mode")
                        : "&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("enter editor mode"))
                .lore(editingThis
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("removes the editor tool & particle tool"),
                                "&7" + SmallCapsUtil.toSmallCaps("and turns off the region particle box.")
                        }
                        : new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("places the editor tool in hotbar slot 9"),
                                "&7" + SmallCapsUtil.toSmallCaps("(slots 1-8 stay free for building!).")
                        })
                .glow(!editingThis)
                .build());

        // Row 2: Slot 9 (First) = Previous Frame, Slots 11..15 = Workflow & Particle Tool, Slot 17 (Last) = Next Frame
        inventory.setItem(9, new ItemBuilder(Material.ARROW)
                .name("&e&l« " + SmallCapsUtil.toSmallCaps("previous frame"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("active frame") + ": &f" + activeFrameLabel,
                        "&7" + SmallCapsUtil.toSmallCaps("loads the previous frame into the world."))
                .build());

        inventory.setItem(11, new ItemBuilder(Material.NETHER_STAR)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("save / overwrite active frame"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("active frame") + ": &f" + activeFrameLabel,
                        "&7" + SmallCapsUtil.toSmallCaps("saves current world blocks into this frame."))
                .glow(true)
                .build());

        inventory.setItem(12, new ItemBuilder(Material.EMERALD)
                .name("&a&l+ " + SmallCapsUtil.toSmallCaps("capture new frame"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("captures current world blocks as"),
                        "&7" + SmallCapsUtil.toSmallCaps("frame #") + (animation.getFrameCount() + 1) + ".")
                .build());

        inventory.setItem(13, new ItemBuilder(Material.BOOKSHELF)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("all frames manager") + " &7(" + animation.getFrameCount() + ")")
                .lore("&7" + SmallCapsUtil.toSmallCaps("edit single frames, durations, sounds,"),
                        "&7" + SmallCapsUtil.toSmallCaps("particles, commands, reorder, or delete."))
                .build());

        int activeParticleCount = (animation.getFrameCount() > 0 && animation.getFrame(Math.min(activeIdx, animation.getFrameCount() - 1)) != null)
                ? animation.getFrame(Math.min(activeIdx, animation.getFrameCount() - 1)).getParticles().size()
                : 0;
        inventory.setItem(14, new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("particle effects & tool") + " &7(" + activeParticleCount + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("active frame") + ": &f" + activeFrameLabel,
                        "&7" + SmallCapsUtil.toSmallCaps("place 1.21.11+ particles with 16 pattern presets."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("open particle manager gui"),
                        "&d▸ " + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("get particle placement tool")
                )
                .glow(activeParticleCount > 0)
                .build());

        inventory.setItem(15, new ItemBuilder(Material.RECOVERY_COMPASS)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("rewind to frame #1"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("resets playback and loads frame #1."))
                .build());

        inventory.setItem(17, new ItemBuilder(Material.SPECTRAL_ARROW)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("next frame") + " »")
                .lore("&7" + SmallCapsUtil.toSmallCaps("active frame") + ": &f" + activeFrameLabel,
                        "&7" + SmallCapsUtil.toSmallCaps("loads the next frame into the world."))
                .build());

        // Row 4 (Slots 19..25): Core Settings
        inventory.setItem(19, new ItemBuilder(playing ? Material.ORANGE_DYE : Material.LIME_DYE)
                .name(playing ? "&e&lPause Playback" : (paused ? "&a&lResume Playback" : "&a&lPlay Animation"))
                .lore(
                        "&7Mode: &f" + animation.getPlaybackMode().getDisplayName(),
                        "&7Updates: &b" + animation.getUpdateMode().getDisplayName(),
                        playing ? "&eClick to Pause" : "&aClick to Play / Resume"
                )
                .glow(playing)
                .build());

        inventory.setItem(20, new ItemBuilder(Material.RED_DYE)
                .name("&c&lStop Playback")
                .lore(
                        "&7Stops playback and restores",
                        editingThis
                                ? "&7your editing frame (&f" + activeFrameLabel + "&7)."
                                : "&7Frame #1 and client-side viewers."
                )
                .build());

        boolean isReal = animation.getUpdateMode() == BlockUpdateMode.REAL;
        inventory.setItem(21, new ItemBuilder(isReal ? Material.GRASS_BLOCK : Material.GLASS)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("block update mode"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current") + ": " + (isReal ? "&aReal World Blocks" : "&dClient-Side Packets"),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose update mode")
                )
                .build());

        inventory.setItem(22, new ItemBuilder(animation.isIncludeAir() ? Material.WHITE_STAINED_GLASS : Material.STONE)
                .name("&f&lInclude Air Blocks: " + (animation.isIncludeAir() ? "&aON" : "&cOFF"))
                .lore(
                        "&7When ON, air blocks are counted and",
                        "&7placed to clear old blocks between frames.",
                        "&7When OFF, air blocks are ignored.",
                        "&eClick to toggle"
                )
                .glow(animation.isIncludeAir())
                .build());

        inventory.setItem(23, new ItemBuilder(animation.isIncludeEntities() ? Material.ARMOR_STAND : Material.BONE)
                .name("&6&lSave Entities: " + (animation.isIncludeEntities() ? "&aON" : "&cOFF"))
                .lore("&7Saves & spawns non-player entities", "&7inside the region.", "&eClick to toggle")
                .glow(animation.isIncludeEntities())
                .build());

        inventory.setItem(24, new ItemBuilder(animation.isFreezeEntities() ? Material.PACKED_ICE : Material.ICE)
                .name("&b&lFreeze Entity AI & Movement: " + (animation.isFreezeEntities() ? "&aON" : "&cOFF"))
                .lore(
                        "&7Requires Save Entities ON.",
                        "&7Disables AI, gravity, & movement for entities",
                        "&7inside the editor region and during playback.",
                        "&eClick to toggle"
                )
                .glow(animation.isIncludeEntities() && animation.isFreezeEntities())
                .build());

        inventory.setItem(25, new ItemBuilder(animation.isAutoPlay() ? Material.REDSTONE_TORCH : Material.LEVER)
                .name("&a&lAuto-Play on Boot: " + (animation.isAutoPlay() ? "&aON" : "&cOFF"))
                .lore("&7Automatically starts on server boot", "&7(respects Play Conditions).", "&eClick to toggle")
                .glow(animation.isAutoPlay())
                .build());

        // Row 5 (Slots 28, 30, 32, 34): Playback Mode, Timing, Play Conditions, Animation Commands
        inventory.setItem(28, new ItemBuilder(Material.REPEATER)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("playback mode") + ": &f" + animation.getPlaybackMode().getDisplayName())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("choose once, loop, or ping-pong."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose playback mode")
                )
                .build());

        inventory.setItem(30, new ItemBuilder(Material.CLOCK)
                .name("&b&lTiming & Open/Close Settings")
                .lore(
                        "&7Open Delay: &f" + animation.getDefaultDelayTicks() + "t &8| &7Start: &f" + animation.getStartDelayTicks() + "t",
                        "&7After End: &f" + animation.getEndDelayTicks() + "t &8| &7Close: &f"
                                + (animation.getCloseDelayTicks() <= 0 ? "Same" : (animation.getCloseDelayTicks() + "t")),
                        "&7End Action: &f" + animation.getEndAction().getDisplayName(),
                        "&7Auto-Close: " + (animation.isCloseOnConditionLost() ? "&aON" : "&7OFF")
                                + " &8| &7Loop Pause: &f" + animation.getLoopPauseTicks() + "t",
                        "&eClick to adjust"
                )
                .build());

        PlayCondition cond = animation.getPlayCondition();
        int activeConds = cond.getActiveConditionCount();
        inventory.setItem(32, new ItemBuilder(Material.COMPARATOR)
                .name("&6&lPlay Conditions " + (cond.hasAnyCondition() ? "&a(" + activeConds + " Active)" : "&7(None)"))
                .lore(
                        "&7Time: &f" + cond.getTimeCondition().getDisplayName() + " &8| &7Weather: &f" + cond.getWeatherCondition().getDisplayName(),
                        "&7Distance: " + (cond.getPlayerDistance() > 0 ? "&a" + (int) cond.getPlayerDistance() + "m" : "&7Any")
                                + " &8| &7Min Players: " + (cond.getMinPlayers() > 0 ? "&a" + cond.getMinPlayers() : "&7Any"),
                        "&7Redstone: " + (cond.isRequireRedstone() ? "&aYes" : "&7No")
                                + " &8| &7Invert: " + (cond.isInvert() ? "&cON" : "&7OFF"),
                        "&7Perm: " + (cond.getRequiredPermission().isEmpty() ? "&7None" : "&a" + cond.getRequiredPermission())
                                + " &8| &7Item: " + (cond.getRequiredItemMaterial().isEmpty() ? "&7None" : "&a" + cond.getRequiredItemMaterial()),
                        "",
                        "&eClick to configure all 18 Play Conditions"
                )
                .glow(cond.hasAnyCondition())
                .build());

        int cmdCount = animation.getCommands().size();
        inventory.setItem(34, new ItemBuilder(Material.COMMAND_BLOCK)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("animation commands") + (cmdCount > 0 ? " &a(" + cmdCount + ")" : " &7(0)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("run console or player commands on start,"),
                        "&7" + SmallCapsUtil.toSmallCaps("first/last frame, loop, close, stop,"),
                        "&7" + SmallCapsUtil.toSmallCaps("or when play conditions flip."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to manage animation commands")
                )
                .glow(cmdCount > 0)
                .build());

        // Bottom Row
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« Back to All Animations")
                .lore("&7Return to /uba menu")
                .build());

        inventory.setItem(47, new ItemBuilder(Material.ENDER_CHEST)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("export animation (.ubapack)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("exports all frames, entities, sounds,"),
                        "&7" + SmallCapsUtil.toSmallCaps("particles, commands & settings into"),
                        "&7" + SmallCapsUtil.toSmallCaps("one shareable file in exports/."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to export")
                )
                .build());

        inventory.setItem(49, new ItemBuilder(Material.COMPASS)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("redefine region"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("apply your current pos1 / pos2 selection"))
                .build());

        inventory.setItem(51, new ItemBuilder(Material.WRITABLE_BOOK)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("save as animation preset"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("saves this full animation as a reusable"),
                        "&7" + SmallCapsUtil.toSmallCaps("preset in presets/ to place anywhere"),
                        "&7" + SmallCapsUtil.toSmallCaps("with the interactive chat controller."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to save preset")
                )
                .build());

        inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                .name("&c&lDelete Animation")
                .lore("&4Shift + Click to permanently delete")
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }

        EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
        boolean editingThis = session != null && session.animationName.equalsIgnoreCase(animation.getName());

        switch (slot) {
            case 8 -> {
                if (!checkEditPerm()) return;
                viewer.closeInventory();
                if (editingThis) {
                    plugin.getEditorManager().exitEditor(viewer, false);
                } else {
                    plugin.getEditorManager().enterEditor(viewer, animation);
                }
            }
            case 9 -> stepFrame(-1, session, editingThis);
            case 11 -> saveActiveFrame(session, editingThis);
            case 12 -> captureNewFrame(session, editingThis);
            case 13 -> FrameListGui.open(plugin, viewer, animation, 0);
            case 14 -> {
                if (!checkEditPerm()) return;
                if (animation.getFrameCount() == 0) {
                    plugin.getMessageManager().send(viewer, "animation.no-frames", "%name%", animation.getName());
                    return;
                }
                int targetFrame = editingThis
                        ? Math.max(0, Math.min(session.currentFrameIndex, animation.getFrameCount() - 1))
                        : 0;
                if (event.isRightClick()) {
                    if (!editingThis) {
                        plugin.getEditorManager().enterEditor(viewer, animation);
                        session = plugin.getEditorManager().getSession(viewer.getUniqueId());
                    }
                    if (session != null) {
                        session.currentFrameIndex = targetFrame;
                        plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
                    }
                    plugin.getEditorManager().giveParticleTool(viewer, animation);
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
                    plugin.getMessageManager().send(viewer, "particle.tool-given", "%frame%", String.valueOf(targetFrame + 1));
                    viewer.closeInventory();
                } else {
                    clickSound();
                    ParticleListGui.open(plugin, viewer, animation, targetFrame, 0, true);
                }
            }
            case 15 -> {
                if (!checkPlayPerm()) return;
                if (!plugin.getPlaybackManager().rewind(animation)) {
                    plugin.getMessageManager().send(viewer, "animation.no-frames", "%name%", animation.getName());
                    return;
                }
                if (editingThis) {
                    session.currentFrameIndex = 0;
                    plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
                }
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.2f);
                plugin.getMessageManager().send(viewer, "playback.rewound", "%name%", animation.getName());
                render();
            }
            case 17 -> stepFrame(1, session, editingThis);
            case 19 -> togglePlayPause();
            case 20 -> {
                if (!checkPlayPerm()) return;
                boolean stopped = plugin.getPlaybackManager().stop(animation.getName());
                if (stopped) {
                    plugin.getMessageManager().send(viewer, "playback.stopped", "%name%", animation.getName());
                } else if (!editingThis) {
                    plugin.getMessageManager().send(viewer, "playback.not-playing", "%name%", animation.getName());
                }
                if ((stopped || editingThis) && animation.getFrameCount() > 0) {
                    int restoreIdx = editingThis
                            ? Math.max(0, Math.min(session.currentFrameIndex, animation.getFrameCount() - 1))
                            : 0;
                    AnimationFrame restoreFrame = animation.getFrame(restoreIdx);
                    if (restoreFrame != null) {
                        plugin.getAnimationManager().applyFrameReal(animation, restoreFrame, null);
                        viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.2f);
                        plugin.getMessageManager().send(viewer, "frame.loaded",
                                "%index%", String.valueOf(restoreIdx + 1),
                                "%name%", animation.getName());
                    }
                }
                render();
            }
            case 21 -> {
                if (!checkEditPerm()) return;
                openUpdateModePicker();
            }
            case 22 -> {
                if (!checkEditPerm()) return;
                animation.setIncludeAir(!animation.isIncludeAir());
                saveAndClick();
            }
            case 23 -> {
                if (!checkEditPerm()) return;
                animation.setIncludeEntities(!animation.isIncludeEntities());
                if (animation.isIncludeEntities() && animation.isFreezeEntities()) {
                    plugin.getAnimationManager().freezeEntitiesInRegion(animation);
                }
                saveAndClick();
            }
            case 24 -> {
                if (!checkEditPerm()) return;
                animation.setFreezeEntities(!animation.isFreezeEntities());
                if (animation.isIncludeEntities() && animation.isFreezeEntities()) {
                    plugin.getAnimationManager().freezeEntitiesInRegion(animation);
                }
                saveAndClick();
            }
            case 25 -> {
                if (!checkEditPerm()) return;
                animation.setAutoPlay(!animation.isAutoPlay());
                saveAndClick();
            }
            case 28 -> {
                if (!checkEditPerm()) return;
                openPlaybackModePicker();
            }
            case 30 -> TimingSettingsGui.open(plugin, viewer, animation);
            case 32 -> ConditionsGui.open(plugin, viewer, animation);
            case 34 -> CommandListGui.openForAnimation(plugin, viewer, animation, 0);
            case 45 -> MainMenuGui.open(plugin, viewer, 0);
            case 47 -> exportAnimationPack();
            case 49 -> redefineRegion();
            case 51 -> {
                if (!checkEditPerm()) return;
                viewer.closeInventory();
                plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "animation preset name");
                plugin.getChatInputManager().requestInput(viewer, rawName -> {
                    try {
                        File saved = plugin.getAnimationManager().saveAsPreset(animation, rawName);
                        viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
                        plugin.getMessageManager().send(viewer, "placement.preset-saved",
                                "%name%", saved.getName().replace(".ubapack", ""));
                    } catch (Exception ex) {
                        plugin.getMessageManager().send(viewer, "pack.failed", "%error%",
                                ex.getMessage() != null ? ex.getMessage() : "IO error");
                    }
                    open(plugin, viewer, animation);
                }, () -> open(plugin, viewer, animation));
            }
            case 53 -> {
                if (!checkEditPerm() || !event.isShiftClick()) return;
                if (editingThis) {
                    plugin.getEditorManager().exitEditor(viewer, true);
                }
                plugin.getAnimationManager().deleteAnimation(animation.getName());
                plugin.getMessageManager().send(viewer, "animation.deleted", "%name%", animation.getName());
                MainMenuGui.open(plugin, viewer, 0);
            }
            default -> {
            }
        }
    }

    private void stepFrame(int delta, EditorManager.EditorSession session, boolean editingThis) {
        if (!checkEditPerm()) return;
        if (animation.getFrameCount() == 0) {
            plugin.getMessageManager().send(viewer, "animation.no-frames", "%name%", animation.getName());
            return;
        }
        int current = editingThis ? session.currentFrameIndex : 0;
        int next = (current + delta + animation.getFrameCount()) % animation.getFrameCount();
        if (editingThis) {
            session.currentFrameIndex = next;
            plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
        }
        plugin.getPlaybackManager().stop(animation.getName());
        plugin.getAnimationManager().applyFrameReal(animation, animation.getFrame(next), null);
        clickSound();
        plugin.getMessageManager().send(viewer, "frame.loaded",
                "%index%", String.valueOf(next + 1),
                "%name%", animation.getName());
        render();
    }

    private void saveActiveFrame(EditorManager.EditorSession session, boolean editingThis) {
        if (!checkEditPerm()) return;
        if (animation.getFrameCount() == 0) {
            captureNewFrame(session, editingThis);
            return;
        }
        int idx = editingThis ? Math.min(session.currentFrameIndex, animation.getFrameCount() - 1) : 0;
        AnimationFrame existing = animation.getFrame(idx);
        int delay = existing != null ? existing.getDelayTicks() : -1;
        AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, delay);
        if (captured != null) {
            if (existing != null) {
                captured.copyMetaFrom(existing);
            }
            animation.setFrame(idx, captured);
            plugin.getAnimationManager().save(animation);
            if (editingThis) {
                plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
            }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
            plugin.getMessageManager().send(viewer, "frame.saved",
                    "%index%", String.valueOf(idx + 1),
                    "%name%", animation.getName(),
                    "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                    "%entities%", String.valueOf(captured.getEntities().size()));
            render();
        }
    }

    private void captureNewFrame(EditorManager.EditorSession session, boolean editingThis) {
        if (!checkEditPerm()) return;
        AnimationFrame sourceParticlesFrame = null;
        if (animation.getFrameCount() > 0) {
            int srcIdx = editingThis
                    ? Math.max(0, Math.min(session.currentFrameIndex, animation.getFrameCount() - 1))
                    : animation.getFrameCount() - 1;
            sourceParticlesFrame = animation.getFrame(srcIdx);
        }
        AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, -1);
        if (captured != null) {
            captured.copyParticlesFrom(sourceParticlesFrame);
            animation.addFrame(captured);
            if (editingThis) {
                session.currentFrameIndex = animation.getFrameCount() - 1;
                plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
            }
            plugin.getAnimationManager().save(animation);
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.6f);
            plugin.getMessageManager().send(viewer, "frame.added",
                    "%index%", String.valueOf(animation.getFrameCount()),
                    "%name%", animation.getName(),
                    "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                    "%entities%", String.valueOf(captured.getEntities().size()));
            render();
        }
    }

    private void togglePlayPause() {
        if (!checkPlayPerm()) return;
        if (plugin.getPlaybackManager().isPlaying(animation.getName())) {
            plugin.getPlaybackManager().pause(animation.getName());
            plugin.getMessageManager().send(viewer, "playback.paused", "%name%", animation.getName());
        } else if (plugin.getPlaybackManager().isPaused(animation.getName())) {
            plugin.getPlaybackManager().resume(animation.getName());
            plugin.getMessageManager().send(viewer, "playback.resumed", "%name%", animation.getName());
        } else {
            if (!plugin.getPlaybackManager().play(animation, null)) {
                plugin.getMessageManager().send(viewer, "animation.no-frames", "%name%", animation.getName());
            } else {
                plugin.getMessageManager().send(viewer, "playback.started",
                        "%name%", animation.getName(),
                        "%mode%", animation.getPlaybackMode().getDisplayName(),
                        "%update%", animation.getUpdateMode().getDisplayName());
            }
        }
        clickSound();
        render();
    }

    private void exportAnimationPack() {
        if (!checkEditPerm()) return;
        try {
            File outFile = plugin.getAnimationManager().exportAnimation(animation);
            String sizeKb = String.format("%.1f KB", Math.max(0.1, outFile.length() / 1024.0));
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
            plugin.getMessageManager().send(viewer, "pack.exported",
                    "%name%", animation.getName(),
                    "%file%", outFile.getName(),
                    "%size%", sizeKb);
        } catch (Exception ex) {
            plugin.getMessageManager().send(viewer, "pack.failed",
                    "%error%", ex.getMessage() != null ? ex.getMessage() : "IO error");
        }
    }

    private void redefineRegion() {
        if (!checkEditPerm()) return;
        AnimationManager.Selection sel = plugin.getAnimationManager().getSelection(viewer.getUniqueId());
        if (!sel.isComplete()) {
            plugin.getMessageManager().send(viewer, "selection.incomplete");
            return;
        }
        if (!sel.isSameWorld()) {
            plugin.getMessageManager().send(viewer, "selection.different-worlds");
            return;
        }
        BlockRegion region = sel.toRegion();
        int maxVol = plugin.getConfig().getInt("settings.max-region-volume", 32768);
        if (region.getVolume() > maxVol) {
            plugin.getMessageManager().send(viewer, "selection.too-large",
                    "%volume%", String.valueOf(region.getVolume()),
                    "%max%", String.valueOf(maxVol));
            return;
        }
        animation.setRegion(region);
        plugin.getAnimationManager().save(animation);
        plugin.getMessageManager().send(viewer, "animation.region-updated",
                "%name%", animation.getName(),
                "%volume%", String.valueOf(region.getVolume()));
        render();
    }

    private void openUpdateModePicker() {
        List<OptionPickerGui.OptionEntry> options = List.of(
                new OptionPickerGui.OptionEntry(Material.GRASS_BLOCK, "Real World Blocks",
                        List.of("&7Modifies real blocks in the world.", "&7Has collision, lighting, and physics."),
                        animation.getUpdateMode() == BlockUpdateMode.REAL, () -> {
                    plugin.getPlaybackManager().stop(animation.getName());
                    animation.setUpdateMode(BlockUpdateMode.REAL);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                }),
                new OptionPickerGui.OptionEntry(Material.GLASS, "Client-Side Packets",
                        List.of("&7Sends fake block packets to qualifying", "&7players without modifying the real world."),
                        animation.getUpdateMode() == BlockUpdateMode.CLIENT_SIDE, () -> {
                    plugin.getPlaybackManager().stop(animation.getName());
                    animation.setUpdateMode(BlockUpdateMode.CLIENT_SIDE);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                })
        );
        OptionPickerGui.open(viewer, "Select Block Update Mode", options, () -> open(plugin, viewer, animation));
    }

    private void openPlaybackModePicker() {
        List<OptionPickerGui.OptionEntry> options = List.of(
                new OptionPickerGui.OptionEntry(Material.ARROW, "Once",
                        List.of("&7Plays from Frame #1 to the last frame", "&7and stops automatically."),
                        animation.getPlaybackMode() == PlaybackMode.ONCE, () -> {
                    animation.setPlaybackMode(PlaybackMode.ONCE);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                }),
                new OptionPickerGui.OptionEntry(Material.REPEATER, "Loop",
                        List.of("&7Repeats continuously from Frame #1", "&7after reaching the last frame."),
                        animation.getPlaybackMode() == PlaybackMode.LOOP, () -> {
                    animation.setPlaybackMode(PlaybackMode.LOOP);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                }),
                new OptionPickerGui.OptionEntry(Material.SLIME_BALL, "Ping-Pong",
                        List.of("&7Plays forward to the end, then reverses", "&7smoothly back to Frame #1."),
                        animation.getPlaybackMode() == PlaybackMode.PING_PONG, () -> {
                    animation.setPlaybackMode(PlaybackMode.PING_PONG);
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                })
        );
        OptionPickerGui.open(viewer, "Select Playback Mode", options, () -> open(plugin, viewer, animation));
    }

    private void saveAndClick() {
        plugin.getAnimationManager().save(animation);
        clickSound();
        render();
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    private boolean checkEditPerm() {
        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return false;
        }
        return true;
    }

    private boolean checkPlayPerm() {
        if (!viewer.hasPermission("uba.play") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return false;
        }
        return true;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
