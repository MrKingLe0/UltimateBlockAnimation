package com.kingleo.ultimateblockanimation.manager;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockUpdateMode;
import com.kingleo.ultimateblockanimation.model.CommandAction;
import com.kingleo.ultimateblockanimation.model.FrameConditionAction;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.model.PlaybackMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Tick-driven playback engine supporting ONCE, LOOP, PING_PONG, global PlayConditions,
 * per-frame durations, conditional frame jumps/skips, opening/closing delays (start delay,
 * delay after end, separate closing/reverse speed, after-end action, auto-close on condition lost),
 * strict server-tick frame-rate protection, rewind, and auto-play.
 */
public final class PlaybackManager {

    private final UltimateBlockAnimation plugin;
    private final AnimationManager animationManager;
    private final Map<String, PlaybackInstance> activePlaybacks = new HashMap<>();
    private BukkitTask tickerTask;

    public PlaybackManager(UltimateBlockAnimation plugin, AnimationManager animationManager) {
        this.plugin = plugin;
        this.animationManager = animationManager;
        startTicker();
    }

    private void startTicker() {
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 1L, 1L);
    }

    public void shutdown() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        stopAll();
    }

    public void startAutoPlayAnimations() {
        int bootDelay = Math.max(1, plugin.getConfig().getInt("settings.auto-play-startup-delay-ticks", 40));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (BlockAnimation animation : animationManager.getAllAnimations()) {
                if (animation.isAutoPlay() && animation.getFrameCount() > 0) {
                    play(animation, null);
                }
            }
        }, bootDelay);
    }

    public boolean play(BlockAnimation animation, PlaybackMode overrideMode) {
        if (animation == null || animation.getFrameCount() == 0) {
            return false;
        }
        String key = animation.getName().toLowerCase();
        stop(animation.getName());

        PlaybackMode mode = overrideMode != null ? overrideMode : animation.getPlaybackMode();
        PlaybackInstance instance = new PlaybackInstance(animation, mode);
        activePlaybacks.put(key, instance);
        plugin.getCommandExecutionManager().triggerAnimation(animation, CommandAction.CommandTrigger.ON_PLAY_START, 0);
        return true;
    }

    public boolean pause(String name) {
        PlaybackInstance instance = activePlaybacks.get(name.toLowerCase());
        if (instance == null || instance.paused) {
            return false;
        }
        instance.paused = true;
        return true;
    }

    public boolean resume(String name) {
        PlaybackInstance instance = activePlaybacks.get(name.toLowerCase());
        if (instance == null || !instance.paused) {
            return false;
        }
        instance.paused = false;
        return true;
    }

    public boolean rewind(BlockAnimation animation) {
        if (animation == null || animation.getFrameCount() == 0) {
            return false;
        }
        AnimationFrame first = animation.getFrame(0);
        PlaybackInstance inst = activePlaybacks.get(animation.getName().toLowerCase());
        if (inst != null) {
            inst.currentIndex = 0;
            inst.direction = 1;
            inst.waitTicks = 0;
            inst.waitingEndDelay = false;
            inst.closingOnce = false;
            inst.closingOnLost = false;
            inst.holdingOpen = false;
            inst.lostConditionWait = -1;
            applyFrame(inst, first);
            inst.lastRenderedFrame = first;
            inst.lastRenderedIndex = 0;
            inst.lastRenderTick = Bukkit.getCurrentTick();
            inst.minDelaySinceLastRender = Math.max(1, animation.getEffectiveDelayTicks(0));
        } else {
            animationManager.applyFrameReal(animation, first, null);
        }
        return true;
    }

    public boolean stop(String name) {
        PlaybackInstance removed = activePlaybacks.remove(name.toLowerCase());
        if (removed == null) {
            return false;
        }
        plugin.getCommandExecutionManager().cancelPending(removed.animation.getName());
        FrameParticle.cancelTasksForAnimation(removed.animation.getName());
        if (removed.animation.getUpdateMode() == BlockUpdateMode.CLIENT_SIDE || !removed.clientViewers.isEmpty()) {
            animationManager.restoreClientSideViewers(removed.animation, removed.clientViewers);
        }
        plugin.getCommandExecutionManager().triggerAnimation(
                removed.animation, CommandAction.CommandTrigger.ON_STOP, Math.max(0, removed.lastRenderedIndex));
        return true;
    }

    public void stopAll() {
        plugin.getCommandExecutionManager().cancelAll();
        FrameParticle.cancelAllTasks();
        for (PlaybackInstance instance : activePlaybacks.values()) {
            if (!instance.clientViewers.isEmpty()) {
                animationManager.restoreClientSideViewers(instance.animation, instance.clientViewers);
            }
        }
        activePlaybacks.clear();
    }

    public boolean isPlaying(String name) {
        PlaybackInstance instance = activePlaybacks.get(name.toLowerCase());
        return instance != null && !instance.paused;
    }

    public boolean isPaused(String name) {
        PlaybackInstance instance = activePlaybacks.get(name.toLowerCase());
        return instance != null && instance.paused;
    }

    public boolean isActive(String name) {
        return activePlaybacks.containsKey(name.toLowerCase());
    }

    public int getCurrentFrameIndex(String name) {
        PlaybackInstance instance = activePlaybacks.get(name.toLowerCase());
        return instance != null ? instance.currentIndex : -1;
    }

    private void applyFrame(PlaybackInstance inst, AnimationFrame frame) {
        if (inst.animation.getUpdateMode() == BlockUpdateMode.CLIENT_SIDE) {
            animationManager.applyFrameClientSide(inst.animation, frame, inst.lastRenderedFrame, inst.clientViewers);
        } else {
            animationManager.applyFrameReal(inst.animation, frame, inst.lastRenderedFrame);
        }
    }

    private void playFrameSound(PlaybackInstance inst, AnimationFrame frame, int frameIdx, boolean reverse) {
        if (frame.getSound() != null && frame.getSound().isEnabled()) {
            frame.getSound().playForRegion(plugin, inst.animation.getRegion());
        }
        int effectiveDur = Math.max(1, reverse
                ? inst.animation.getEffectiveCloseDelayTicks(frameIdx)
                : inst.animation.getEffectiveDelayTicks(frameIdx));
        for (FrameParticle fp : frame.getParticles()) {
            if (fp.isEnabled()) {
                fp.spawnForRegion(plugin, inst.animation.getName(), inst.animation.getRegion(), effectiveDur);
            }
        }
    }

    private void fireFrameCommands(PlaybackInstance inst, AnimationFrame frame, int idx, int count, boolean reverse) {
        CommandExecutionManager cmdMgr = plugin.getCommandExecutionManager();
        cmdMgr.triggerFrame(inst.animation, frame, idx, reverse);
        if (idx == 0) {
            cmdMgr.triggerAnimation(inst.animation, CommandAction.CommandTrigger.ON_FIRST_FRAME, idx);
        }
        if (idx == count - 1) {
            cmdMgr.triggerAnimation(inst.animation, CommandAction.CommandTrigger.ON_LAST_FRAME, idx);
        }
    }

    /**
     * Returns remaining ticks before another frame is allowed to render so movement/jump
     * condition flickers can never accelerate frame playback beyond the configured delay.
     */
    private int remainingTicksForMinSpacing(PlaybackInstance inst, int nowTick) {
        if (inst.lastRenderTick < 0 || inst.minDelaySinceLastRender <= 0) {
            return 0;
        }
        int elapsed = nowTick - inst.lastRenderTick;
        return Math.max(0, inst.minDelaySinceLastRender - elapsed);
    }

    private void tickAll() {
        if (activePlaybacks.isEmpty()) {
            return;
        }
        int nowTick = Bukkit.getCurrentTick();
        List<Map.Entry<String, PlaybackInstance>> snapshot = new ArrayList<>(activePlaybacks.entrySet());
        for (Map.Entry<String, PlaybackInstance> entry : snapshot) {
            String key = entry.getKey();
            PlaybackInstance inst = entry.getValue();
            if (activePlaybacks.get(key) != inst) {
                continue;
            }
            if (inst.paused) {
                continue;
            }
            int count = inst.animation.getFrameCount();
            if (count == 0) {
                activePlaybacks.remove(key, inst);
                continue;
            }
            if (!inst.animation.getRegion().areChunksLoaded()) {
                continue;
            }

            // Evaluate global animation PlayConditions + edge-triggered command hooks
            boolean conditionMet = inst.animation.getPlayCondition().isMet(inst.animation);
            if (inst.lastConditionMet == null) {
                inst.lastConditionMet = conditionMet;
                if (conditionMet) {
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_CONDITION_MET, Math.max(0, inst.lastRenderedIndex));
                }
            } else if (conditionMet != inst.lastConditionMet) {
                inst.lastConditionMet = conditionMet;
                plugin.getCommandExecutionManager().triggerAnimation(
                        inst.animation,
                        conditionMet ? CommandAction.CommandTrigger.ON_CONDITION_MET : CommandAction.CommandTrigger.ON_CONDITION_LOST,
                        Math.max(0, inst.lastRenderedIndex));
            }
            if (activePlaybacks.get(key) != inst) {
                continue;
            }
            if (!conditionMet) {
                if (inst.animation.isCloseOnConditionLost()) {
                    tickCloseOnConditionLost(inst, count, nowTick);
                } else if (inst.animation.getUpdateMode() == BlockUpdateMode.CLIENT_SIDE && !inst.clientViewers.isEmpty()) {
                    animationManager.restoreClientSideViewers(inst.animation, inst.clientViewers);
                    inst.lastRenderedFrame = null;
                }
                continue;
            }

            // Condition is met:
            // 1. If only the lost-condition countdown was running (closing hadn't started yet),
            //    simply cancel the countdown WITHOUT touching currentIndex, direction, or waitTicks.
            if (!inst.closingOnLost && inst.lostConditionWait >= 0) {
                inst.lostConditionWait = -1;
            }

            // 2. If auto-closing WAS actively running, smoothly flip back to opening while
            //    strictly preserving the remaining frame delay so no frame ever speeds up.
            if (inst.closingOnLost) {
                inst.closingOnLost = false;
                inst.lostConditionWait = -1;
                inst.holdingOpen = false;
                inst.direction = 1;
                if (inst.lastRenderedIndex >= 0 && inst.lastRenderedIndex < count - 1) {
                    inst.currentIndex = inst.lastRenderedIndex + 1;
                } else {
                    inst.currentIndex = 0;
                }
                int remaining = remainingTicksForMinSpacing(inst, nowTick);
                inst.waitTicks = Math.max(inst.waitTicks, remaining);
            }

            // If holding open waiting for condition to be lost (ONCE + STAY + closeOnConditionLost)
            if (inst.holdingOpen) {
                continue;
            }

            if (inst.waitTicks > 0) {
                inst.waitTicks--;
                continue;
            }

            // Universal server-tick spacing floor guard (prevents any possible frame speedup)
            int minRemain = remainingTicksForMinSpacing(inst, nowTick);
            if (minRemain > 0) {
                inst.waitTicks = minRemain - 1;
                continue;
            }

            // Handle post-end delay completion in ONCE mode
            if (inst.waitingEndDelay) {
                inst.waitingEndDelay = false;
                BlockAnimation.EndAction endAction = inst.animation.getEndAction();
                if (endAction == BlockAnimation.EndAction.STAY) {
                    if (inst.animation.isCloseOnConditionLost()) {
                        inst.holdingOpen = true;
                    } else {
                        activePlaybacks.remove(key, inst);
                        plugin.getCommandExecutionManager().triggerAnimation(
                                inst.animation, CommandAction.CommandTrigger.ON_STOP, Math.max(0, inst.lastRenderedIndex));
                    }
                    continue;
                } else if (endAction == BlockAnimation.EndAction.RESET_FIRST) {
                    AnimationFrame first = inst.animation.getFrame(0);
                    if (first != null) {
                        applyFrame(inst, first);
                        inst.lastRenderedFrame = first;
                        inst.lastRenderedIndex = 0;
                        inst.lastRenderTick = nowTick;
                        inst.minDelaySinceLastRender = Math.max(1, inst.animation.getEffectiveDelayTicks(0));
                        fireFrameCommands(inst, first, 0, count, true);
                    }
                    activePlaybacks.remove(key, inst);
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_STOP, 0);
                    continue;
                } else {
                    // REVERSE_CLOSE
                    if (count <= 1) {
                        activePlaybacks.remove(key, inst);
                        plugin.getCommandExecutionManager().triggerAnimation(
                                inst.animation, CommandAction.CommandTrigger.ON_STOP, 0);
                        continue;
                    }
                    inst.closingOnce = true;
                    inst.direction = -1;
                    inst.currentIndex = count - 2;
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_CLOSE_START, Math.max(0, inst.lastRenderedIndex));
                }
            }

            // Handle reverse-close playback in ONCE mode
            if (inst.closingOnce) {
                int idx = Math.max(0, Math.min(inst.currentIndex, count - 1));
                AnimationFrame frame = inst.animation.getFrame(idx);
                if (frame != null) {
                    applyFrame(inst, frame);
                    inst.lastRenderedFrame = frame;
                    inst.lastRenderedIndex = idx;
                    inst.lastRenderTick = nowTick;
                    playFrameSound(inst, frame, idx, true);
                    fireFrameCommands(inst, frame, idx, count, true);
                }
                if (idx <= 0) {
                    activePlaybacks.remove(key, inst);
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_CLOSE_COMPLETE, 0);
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_STOP, 0);
                    continue;
                }
                int closeDelay = Math.max(1, inst.animation.getEffectiveCloseDelayTicks(idx));
                inst.minDelaySinceLastRender = closeDelay;
                inst.currentIndex = idx - 1;
                inst.waitTicks = Math.max(0, closeDelay - 1);
                continue;
            }

            // Resolve per-frame Skip / Jump conditions with infinite-loop guard
            int guard = 0;
            boolean finished = false;
            while (guard < count) {
                if (inst.currentIndex >= count || inst.currentIndex < 0) {
                    inst.currentIndex = 0;
                }
                AnimationFrame candidate = inst.animation.getFrame(inst.currentIndex);
                if (candidate == null) {
                    finished = true;
                    break;
                }
                if (candidate.getConditionAction() != FrameConditionAction.NONE
                        && candidate.isConditionTriggered(inst.animation)) {
                    guard++;
                    if (candidate.getConditionAction() == FrameConditionAction.JUMP) {
                        int target = candidate.getJumpTargetFrame();
                        inst.currentIndex = Math.max(0, Math.min(target, count - 1));
                        continue;
                    } else if (candidate.getConditionAction() == FrameConditionAction.SKIP) {
                        int next = computeNextIndex(inst, count);
                        if (next < 0) {
                            finished = true;
                            break;
                        }
                        inst.currentIndex = next;
                        continue;
                    }
                }
                break;
            }

            if (finished) {
                activePlaybacks.remove(key, inst);
                continue;
            }

            // If every frame was skipped in this cycle, wait 1 tick to avoid tight spin
            if (guard >= count) {
                inst.waitTicks = 1;
                continue;
            }

            AnimationFrame frame = inst.animation.getFrame(inst.currentIndex);
            if (frame == null) {
                activePlaybacks.remove(key, inst);
                continue;
            }

            applyFrame(inst, frame);
            inst.lastRenderedFrame = frame;
            inst.lastRenderedIndex = inst.currentIndex;
            inst.lastRenderTick = nowTick;
            playFrameSound(inst, frame, inst.currentIndex, inst.direction < 0);
            fireFrameCommands(inst, frame, inst.currentIndex, count, inst.direction < 0);
            if (activePlaybacks.get(key) != inst) {
                continue;
            }

            int frameDelay = Math.max(1, inst.direction < 0
                    ? inst.animation.getEffectiveCloseDelayTicks(inst.currentIndex)
                    : inst.animation.getEffectiveDelayTicks(inst.currentIndex));

            if (count == 1) {
                if (inst.mode == PlaybackMode.ONCE) {
                    if (inst.animation.isCloseOnConditionLost() && inst.animation.getEndAction() == BlockAnimation.EndAction.STAY) {
                        inst.holdingOpen = true;
                    } else {
                        activePlaybacks.remove(key, inst);
                        plugin.getCommandExecutionManager().triggerAnimation(
                                inst.animation, CommandAction.CommandTrigger.ON_STOP, 0);
                    }
                } else {
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_LOOP_COMPLETE, 0);
                    int totalWait = frameDelay + inst.animation.getEndDelayTicks() + inst.animation.getLoopPauseTicks();
                    inst.minDelaySinceLastRender = totalWait;
                    inst.waitTicks = Math.max(0, totalWait - 1);
                }
                continue;
            }

            int prevIndex = inst.currentIndex;
            int prevDirection = inst.direction;
            int nextIndex = computeNextIndex(inst, count);

            if (nextIndex < 0) {
                // Reached the end of a ONCE animation
                int endDelay = inst.animation.getEndDelayTicks();
                BlockAnimation.EndAction endAction = inst.animation.getEndAction();
                if (endDelay > 0 || endAction != BlockAnimation.EndAction.STAY) {
                    inst.waitingEndDelay = true;
                    int totalWait = endDelay > 0 ? endDelay : frameDelay;
                    inst.minDelaySinceLastRender = totalWait;
                    inst.waitTicks = Math.max(0, totalWait - 1);
                } else if (inst.animation.isCloseOnConditionLost()) {
                    inst.minDelaySinceLastRender = frameDelay;
                    inst.holdingOpen = true;
                } else {
                    activePlaybacks.remove(key, inst);
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_STOP, prevIndex);
                }
                continue;
            }

            int extraPause = 0;
            if (inst.mode == PlaybackMode.LOOP && nextIndex == 0 && prevIndex == count - 1) {
                extraPause = inst.animation.getEndDelayTicks() + inst.animation.getLoopPauseTicks();
                plugin.getCommandExecutionManager().triggerAnimation(
                        inst.animation, CommandAction.CommandTrigger.ON_LOOP_COMPLETE, prevIndex);
            } else if (inst.mode == PlaybackMode.PING_PONG) {
                if (prevIndex == count - 1 && prevDirection == 1) {
                    // Reached the open/end peak -> hold for Delay After End
                    extraPause = inst.animation.getEndDelayTicks();
                } else if (prevIndex == 0 && prevDirection == -1) {
                    // Returned to Frame #1 (closed) -> hold for Loop Pause
                    extraPause = inst.animation.getLoopPauseTicks();
                    plugin.getCommandExecutionManager().triggerAnimation(
                            inst.animation, CommandAction.CommandTrigger.ON_LOOP_COMPLETE, prevIndex);
                }
            }

            int totalDelay = frameDelay + extraPause;
            inst.minDelaySinceLastRender = totalDelay;
            inst.currentIndex = nextIndex;
            inst.waitTicks = Math.max(0, totalDelay - 1);
        }
    }

    /**
     * Smoothly closes an animation back to Frame #1 when its PlayConditions become false,
     * preserving frame-rate spacing so movement/jump flickers never accelerate frames.
     */
    private void tickCloseOnConditionLost(PlaybackInstance inst, int count, int nowTick) {
        // Already closed (never opened or already back at Frame #1)
        if (inst.lastRenderedIndex <= 0) {
            inst.closingOnLost = false;
            inst.lostConditionWait = -1;
            inst.holdingOpen = false;
            inst.currentIndex = 0;
            inst.direction = 1;
            return;
        }

        // Initial wait before closing when condition is lost
        if (!inst.closingOnLost) {
            if (inst.lostConditionWait < 0) {
                inst.lostConditionWait = inst.animation.getConditionLostDelayTicks();
            }
            if (inst.lostConditionWait > 0) {
                inst.lostConditionWait--;
                return;
            }
            inst.closingOnLost = true;
            inst.holdingOpen = false;
            inst.waitingEndDelay = false;
            inst.closingOnce = false;
            inst.direction = -1;
            inst.currentIndex = Math.max(0, inst.lastRenderedIndex - 1);
            int remaining = remainingTicksForMinSpacing(inst, nowTick);
            inst.waitTicks = Math.max(inst.waitTicks, remaining);
            plugin.getCommandExecutionManager().triggerAnimation(
                    inst.animation, CommandAction.CommandTrigger.ON_CLOSE_START, Math.max(0, inst.lastRenderedIndex));
        }

        if (inst.waitTicks > 0) {
            inst.waitTicks--;
            return;
        }

        int minRemain = remainingTicksForMinSpacing(inst, nowTick);
        if (minRemain > 0) {
            inst.waitTicks = minRemain - 1;
            return;
        }

        int idx = Math.max(0, Math.min(inst.currentIndex, count - 1));
        AnimationFrame frame = inst.animation.getFrame(idx);
        if (frame != null) {
            applyFrame(inst, frame);
            inst.lastRenderedFrame = frame;
            inst.lastRenderedIndex = idx;
            inst.lastRenderTick = nowTick;
            playFrameSound(inst, frame, idx, true);
            fireFrameCommands(inst, frame, idx, count, true);
        }

        if (idx <= 0) {
            inst.closingOnLost = false;
            inst.lostConditionWait = -1;
            inst.currentIndex = 0;
            inst.direction = 1;
            inst.minDelaySinceLastRender = Math.max(1, inst.animation.getEffectiveCloseDelayTicks(0));
            plugin.getCommandExecutionManager().triggerAnimation(
                    inst.animation, CommandAction.CommandTrigger.ON_CLOSE_COMPLETE, 0);
            return;
        }

        int closeDelay = Math.max(1, inst.animation.getEffectiveCloseDelayTicks(idx));
        inst.minDelaySinceLastRender = closeDelay;
        inst.currentIndex = idx - 1;
        inst.waitTicks = Math.max(0, closeDelay - 1);
    }

    /**
     * Advances index according to PlaybackMode; returns -1 if a ONCE animation has completed.
     */
    private int computeNextIndex(PlaybackInstance inst, int count) {
        if (count <= 1) {
            return inst.mode == PlaybackMode.ONCE ? -1 : 0;
        }
        int nextIndex = inst.currentIndex + inst.direction;
        if (inst.mode == PlaybackMode.ONCE) {
            return nextIndex >= count ? -1 : nextIndex;
        } else if (inst.mode == PlaybackMode.LOOP) {
            return nextIndex >= count ? 0 : nextIndex;
        } else {
            // PING_PONG
            if (nextIndex >= count) {
                inst.direction = -1;
                return count - 2;
            } else if (nextIndex < 0) {
                inst.direction = 1;
                return 1;
            }
            return nextIndex;
        }
    }

    private static final class PlaybackInstance {
        final BlockAnimation animation;
        final PlaybackMode mode;
        final Set<UUID> clientViewers = new HashSet<>();
        AnimationFrame lastRenderedFrame;
        int lastRenderedIndex = -1;
        int lastRenderTick = -1;
        int minDelaySinceLastRender = 0;
        int currentIndex = 0;
        int direction = 1;
        int waitTicks;
        boolean paused = false;
        boolean waitingEndDelay = false;
        boolean closingOnce = false;
        boolean holdingOpen = false;
        boolean closingOnLost = false;
        int lostConditionWait = -1;
        Boolean lastConditionMet = null;

        PlaybackInstance(BlockAnimation animation, PlaybackMode mode) {
            this.animation = animation;
            this.mode = mode;
            this.waitTicks = Math.max(0, animation.getStartDelayTicks());
        }
    }
}
