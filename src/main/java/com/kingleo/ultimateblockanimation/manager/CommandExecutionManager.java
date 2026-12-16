package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.model.CommandAction;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Safely schedules, filters, and executes per-frame and per-animation CommandActions
 * with placeholder expansion, smart %player% fan-out, chance rolls, and clean task cancellation.
 */
public final class CommandExecutionManager {

    private final UltimateBlockAnimation plugin;
    private final Map<String, Set<BukkitTask>> pendingTasks = new HashMap<>();

    public CommandExecutionManager(UltimateBlockAnimation plugin) {
        this.plugin = plugin;
    }

    /**
     * Fires all matching animation-level CommandActions for the given lifecycle trigger.
     */
    public void triggerAnimation(BlockAnimation animation, CommandAction.CommandTrigger trigger, int frameIndex) {
        if (animation == null || trigger == null) return;
        List<CommandAction> actions = animation.getCommands();
        if (actions.isEmpty()) return;
        for (CommandAction action : actions) {
            if (action.isEnabled() && action.getTrigger() == trigger && !action.getCommand().isEmpty()) {
                scheduleOrExecute(animation, frameIndex, action);
            }
        }
    }

    /**
     * Fires all matching frame-level CommandActions when a frame renders.
     */
    public void triggerFrame(BlockAnimation animation, AnimationFrame frame, int frameIndex, boolean reverse) {
        if (animation == null || frame == null) return;
        List<CommandAction> actions = frame.getCommands();
        if (actions.isEmpty()) return;
        for (CommandAction action : actions) {
            if (!action.isEnabled() || action.getCommand().isEmpty()) continue;
            CommandAction.CommandTrigger t = action.getTrigger();
            boolean matches = (t == CommandAction.CommandTrigger.ON_FRAME_RENDER)
                    || (t == CommandAction.CommandTrigger.ON_FRAME_FORWARD && !reverse)
                    || (t == CommandAction.CommandTrigger.ON_FRAME_REVERSE && reverse);
            if (matches) {
                scheduleOrExecute(animation, frameIndex, action);
            }
        }
    }

    /**
     * Immediately runs a single CommandAction from the GUI for live testing, targeting the admin player.
     */
    public boolean testRun(Player tester, BlockAnimation animation, int frameIndex, CommandAction action) {
        if (tester == null || animation == null || action == null || action.getCommand().isEmpty()) {
            return false;
        }
        String resolved = applyPlaceholders(action.getCommand(), animation, frameIndex, tester.getName());
        CommandAction.ExecutorType exec = action.getExecutor();
        if (exec == CommandAction.ExecutorType.CONSOLE || exec == CommandAction.ExecutorType.BOTH) {
            dispatchConsole(resolved, animation.getName());
        }
        if (exec == CommandAction.ExecutorType.PLAYER || exec == CommandAction.ExecutorType.BOTH) {
            dispatchPlayer(tester, resolved, animation.getName());
        }
        return true;
    }

    /**
     * Cancels all delayed command tasks queued for a specific animation.
     */
    public void cancelPending(String animationName) {
        if (animationName == null) return;
        Set<BukkitTask> tasks = pendingTasks.remove(animationName.toLowerCase());
        if (tasks != null) {
            for (BukkitTask task : tasks) {
                if (task != null && !task.isCancelled()) {
                    task.cancel();
                }
            }
        }
    }

    /**
     * Cancels every pending delayed command task across all animations (called on plugin disable).
     */
    public void cancelAll() {
        for (Set<BukkitTask> tasks : pendingTasks.values()) {
            for (BukkitTask task : tasks) {
                if (task != null && !task.isCancelled()) {
                    task.cancel();
                }
            }
        }
        pendingTasks.clear();
    }

    private void scheduleOrExecute(BlockAnimation animation, int frameIndex, CommandAction action) {
        CommandAction snapshot = action.copy();
        int delay = snapshot.getDelayTicks();
        if (delay <= 0) {
            executeNow(animation, frameIndex, snapshot);
            return;
        }
        String key = animation.getName().toLowerCase();
        Set<BukkitTask> bucket = pendingTasks.computeIfAbsent(key, k -> new HashSet<>());
        final BukkitTask[] holder = new BukkitTask[1];
        holder[0] = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Set<BukkitTask> active = pendingTasks.get(key);
            if (active != null && holder[0] != null) {
                active.remove(holder[0]);
                if (active.isEmpty()) {
                    pendingTasks.remove(key);
                }
            }
            executeNow(animation, frameIndex, snapshot);
        }, delay);
        bucket.add(holder[0]);
    }

    private void executeNow(BlockAnimation animation, int frameIndex, CommandAction action) {
        if (action.getCommand().isEmpty()) return;

        // Roll execution chance (1..100%)
        int chance = action.getChance();
        if (chance < 100 && ThreadLocalRandom.current().nextInt(100) >= chance) {
            return;
        }

        World world = animation.getRegion().getWorld();
        if (world == null) return;

        // World-level extra condition check
        if (action.getExtraCondition() == CommandAction.ExtraCondition.NIGHT
                && !PlayCondition.matchesTime(world, PlayCondition.TimeCondition.NIGHT)) {
            return;
        }
        if (action.getExtraCondition() == CommandAction.ExtraCondition.DAY
                && !PlayCondition.matchesTime(world, PlayCondition.TimeCondition.DAY)) {
            return;
        }

        List<Player> targets = resolveTargets(animation, world, action);
        CommandAction.ExecutorType exec = action.getExecutor();
        boolean hasPlayerPlaceholder = action.getCommand().contains("%player%");

        if (exec == CommandAction.ExecutorType.CONSOLE || exec == CommandAction.ExecutorType.BOTH) {
            if (hasPlayerPlaceholder) {
                for (Player target : targets) {
                    String cmd = applyPlaceholders(action.getCommand(), animation, frameIndex, target.getName());
                    dispatchConsole(cmd, animation.getName());
                }
            } else {
                // If the command has a player-specific filter or targets matching players, require >= 1 qualifying player
                boolean requiresQualifyingPlayer =
                        action.getExtraCondition() == CommandAction.ExtraCondition.HAS_PERMISSION
                                || action.getExtraCondition() == CommandAction.ExtraCondition.HAS_ITEM
                                || (action.getTargetScope() == CommandAction.TargetScope.MATCHING_CONDITION
                                && animation.getPlayCondition().hasAnyCondition());
                if (!requiresQualifyingPlayer || !targets.isEmpty()) {
                    String firstPlayer = targets.isEmpty() ? "" : targets.get(0).getName();
                    String cmd = applyPlaceholders(action.getCommand(), animation, frameIndex, firstPlayer);
                    dispatchConsole(cmd, animation.getName());
                }
            }
        }

        if (exec == CommandAction.ExecutorType.PLAYER || exec == CommandAction.ExecutorType.BOTH) {
            for (Player target : targets) {
                if (!target.isOnline()) continue;
                String cmd = applyPlaceholders(action.getCommand(), animation, frameIndex, target.getName());
                dispatchPlayer(target, cmd, animation.getName());
            }
        }
    }

    private List<Player> resolveTargets(BlockAnimation animation, World world, CommandAction action) {
        BlockRegion region = animation.getRegion();
        Location center = region.getCenter();
        double effectiveRadius = action.getRadius() > 0.0
                ? action.getRadius()
                : (animation.getPlayCondition().getPlayerDistance() > 0.0
                        ? animation.getPlayCondition().getPlayerDistance()
                        : animation.getViewDistance());
        double maxDistSq = effectiveRadius * effectiveRadius;

        List<Player> candidates = new ArrayList<>();
        CommandAction.TargetScope scope = action.getTargetScope();

        if (scope == CommandAction.TargetScope.ALL_ONLINE) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (matchesExtraPlayerCondition(p, action)) {
                    candidates.add(p);
                }
            }
            return candidates;
        }

        for (Player p : world.getPlayers()) {
            if (region.distanceSquaredTo(p.getLocation()) > maxDistSq) {
                continue;
            }
            if (!matchesExtraPlayerCondition(p, action)) {
                continue;
            }
            if (scope == CommandAction.TargetScope.MATCHING_CONDITION
                    && !animation.getPlayCondition().matchesPlayer(p, center)) {
                continue;
            }
            candidates.add(p);
        }

        if (scope == CommandAction.TargetScope.NEAREST_PLAYER && !candidates.isEmpty()) {
            Player nearest = Collections.min(candidates,
                    Comparator.comparingDouble(p -> region.distanceSquaredTo(p.getLocation())));
            return List.of(nearest);
        }

        return candidates;
    }

    private boolean matchesExtraPlayerCondition(Player player, CommandAction action) {
        return switch (action.getExtraCondition()) {
            case HAS_PERMISSION -> {
                String perm = action.getExtraConditionValue();
                yield perm.isEmpty() || player.hasPermission(perm);
            }
            case HAS_ITEM -> {
                String spec = action.getExtraConditionValue();
                yield spec.isEmpty() || PlayCondition.playerHasInventoryItem(player, spec);
            }
            default -> true;
        };
    }

    private String applyPlaceholders(String raw, BlockAnimation animation, int frameIndex, String playerName) {
        BlockRegion r = animation.getRegion();
        int cx = (r.getMinX() + r.getMaxX()) / 2;
        int cy = (r.getMinY() + r.getMaxY()) / 2;
        int cz = (r.getMinZ() + r.getMaxZ()) / 2;
        int humanFrame = frameIndex >= 0 ? (frameIndex + 1) : 1;

        return raw
                .replace("%player%", playerName == null ? "" : playerName)
                .replace("%animation%", animation.getName())
                .replace("%frame%", String.valueOf(humanFrame))
                .replace("%frames%", String.valueOf(animation.getFrameCount()))
                .replace("%world%", r.getWorldName())
                .replace("%x%", String.valueOf(cx))
                .replace("%y%", String.valueOf(cy))
                .replace("%z%", String.valueOf(cz));
    }

    private void dispatchConsole(String command, String animName) {
        if (command == null || command.isBlank()) return;
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        } catch (Exception ex) {
            plugin.getLogger().log(Level.WARNING,
                    "Error executing console command '/" + command + "' for animation '" + animName + "'", ex);
        }
    }

    private void dispatchPlayer(Player player, String command, String animName) {
        if (command == null || command.isBlank() || player == null || !player.isOnline()) return;
        try {
            player.performCommand(command);
        } catch (Exception ex) {
            plugin.getLogger().log(Level.WARNING,
                    "Error executing player command '/" + command + "' as " + player.getName()
                            + " for animation '" + animName + "'", ex);
        }
    }
}
