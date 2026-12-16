package com.kingleo.ultimateblockanimation.command;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.gui.AnimationEditGui;
import com.kingleo.ultimateblockanimation.gui.AnimationPresetGui;
import com.kingleo.ultimateblockanimation.gui.ImportListGui;
import com.kingleo.ultimateblockanimation.gui.MainMenuGui;
import com.kingleo.ultimateblockanimation.gui.ParticlePresetGui;
import com.kingleo.ultimateblockanimation.storage.AnimationStorage;
import com.kingleo.ultimateblockanimation.gui.SingleFrameEditGui;
import com.kingleo.ultimateblockanimation.manager.AnimationManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.BlockUpdateMode;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.model.FrameConditionAction;
import com.kingleo.ultimateblockanimation.model.FrameConditionType;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import com.kingleo.ultimateblockanimation.model.PlaybackMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Main /uba command handler and tab completer for UltimateBlockAnimation.
 */
public final class UbaCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ROOT_SUBS = List.of(
            "menu", "gui", "wand", "pos1", "pos2", "deselect", "create", "delete",
            "edit", "exit", "frame", "set", "play", "pause", "resume",
            "rewind", "stop", "presets", "animpresets", "savepreset", "place", "export", "import", "list", "info", "reload", "help"
    );

    private static final List<String> FRAME_ACTIONS = List.of(
            "add", "save", "load", "insert", "duplicate", "delete", "move", "delay", "condition", "gui"
    );

    private static final List<String> SET_KEYS = List.of(
            "updatemode", "includeair", "entities", "freezeentities", "autoplay",
            "mode", "delay", "startdelay", "enddelay", "closedelay", "endaction", "autoclose", "autoclosedelay", "looppause", "physics", "viewdistance",
            "nightonly", "time", "weather", "moonphase", "distance", "minplayers",
            "permission", "item", "invitem", "potion", "gamemode", "xplevel",
            "sneaking", "sprinting", "looking", "redstone", "invert"
    );

    private final UltimateBlockAnimation plugin;
    private final HelpRenderer helpRenderer;

    public UbaCommand(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
        this.helpRenderer = new HelpRenderer(plugin);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (sender instanceof Player p && FrameParticle.isPreviewing(p.getUniqueId())) {
            return true;
        }
        if (sender instanceof Player p && plugin.getPlacementManager().isPlacing(p.getUniqueId())) {
            String subCheck = args.length > 0 ? args[0].toLowerCase() : "";
            boolean allowedInPlacement = subCheck.equals("place") || subCheck.equals("help")
                    || subCheck.equals("list") || subCheck.equals("info") || subCheck.equals("reload");
            if (!allowedInPlacement) {
                p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                plugin.getMessageManager().send(p, "placement.blocked-tool");
                return true;
            }
        }
        if (args.length == 0) {
            if (sender instanceof Player player && (player.hasPermission("uba.menu") || player.hasPermission("uba.admin"))) {
                MainMenuGui.open(plugin, player, 0);
            } else {
                helpRenderer.sendHelp(sender, "1");
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "help" -> helpRenderer.sendHelp(sender, args.length >= 2 ? args[1] : "1");
            case "menu" -> handleMenu(sender);
            case "gui" -> handleGui(sender, args);
            case "wand" -> handleWand(sender);
            case "pos1" -> handlePos(sender, true);
            case "pos2" -> handlePos(sender, false);
            case "deselect", "unsel", "clear" -> handleDeselect(sender);
            case "create" -> handleCreate(sender, args);
            case "delete" -> handleDelete(sender, args);
            case "edit" -> handleEdit(sender, args);
            case "exit", "done" -> handleExit(sender);
            case "frame" -> handleFrame(sender, args);
            case "set" -> handleSet(sender, args);
            case "play" -> handlePlay(sender, args);
            case "pause" -> handlePause(sender, args);
            case "resume" -> handleResume(sender, args);
            case "rewind" -> handleRewind(sender, args);
            case "stop" -> handleStop(sender, args);
            case "presets" -> handlePresets(sender);
            case "animpresets" -> handleAnimPresets(sender);
            case "savepreset" -> handleSaveAnimPreset(sender, args);
            case "place" -> handlePlace(sender, args);
            case "export" -> handleExport(sender, args);
            case "import" -> handleImport(sender, args);
            case "list" -> handleList(sender);
            case "info" -> handleInfo(sender, args);
            case "reload" -> handleReload(sender);
            default -> plugin.getMessageManager().send(sender, "general.unknown-subcommand");
        }
        return true;
    }

    private void handleMenu(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.menu")) return;
        MainMenuGui.open(plugin, player, 0);
    }

    private void handleGui(CommandSender sender, String[] args) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.gui")) return;
        if (args.length < 2) {
            var session = plugin.getEditorManager().getSession(player.getUniqueId());
            if (session != null) {
                BlockAnimation active = plugin.getAnimationManager().getAnimation(session.animationName);
                if (active != null) {
                    AnimationEditGui.open(plugin, player, active);
                    return;
                }
            }
            plugin.getMessageManager().sendRaw(player, "&eUsage: &f/uba gui <name>");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(player, "animation.not-found", "%name%", args[1]);
            return;
        }
        AnimationEditGui.open(plugin, player, anim);
    }

    private void handleWand(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        plugin.getEditorManager().giveWand(player);
        plugin.getMessageManager().send(player, "selection.wand-given");
    }

    private void handlePos(CommandSender sender, boolean first) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        Location loc = player.getLocation().getBlock().getLocation();
        if (first) {
            plugin.getAnimationManager().setPos1(player.getUniqueId(), loc);
            plugin.getMessageManager().send(player, "selection.pos1-set",
                    "%x%", String.valueOf(loc.getBlockX()),
                    "%y%", String.valueOf(loc.getBlockY()),
                    "%z%", String.valueOf(loc.getBlockZ()),
                    "%world%", loc.getWorld().getName());
        } else {
            plugin.getAnimationManager().setPos2(player.getUniqueId(), loc);
            plugin.getMessageManager().send(player, "selection.pos2-set",
                    "%x%", String.valueOf(loc.getBlockX()),
                    "%y%", String.valueOf(loc.getBlockY()),
                    "%z%", String.valueOf(loc.getBlockZ()),
                    "%world%", loc.getWorld().getName());
        }
    }

    private void handleDeselect(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        plugin.getAnimationManager().clearSelection(player.getUniqueId());
        plugin.getMessageManager().send(player, "selection.deselected");
    }

    private void handleCreate(CommandSender sender, String[] args) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(player, "&eUsage: &f/uba create <name>");
            return;
        }
        String name = args[1];
        if (!plugin.getAnimationManager().isValidName(name)) {
            plugin.getMessageManager().send(player, "animation.invalid-name");
            return;
        }
        if (plugin.getAnimationManager().exists(name)) {
            plugin.getMessageManager().send(player, "animation.already-exists", "%name%", name);
            return;
        }

        AnimationManager.Selection sel = plugin.getAnimationManager().getSelection(player.getUniqueId());
        if (!sel.isComplete()) {
            plugin.getMessageManager().send(player, "selection.incomplete");
            return;
        }
        if (!sel.isSameWorld()) {
            plugin.getMessageManager().send(player, "selection.different-worlds");
            return;
        }
        BlockRegion region = sel.toRegion();
        int maxVol = plugin.getConfig().getInt("settings.max-region-volume", 32768);
        if (region.getVolume() > maxVol) {
            plugin.getMessageManager().send(player, "selection.too-large",
                    "%volume%", String.valueOf(region.getVolume()),
                    "%max%", String.valueOf(maxVol));
            return;
        }

        BlockAnimation created = plugin.getAnimationManager().createAnimation(name, region);
        plugin.getMessageManager().send(player, "animation.created",
                "%name%", created.getName(),
                "%volume%", String.valueOf(region.getVolume()));

        plugin.getEditorManager().enterEditor(player, created);
        AnimationEditGui.open(plugin, player, created);
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.edit")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba delete <name>");
            return;
        }
        if (!plugin.getAnimationManager().deleteAnimation(args[1])) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        plugin.getMessageManager().send(sender, "animation.deleted", "%name%", args[1]);
    }

    private void handleEdit(CommandSender sender, String[] args) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        if (args.length < 2) {
            if (plugin.getEditorManager().isInEditor(player.getUniqueId())) {
                plugin.getEditorManager().exitEditor(player, false);
            } else {
                plugin.getMessageManager().sendRaw(player, "&eUsage: &f/uba edit <name>");
            }
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(player, "animation.not-found", "%name%", args[1]);
            return;
        }
        plugin.getEditorManager().enterEditor(player, anim);
    }

    private void handleExit(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null) return;
        if (!plugin.getEditorManager().exitEditor(player, false)) {
            plugin.getMessageManager().send(player, "editor.not-in-editor");
        }
    }

    private void handleFrame(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.edit")) return;
        if (args.length < 3) {
            plugin.getMessageManager().sendRaw(sender,
                    "&eUsage: &f/uba frame <add|save|load|insert|duplicate|delete|move|delay|condition|gui> <name> [frame#] [value]");
            return;
        }
        String action = args[1].toLowerCase();
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[2]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[2]);
            return;
        }

        switch (action) {
            case "add" -> {
                AnimationFrame sourceParticlesFrame = null;
                if (anim.getFrameCount() > 0) {
                    int srcIdx = anim.getFrameCount() - 1;
                    if (sender instanceof Player p) {
                        var editSession = plugin.getEditorManager().getSession(p.getUniqueId());
                        if (editSession != null && editSession.animationName.equalsIgnoreCase(anim.getName())) {
                            srcIdx = Math.max(0, Math.min(editSession.currentFrameIndex, anim.getFrameCount() - 1));
                        }
                    }
                    sourceParticlesFrame = anim.getFrame(srcIdx);
                }
                AnimationFrame captured = plugin.getAnimationManager().captureFrame(anim, -1);
                if (captured != null) {
                    captured.copyParticlesFrom(sourceParticlesFrame);
                    anim.addFrame(captured);
                    if (sender instanceof Player p) {
                        var editSession = plugin.getEditorManager().getSession(p.getUniqueId());
                        if (editSession != null && editSession.animationName.equalsIgnoreCase(anim.getName())) {
                            editSession.currentFrameIndex = anim.getFrameCount() - 1;
                            plugin.getEditorManager().refreshEditorItem(p, anim, editSession);
                        }
                    }
                    plugin.getAnimationManager().save(anim);
                    plugin.getMessageManager().send(sender, "frame.added",
                            "%index%", String.valueOf(anim.getFrameCount()),
                            "%name%", anim.getName(),
                            "%blocks%", String.valueOf(captured.getDisplayBlockCount(anim.isIncludeAir())),
                            "%entities%", String.valueOf(captured.getEntities().size()));
                }
            }
            case "save" -> {
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                AnimationFrame old = anim.getFrame(idx);
                AnimationFrame captured = plugin.getAnimationManager().captureFrame(anim, old.getDelayTicks());
                if (captured != null) {
                    captured.copyMetaFrom(old);
                    anim.setFrame(idx, captured);
                    plugin.getAnimationManager().save(anim);
                    plugin.getMessageManager().send(sender, "frame.saved",
                            "%index%", String.valueOf(idx + 1),
                            "%name%", anim.getName(),
                            "%blocks%", String.valueOf(captured.getDisplayBlockCount(anim.isIncludeAir())),
                            "%entities%", String.valueOf(captured.getEntities().size()));
                }
            }
            case "load" -> {
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                plugin.getPlaybackManager().stop(anim.getName());
                plugin.getAnimationManager().applyFrameReal(anim, anim.getFrame(idx), null);
                plugin.getMessageManager().send(sender, "frame.loaded",
                        "%index%", String.valueOf(idx + 1),
                        "%name%", anim.getName());
            }
            case "insert" -> {
                int pos = 0;
                if (args.length >= 4) {
                    try {
                        pos = Math.max(0, Math.min(Integer.parseInt(args[3]) - 1, anim.getFrameCount()));
                    } catch (NumberFormatException ex) {
                        plugin.getMessageManager().send(sender, "general.invalid-number", "%value%", args[3]);
                        return;
                    }
                }
                AnimationFrame sourceParticlesFrame = anim.getFrameCount() > 0
                        ? anim.getFrame(Math.min(pos, anim.getFrameCount() - 1))
                        : null;
                AnimationFrame captured = plugin.getAnimationManager().captureFrame(anim, -1);
                if (captured != null) {
                    captured.copyParticlesFrom(sourceParticlesFrame);
                    anim.insertFrame(pos, captured);
                    plugin.getAnimationManager().save(anim);
                    plugin.getMessageManager().send(sender, "frame.inserted",
                            "%index%", String.valueOf(pos + 1),
                            "%name%", anim.getName());
                }
            }
            case "duplicate" -> {
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                anim.insertFrame(idx + 1, anim.getFrame(idx).copy());
                plugin.getAnimationManager().save(anim);
                plugin.getMessageManager().send(sender, "frame.duplicated",
                        "%index%", String.valueOf(idx + 1),
                        "%name%", anim.getName());
            }
            case "delete" -> {
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                anim.removeFrame(idx);
                plugin.getAnimationManager().save(anim);
                plugin.getMessageManager().send(sender, "frame.deleted",
                        "%index%", String.valueOf(idx + 1),
                        "%name%", anim.getName());
            }
            case "move" -> {
                if (args.length < 5) {
                    plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba frame move <name> <from#> <to#>");
                    return;
                }
                int fromIdx = parseFrameIndex(sender, anim, args, 3);
                int toIdx = parseFrameIndex(sender, anim, args, 4);
                if (fromIdx < 0 || toIdx < 0) return;
                anim.moveFrame(fromIdx, toIdx);
                plugin.getAnimationManager().save(anim);
                plugin.getMessageManager().send(sender, "frame.moved",
                        "%from%", String.valueOf(fromIdx + 1),
                        "%to%", String.valueOf(toIdx + 1),
                        "%name%", anim.getName());
            }
            case "delay" -> {
                if (args.length < 5) {
                    plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba frame delay <name> <frame#> <ticks|-1>");
                    return;
                }
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                try {
                    int val = Integer.parseInt(args[4]);
                    anim.getFrame(idx).setDelayTicks(val < 0 ? -1 : Math.max(1, val));
                    plugin.getAnimationManager().save(anim);
                    plugin.getMessageManager().send(sender, "frame.delay-set",
                            "%index%", String.valueOf(idx + 1),
                            "%delay%", val < 0 ? "Default" : (Math.max(1, val) + " ticks"));
                } catch (NumberFormatException ex) {
                    plugin.getMessageManager().send(sender, "general.invalid-number", "%value%", args[4]);
                }
            }
            case "condition" -> {
                // /uba frame condition <name> <frame#> <none|skip|jump> [targetFrame#] [condType] [condValue]
                if (args.length < 5) {
                    plugin.getMessageManager().sendRaw(sender,
                            "&eUsage: &f/uba frame condition <name> <frame#> <none|skip|jump> [target#] [type] [value]");
                    return;
                }
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                AnimationFrame frame = anim.getFrame(idx);
                FrameConditionAction act = FrameConditionAction.fromString(args[4]);
                frame.setConditionAction(act);
                int argCursor = 5;
                if (act == FrameConditionAction.JUMP && args.length > argCursor) {
                    try {
                        int targetOneBased = Integer.parseInt(args[argCursor++]);
                        frame.setJumpTargetFrame(Math.max(0, Math.min(targetOneBased - 1, anim.getFrameCount() - 1)));
                    } catch (NumberFormatException ex) {
                        plugin.getMessageManager().send(sender, "general.invalid-number", "%value%", args[argCursor - 1]);
                        return;
                    }
                }
                if (args.length > argCursor) {
                    frame.setConditionType(FrameConditionType.fromString(args[argCursor++]));
                } else if (act == FrameConditionAction.NONE) {
                    frame.setConditionType(FrameConditionType.NONE);
                }
                if (args.length > argCursor) {
                    frame.setConditionValue(args[argCursor]);
                } else if (act == FrameConditionAction.NONE) {
                    frame.setConditionValue("");
                }
                plugin.getAnimationManager().save(anim);
                plugin.getMessageManager().send(sender, "frame.condition-set",
                        "%index%", String.valueOf(idx + 1),
                        "%rule%", frame.describeConditionRule());
            }
            case "gui" -> {
                Player player = requirePlayer(sender);
                if (player == null) return;
                int idx = parseFrameIndex(sender, anim, args, 3);
                if (idx < 0) return;
                SingleFrameEditGui.open(plugin, player, anim, idx);
            }
            default -> plugin.getMessageManager().sendRaw(sender,
                    "&eUsage: &f/uba frame <add|save|load|insert|duplicate|delete|move|delay|condition|gui> <name> [frame#] [value]");
        }
    }

    private void handleSet(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.edit")) return;
        if (args.length < 4) {
            plugin.getMessageManager().sendRaw(sender,
                    "&eUsage: &f/uba set <name> <" + String.join("|", SET_KEYS) + "> <value>");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        String key = args[2].toLowerCase();
        String val = args[3];
        PlayCondition cond = anim.getPlayCondition();

        try {
            switch (key) {
                case "updatemode" -> {
                    plugin.getPlaybackManager().stop(anim.getName());
                    anim.setUpdateMode(BlockUpdateMode.fromString(val));
                    notifySet(sender, anim, "Update Mode", anim.getUpdateMode().getDisplayName());
                }
                case "includeair" -> {
                    anim.setIncludeAir(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Include Air", String.valueOf(anim.isIncludeAir()));
                }
                case "entities" -> {
                    anim.setIncludeEntities(Boolean.parseBoolean(val));
                    if (anim.isIncludeEntities() && anim.isFreezeEntities()) {
                        plugin.getAnimationManager().freezeEntitiesInRegion(anim);
                    }
                    notifySet(sender, anim, "Save Entities", String.valueOf(anim.isIncludeEntities()));
                }
                case "freezeentities" -> {
                    anim.setFreezeEntities(Boolean.parseBoolean(val));
                    if (anim.isIncludeEntities() && anim.isFreezeEntities()) {
                        plugin.getAnimationManager().freezeEntitiesInRegion(anim);
                    }
                    notifySet(sender, anim, "Freeze Entities", String.valueOf(anim.isFreezeEntities()));
                }
                case "autoplay" -> {
                    anim.setAutoPlay(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Auto-Play", String.valueOf(anim.isAutoPlay()));
                }
                case "mode" -> {
                    anim.setPlaybackMode(PlaybackMode.fromString(val));
                    notifySet(sender, anim, "Playback Mode", anim.getPlaybackMode().getDisplayName());
                }
                case "delay" -> {
                    anim.setDefaultDelayTicks(Integer.parseInt(val));
                    notifySet(sender, anim, "Default Delay", anim.getDefaultDelayTicks() + " ticks");
                }
                case "startdelay" -> {
                    anim.setStartDelayTicks(Integer.parseInt(val));
                    notifySet(sender, anim, "Start Delay", anim.getStartDelayTicks() + " ticks");
                }
                case "enddelay" -> {
                    anim.setEndDelayTicks(Integer.parseInt(val));
                    notifySet(sender, anim, "Delay After End", anim.getEndDelayTicks() + " ticks");
                }
                case "closedelay" -> {
                    anim.setCloseDelayTicks(Integer.parseInt(val));
                    notifySet(sender, anim, "Closing Speed", anim.getCloseDelayTicks() <= 0 ? "Same as Opening" : (anim.getCloseDelayTicks() + " ticks"));
                }
                case "endaction" -> {
                    anim.setEndAction(BlockAnimation.EndAction.fromString(val));
                    notifySet(sender, anim, "After-End Action", anim.getEndAction().getDisplayName());
                }
                case "autoclose" -> {
                    anim.setCloseOnConditionLost(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Auto-Close on Condition Lost", String.valueOf(anim.isCloseOnConditionLost()));
                }
                case "autoclosedelay" -> {
                    anim.setConditionLostDelayTicks(Integer.parseInt(val));
                    notifySet(sender, anim, "Auto-Close Delay", anim.getConditionLostDelayTicks() + " ticks");
                }
                case "looppause" -> {
                    anim.setLoopPauseTicks(Integer.parseInt(val));
                    notifySet(sender, anim, "Loop Pause", anim.getLoopPauseTicks() + " ticks");
                }
                case "physics" -> {
                    anim.setApplyPhysics(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Block Physics", String.valueOf(anim.isApplyPhysics()));
                }
                case "viewdistance" -> {
                    anim.setViewDistance(Integer.parseInt(val));
                    notifySet(sender, anim, "View Distance", anim.getViewDistance() + " blocks");
                }
                case "nightonly" -> {
                    cond.setOnlyAtNight(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Night Only", String.valueOf(cond.isOnlyAtNight()));
                }
                case "time" -> {
                    cond.setTimeCondition(PlayCondition.TimeCondition.fromString(val));
                    notifySet(sender, anim, "Time Condition", cond.getTimeCondition().getDisplayName());
                }
                case "weather" -> {
                    cond.setWeatherCondition(PlayCondition.WeatherCondition.fromString(val));
                    notifySet(sender, anim, "Weather Condition", cond.getWeatherCondition().getDisplayName());
                }
                case "moonphase" -> {
                    cond.setMoonPhase(Integer.parseInt(val));
                    notifySet(sender, anim, "Moon Phase", cond.getMoonPhase() < 0 ? "Any" : String.valueOf(cond.getMoonPhase()));
                }
                case "distance" -> {
                    cond.setPlayerDistance(Double.parseDouble(val));
                    notifySet(sender, anim, "Player Distance", cond.getPlayerDistance() <= 0 ? "Disabled" : (cond.getPlayerDistance() + " blocks"));
                }
                case "minplayers" -> {
                    cond.setMinPlayers(Integer.parseInt(val));
                    notifySet(sender, anim, "Min Players", cond.getMinPlayers() <= 0 ? "Disabled" : String.valueOf(cond.getMinPlayers()));
                }
                case "permission" -> {
                    cond.setRequiredPermission(val.equalsIgnoreCase("none") || val.equalsIgnoreCase("clear") ? "" : val);
                    notifySet(sender, anim, "Required Permission", cond.getRequiredPermission().isEmpty() ? "None" : cond.getRequiredPermission());
                }
                case "item" -> {
                    if (val.equalsIgnoreCase("none") || val.equalsIgnoreCase("clear")) {
                        cond.setRequiredItemMaterial("");
                        notifySet(sender, anim, "Required Item", "None");
                    } else {
                        Material mat = Material.matchMaterial(val);
                        if (mat == null || mat.isAir()) {
                            plugin.getMessageManager().send(sender, "general.invalid-material", "%value%", val);
                            return;
                        }
                        cond.setRequiredItemMaterial(mat.name());
                        notifySet(sender, anim, "Required Item", mat.name());
                    }
                }
                case "invitem" -> {
                    if (val.equalsIgnoreCase("none") || val.equalsIgnoreCase("clear")) {
                        cond.setInventoryItemMaterial("");
                        notifySet(sender, anim, "Inventory Item", "None");
                    } else {
                        Material mat = Material.matchMaterial(val);
                        if (mat == null || mat.isAir()) {
                            plugin.getMessageManager().send(sender, "general.invalid-material", "%value%", val);
                            return;
                        }
                        cond.setInventoryItemMaterial(mat.name());
                        notifySet(sender, anim, "Inventory Item", mat.name());
                    }
                }
                case "potion" -> {
                    cond.setRequiredPotionEffect(val.equalsIgnoreCase("none") || val.equalsIgnoreCase("clear") ? "" : val.toLowerCase());
                    notifySet(sender, anim, "Potion Effect", cond.getRequiredPotionEffect().isEmpty() ? "None" : cond.getRequiredPotionEffect());
                }
                case "gamemode" -> {
                    cond.setRequiredGameMode(val.equalsIgnoreCase("none") || val.equalsIgnoreCase("clear") || val.equalsIgnoreCase("any") ? "" : val.toUpperCase());
                    notifySet(sender, anim, "GameMode", cond.getRequiredGameMode().isEmpty() ? "Any" : cond.getRequiredGameMode());
                }
                case "xplevel" -> {
                    cond.setMinXpLevel(Integer.parseInt(val));
                    notifySet(sender, anim, "Min XP Level", cond.getMinXpLevel() <= 0 ? "Any" : ("Level " + cond.getMinXpLevel()));
                }
                case "sneaking" -> {
                    cond.setRequireSneaking(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Require Sneaking", String.valueOf(cond.isRequireSneaking()));
                }
                case "sprinting" -> {
                    cond.setRequireSprinting(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Require Sprinting", String.valueOf(cond.isRequireSprinting()));
                }
                case "looking" -> {
                    cond.setRequireLooking(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Require Looking", String.valueOf(cond.isRequireLooking()));
                }
                case "redstone" -> {
                    cond.setRequireRedstone(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Require Redstone", String.valueOf(cond.isRequireRedstone()));
                }
                case "invert" -> {
                    cond.setInvert(Boolean.parseBoolean(val));
                    notifySet(sender, anim, "Invert Conditions", String.valueOf(cond.isInvert()));
                }
                default -> plugin.getMessageManager().sendRaw(sender, "&cUnknown setting: &e" + key);
            }
        } catch (NumberFormatException ex) {
            plugin.getMessageManager().send(sender, "general.invalid-number", "%value%", val);
        }
    }

    private void notifySet(CommandSender sender, BlockAnimation anim, String setting, String value) {
        plugin.getAnimationManager().save(anim);
        plugin.getMessageManager().send(sender, "animation.setting-updated",
                "%setting%", setting,
                "%name%", anim.getName(),
                "%value%", value);
    }

    private void handlePlay(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.play")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba play <name> [once|loop|pingpong]");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        PlaybackMode override = args.length >= 3 ? PlaybackMode.fromString(args[2]) : null;
        if (!plugin.getPlaybackManager().play(anim, override)) {
            plugin.getMessageManager().send(sender, "animation.no-frames", "%name%", anim.getName());
            return;
        }
        PlaybackMode effective = override != null ? override : anim.getPlaybackMode();
        plugin.getMessageManager().send(sender, "playback.started",
                "%name%", anim.getName(),
                "%mode%", effective.getDisplayName(),
                "%update%", anim.getUpdateMode().getDisplayName());
    }

    private void handlePause(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.play")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba pause <name>");
            return;
        }
        if (!plugin.getPlaybackManager().pause(args[1])) {
            plugin.getMessageManager().send(sender, "playback.not-playing", "%name%", args[1]);
            return;
        }
        plugin.getMessageManager().send(sender, "playback.paused", "%name%", args[1]);
    }

    private void handleResume(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.play")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba resume <name>");
            return;
        }
        if (!plugin.getPlaybackManager().resume(args[1])) {
            plugin.getMessageManager().send(sender, "playback.not-playing", "%name%", args[1]);
            return;
        }
        plugin.getMessageManager().send(sender, "playback.resumed", "%name%", args[1]);
    }

    private void handleRewind(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.play")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba rewind <name>");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        if (!plugin.getPlaybackManager().rewind(anim)) {
            plugin.getMessageManager().send(sender, "animation.no-frames", "%name%", anim.getName());
            return;
        }
        plugin.getMessageManager().send(sender, "playback.rewound", "%name%", anim.getName());
    }

    private void handleStop(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.play")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba stop <name>");
            return;
        }
        if (!plugin.getPlaybackManager().stop(args[1])) {
            plugin.getMessageManager().send(sender, "playback.not-playing", "%name%", args[1]);
            return;
        }
        plugin.getMessageManager().send(sender, "playback.stopped", "%name%", args[1]);
        if (sender instanceof Player player) {
            var session = plugin.getEditorManager().getSession(player.getUniqueId());
            if (session != null && session.animationName.equalsIgnoreCase(args[1])) {
                BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
                if (anim != null && anim.getFrameCount() > 0) {
                    int restoreIdx = Math.max(0, Math.min(session.currentFrameIndex, anim.getFrameCount() - 1));
                    AnimationFrame restoreFrame = anim.getFrame(restoreIdx);
                    if (restoreFrame != null) {
                        plugin.getAnimationManager().applyFrameReal(anim, restoreFrame, null);
                        plugin.getMessageManager().send(player, "frame.loaded",
                                "%index%", String.valueOf(restoreIdx + 1),
                                "%name%", anim.getName());
                    }
                }
            }
        }
    }

    private void handlePresets(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        ParticlePresetGui.openStandalone(plugin, player, 0);
    }

    private void handleAnimPresets(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        AnimationPresetGui.open(plugin, player, 0);
    }

    private void handleSaveAnimPreset(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.edit")) return;
        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "pack.usage-export");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        String presetName = args.length >= 3 ? args[2] : anim.getName();
        try {
            File saved = plugin.getAnimationManager().saveAsPreset(anim, presetName);
            plugin.getMessageManager().send(sender, "placement.preset-saved",
                    "%name%", saved.getName().replace(".ubapack", ""));
        } catch (Exception ex) {
            plugin.getMessageManager().send(sender, "pack.failed", "%error%",
                    ex.getMessage() != null ? ex.getMessage() : "IO error");
        }
    }

    private void handlePlace(CommandSender sender, String[] args) {
        Player player = requirePlayer(sender);
        if (player == null || !checkPerm(player, "uba.edit")) return;
        if (args.length < 2) {
            if (!plugin.getPlacementManager().isPlacing(player.getUniqueId())) {
                AnimationPresetGui.open(plugin, player, 0);
            }
            return;
        }
        switch (args[1].toLowerCase()) {
            case "left", "right", "front", "forward", "back", "backward", "up", "down" ->
                    plugin.getPlacementManager().nudge(player, args[1]);
            case "confirm" -> plugin.getPlacementManager().confirmPlacement(player);
            case "cancel" -> plugin.getPlacementManager().cancelPlacement(player, false);
            case "rename" -> plugin.getPlacementManager().promptRename(player);
            default -> plugin.getMessageManager().send(player, "general.unknown-subcommand");
        }
    }

    private void handleExport(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.edit")) return;
        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "pack.usage-export");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        try {
            File outFile = plugin.getAnimationManager().exportAnimation(anim);
            String sizeKb = String.format("%.1f KB", Math.max(0.1, outFile.length() / 1024.0));
            plugin.getMessageManager().send(sender, "pack.exported",
                    "%name%", anim.getName(),
                    "%file%", outFile.getName(),
                    "%size%", sizeKb);
        } catch (Exception ex) {
            plugin.getMessageManager().send(sender, "pack.failed",
                    "%error%", ex.getMessage() != null ? ex.getMessage() : "IO error");
        }
    }

    private void handleImport(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.edit")) return;
        if (args.length < 2) {
            if (sender instanceof Player player) {
                ImportListGui.open(plugin, player, 0);
            } else {
                plugin.getMessageManager().send(sender, "pack.usage-import");
            }
            return;
        }
        File packFile = plugin.getAnimationManager().findPackFile(args[1]);
        if (packFile == null) {
            plugin.getMessageManager().send(sender, "pack.not-found", "%file%", args[1]);
            return;
        }

        String customName = null;
        String mode = (sender instanceof Player) ? "here" : "original";
        if (args.length == 3) {
            String low = args[2].toLowerCase();
            if (low.equals("here") || low.equals("pos1") || low.equals("original")) {
                mode = low;
            } else {
                customName = args[2];
            }
        } else if (args.length >= 4) {
            customName = args[2];
            mode = args[3].toLowerCase();
        }

        if (customName != null && !plugin.getAnimationManager().isValidName(customName)) {
            plugin.getMessageManager().send(sender, "animation.invalid-name");
            return;
        }

        Location anchor = null;
        if ("pos1".equals(mode)) {
            Player player = requirePlayer(sender);
            if (player == null) return;
            AnimationManager.Selection sel = plugin.getAnimationManager().getSelection(player.getUniqueId());
            if (sel.pos1 == null) {
                plugin.getMessageManager().send(player, "pack.no-pos1");
                return;
            }
            anchor = sel.pos1.getBlock().getLocation();
        } else if (!"original".equals(mode) && sender instanceof Player player) {
            anchor = player.getLocation().getBlock().getLocation();
        }

        try {
            if (sender instanceof Player player) {
                BlockAnimation loaded = plugin.getAnimationManager().loadPackForPlacement(packFile, customName, anchor);
                if (loaded == null) {
                    plugin.getMessageManager().send(sender, "pack.failed", "%error%", "invalid pack");
                    return;
                }
                plugin.getPlacementManager().startPlacement(player, loaded);
                return;
            }
            BlockAnimation imported = plugin.getAnimationManager().importAnimation(packFile, customName, anchor);
            if (imported == null) {
                plugin.getMessageManager().send(sender, "pack.failed", "%error%", "invalid pack");
                return;
            }
            plugin.getMessageManager().send(sender, "pack.imported",
                    "%name%", imported.getName(),
                    "%frames%", String.valueOf(imported.getFrameCount()));
        } catch (Exception ex) {
            plugin.getMessageManager().send(sender, "pack.failed",
                    "%error%", ex.getMessage() != null ? ex.getMessage() : "IO error");
        }
    }

    private void handleList(CommandSender sender) {
        if (!checkPerm(sender, "uba.menu")) return;
        List<String> names = plugin.getAnimationManager().getAnimationNames();
        if (names.isEmpty()) {
            plugin.getMessageManager().sendRaw(sender, "&7No animations created yet. Use &e/uba wand &7and &e/uba create <name>&7.");
            return;
        }
        plugin.getMessageManager().sendRaw(sender, "&#9B5DE5&lAnimations (" + names.size() + "): &f" + String.join("&7, &f", names));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (!checkPerm(sender, "uba.menu")) return;
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "&eUsage: &f/uba info <name>");
            return;
        }
        BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[1]);
        if (anim == null) {
            plugin.getMessageManager().send(sender, "animation.not-found", "%name%", args[1]);
            return;
        }
        PlayCondition cond = anim.getPlayCondition();
        plugin.getMessageManager().sendRaw(sender, "&#9B5DE5&l=== " + anim.getName() + " ===");
        plugin.getMessageManager().sendRaw(sender, "&7Region: &f" + anim.getRegion().formatBounds());
        plugin.getMessageManager().sendRaw(sender, "&7Frames: &e" + anim.getFrameCount()
                + " &7| Delay: &f" + anim.getDefaultDelayTicks() + "t"
                + " &7| Start: &f" + anim.getStartDelayTicks() + "t"
                + " &7| Loop Pause: &f" + anim.getLoopPauseTicks() + "t");
        plugin.getMessageManager().sendRaw(sender, "&7Update: &b" + anim.getUpdateMode().getDisplayName()
                + " &7| Include Air: " + (anim.isIncludeAir() ? "&aON" : "&cOFF")
                + " &7| Playback: &f" + anim.getPlaybackMode().getDisplayName());
        plugin.getMessageManager().sendRaw(sender, "&7Entities: " + (anim.isIncludeEntities() ? "&aON" : "&cOFF")
                + " &7| Freeze AI: " + (anim.isFreezeEntities() ? "&aON" : "&cOFF")
                + " &7| Auto-Play: " + (anim.isAutoPlay() ? "&aON" : "&cOFF"));
        plugin.getMessageManager().sendRaw(sender, "&7Conditions (" + cond.getActiveConditionCount() + " active"
                + (cond.isInvert() ? ", INVERTED" : "") + "): Time=" + cond.getTimeCondition().name()
                + ", Weather=" + cond.getWeatherCondition().name()
                + ", Moon=" + (cond.getMoonPhase() < 0 ? "Any" : cond.getMoonPhase())
                + ", Dist=" + (int) cond.getPlayerDistance()
                + ", MinPlayers=" + cond.getMinPlayers()
                + ", Redstone=" + cond.isRequireRedstone()
                + ", Sneak=" + cond.isRequireSneaking()
                + ", Look=" + cond.isRequireLooking()
                + ", Perm=" + (cond.getRequiredPermission().isEmpty() ? "None" : cond.getRequiredPermission())
                + ", Item=" + (cond.getRequiredItemMaterial().isEmpty() ? "None" : cond.getRequiredItemMaterial()));
    }

    private void handleReload(CommandSender sender) {
        if (!checkPerm(sender, "uba.reload")) return;
        plugin.reloadPlugin();
        plugin.getMessageManager().send(sender, "general.reloaded");
    }

    private void sendHelp(CommandSender sender) {
        helpRenderer.sendHelp(sender, "1");
    }

    private int parseFrameIndex(CommandSender sender, BlockAnimation anim, String[] args, int argPos) {
        if (anim.getFrameCount() == 0) {
            plugin.getMessageManager().send(sender, "animation.no-frames", "%name%", anim.getName());
            return -1;
        }
        if (args.length <= argPos) {
            plugin.getMessageManager().send(sender, "frame.invalid-index",
                    "%index%", "?",
                    "%max%", String.valueOf(anim.getFrameCount()));
            return -1;
        }
        try {
            int oneBased = Integer.parseInt(args[argPos]);
            if (oneBased < 1 || oneBased > anim.getFrameCount()) {
                plugin.getMessageManager().send(sender, "frame.invalid-index",
                        "%index%", args[argPos],
                        "%max%", String.valueOf(anim.getFrameCount()));
                return -1;
            }
            return oneBased - 1;
        } catch (NumberFormatException ex) {
            plugin.getMessageManager().send(sender, "general.invalid-number", "%value%", args[argPos]);
            return -1;
        }
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.getMessageManager().send(sender, "general.player-only");
        return null;
    }

    private boolean checkPerm(CommandSender sender, String perm) {
        if (sender.hasPermission("uba.admin") || sender.hasPermission(perm)) {
            return true;
        }
        plugin.getMessageManager().send(sender, "general.no-permission");
        return false;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return filterPrefix(ROOT_SUBS, args[0]);
        }
        String sub = args[0].toLowerCase();
        if (args.length == 2) {
            return switch (sub) {
                case "place" ->
                        filterPrefix(List.of("left", "right", "front", "back", "up", "down", "confirm", "rename", "cancel"), args[1]);
                case "gui", "delete", "edit", "set", "play", "pause", "resume", "rewind", "stop", "export", "savepreset", "info" ->
                        filterPrefix(plugin.getAnimationManager().getAnimationNames(), args[1]);
                case "import" -> {
                    List<String> files = new ArrayList<>();
                    for (AnimationStorage.PackInfo info : plugin.getAnimationManager().listAvailablePacks()) {
                        files.add(info.file().getName());
                    }
                    yield filterPrefix(files, args[1]);
                }
                case "frame" -> filterPrefix(FRAME_ACTIONS, args[1]);
                case "help" -> filterPrefix(List.of("1", "2", "3", "basics", "frames", "playback"), args[1]);
                default -> Collections.emptyList();
            };
        }
        if (args.length == 3) {
            if ("frame".equals(sub)) {
                return filterPrefix(plugin.getAnimationManager().getAnimationNames(), args[2]);
            }
            if ("import".equals(sub)) {
                return filterPrefix(List.of("here", "pos1", "original"), args[3]);
            }
            if ("set".equals(sub)) {
                return filterPrefix(SET_KEYS, args[2]);
            }
            if ("import".equals(sub)) {
                return filterPrefix(List.of("here", "pos1", "original"), args[2]);
            }
            if ("play".equals(sub)) {
                return filterPrefix(List.of("once", "loop", "pingpong"), args[2]);
            }
        }
        if (args.length == 4) {
            if ("frame".equals(sub)) {
                BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[2]);
                if (anim != null && anim.getFrameCount() > 0) {
                    List<String> nums = new ArrayList<>();
                    for (int i = 1; i <= anim.getFrameCount(); i++) {
                        nums.add(String.valueOf(i));
                    }
                    return filterPrefix(nums, args[3]);
                }
            }
            if ("set".equals(sub)) {
                return switch (args[2].toLowerCase()) {
                    case "updatemode" -> filterPrefix(List.of("real", "client_side"), args[3]);
                    case "includeair", "entities", "freezeentities", "autoplay", "autoclose", "physics", "nightonly", "sneaking", "sprinting", "looking", "redstone", "invert" ->
                            filterPrefix(List.of("true", "false"), args[3]);
                    case "time" -> filterPrefix(List.of("any", "day", "night", "sunset", "midnight"), args[3]);
                    case "weather" -> filterPrefix(List.of("any", "clear", "rain", "thunder"), args[3]);
                    case "moonphase" -> filterPrefix(List.of("-1", "0", "1", "2", "3", "4", "5", "6", "7"), args[3]);
                    case "minplayers" -> filterPrefix(List.of("0", "1", "2", "3", "5"), args[3]);
                    case "mode" -> filterPrefix(List.of("once", "loop", "pingpong"), args[3]);
                    case "delay", "startdelay", "enddelay", "closedelay", "autoclosedelay", "looppause" -> filterPrefix(List.of("0", "5", "10", "20", "40", "60", "100"), args[3]);
                    case "endaction" -> filterPrefix(List.of("stay", "reset_first", "reverse_close"), args[3]);
                    case "distance", "viewdistance" -> filterPrefix(List.of("0", "16", "32", "64", "96"), args[3]);
                    case "permission" -> filterPrefix(List.of("clear", "uba.vip"), args[3]);
                    case "item", "invitem" -> filterPrefix(List.of("clear", "DIAMOND_SWORD", "GOLDEN_HELMET", "LANTERN", "TRIPWIRE_HOOK"), args[3]);
                    case "potion" -> filterPrefix(List.of("clear", "speed", "invisibility", "night_vision", "strength", "regeneration", "fire_resistance", "luck"), args[3]);
                    case "gamemode" -> filterPrefix(List.of("any", "SURVIVAL", "ADVENTURE", "CREATIVE", "SPECTATOR"), args[3]);
                    case "xplevel" -> filterPrefix(List.of("0", "5", "10", "20", "30"), args[3]);
                    default -> Collections.emptyList();
                };
            }
        }
        if (args.length == 5 && "frame".equals(sub)) {
            if ("delay".equalsIgnoreCase(args[1])) {
                return filterPrefix(Arrays.asList("-1", "1", "5", "10", "20"), args[4]);
            }
            if ("condition".equalsIgnoreCase(args[1])) {
                return filterPrefix(List.of("none", "skip", "jump"), args[4]);
            }
            if ("move".equalsIgnoreCase(args[1])) {
                BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[2]);
                if (anim != null && anim.getFrameCount() > 0) {
                    List<String> nums = new ArrayList<>();
                    for (int i = 1; i <= anim.getFrameCount(); i++) {
                        nums.add(String.valueOf(i));
                    }
                    return filterPrefix(nums, args[4]);
                }
            }
        }
        if (args.length == 6 && "frame".equals(sub) && "condition".equalsIgnoreCase(args[1])) {
            if ("jump".equalsIgnoreCase(args[4])) {
                BlockAnimation anim = plugin.getAnimationManager().getAnimation(args[2]);
                if (anim != null && anim.getFrameCount() > 0) {
                    List<String> nums = new ArrayList<>();
                    for (int i = 1; i <= anim.getFrameCount(); i++) {
                        nums.add(String.valueOf(i));
                    }
                    return filterPrefix(nums, args[5]);
                }
            } else {
                return filterPrefix(List.of("none", "night", "day", "player_nearby", "has_permission", "has_item", "random_chance"), args[5]);
            }
        }
        if (args.length == 7 && "frame".equals(sub) && "condition".equalsIgnoreCase(args[1]) && "jump".equalsIgnoreCase(args[4])) {
            return filterPrefix(List.of("none", "night", "day", "player_nearby", "has_permission", "has_item", "random_chance"), args[6]);
        }
        return Collections.emptyList();
    }

    private List<String> filterPrefix(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        List<String> out = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase().startsWith(lower)) {
                out.add(opt);
            }
        }
        return out;
    }
}
