package com.kingleo.ultimateblockanimation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a full block animation series with settings, opening/closing timing, play conditions, and ordered frames.
 */
public final class BlockAnimation {

    /**
     * What happens after a ONCE animation finishes its last frame and waits endDelayTicks.
     */
    public enum EndAction {
        STAY("Stay at Last Frame"),
        RESET_FIRST("Snap Back to Frame #1"),
        REVERSE_CLOSE("Play Reverse to Close");

        private final String displayName;

        EndAction(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static EndAction fromString(String value) {
            if (value == null) return STAY;
            for (EndAction a : values()) {
                if (a.name().equalsIgnoreCase(value.trim())) return a;
            }
            return STAY;
        }
    }

    private String name;
    private BlockRegion region;
    private BlockUpdateMode updateMode = BlockUpdateMode.REAL;
    private boolean includeAir = true;
    private boolean includeEntities = false;
    private boolean freezeEntities = false;
    private boolean autoPlay = false;
    private PlaybackMode playbackMode = PlaybackMode.LOOP;
    private int defaultDelayTicks = 10;
    private int startDelayTicks = 0;
    private int endDelayTicks = 0;
    private int closeDelayTicks = 0; // 0 = same speed as opening
    private int loopPauseTicks = 0;
    private EndAction endAction = EndAction.STAY;
    private boolean closeOnConditionLost = false;
    private int conditionLostDelayTicks = 0;
    private boolean applyPhysics = false;
    private int viewDistance = 64;

    private final PlayCondition playCondition = new PlayCondition();
    private final List<AnimationFrame> frames = new ArrayList<>();
    private final List<CommandAction> commands = new ArrayList<>();
    private AnimationFrame originalBlocksBackup;

    public BlockAnimation(String name, BlockRegion region) {
        this.name = name;
        this.region = region;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public BlockRegion getRegion() {
        return region;
    }

    public void setRegion(BlockRegion region) {
        this.region = region;
    }

    public AnimationFrame getOriginalBlocksBackup() {
        return originalBlocksBackup;
    }

    public void setOriginalBlocksBackup(AnimationFrame originalBlocksBackup) {
        this.originalBlocksBackup = originalBlocksBackup;
    }

    public BlockUpdateMode getUpdateMode() {
        return updateMode;
    }

    public void setUpdateMode(BlockUpdateMode updateMode) {
        this.updateMode = updateMode;
    }

    public boolean isIncludeAir() {
        return includeAir;
    }

    public void setIncludeAir(boolean includeAir) {
        this.includeAir = includeAir;
    }

    public boolean isIncludeEntities() {
        return includeEntities;
    }

    public void setIncludeEntities(boolean includeEntities) {
        this.includeEntities = includeEntities;
    }

    public boolean isFreezeEntities() {
        return freezeEntities;
    }

    public void setFreezeEntities(boolean freezeEntities) {
        this.freezeEntities = freezeEntities;
    }

    public boolean isAutoPlay() {
        return autoPlay;
    }

    public void setAutoPlay(boolean autoPlay) {
        this.autoPlay = autoPlay;
    }

    public PlaybackMode getPlaybackMode() {
        return playbackMode;
    }

    public void setPlaybackMode(PlaybackMode playbackMode) {
        this.playbackMode = playbackMode;
    }

    public int getDefaultDelayTicks() {
        return defaultDelayTicks;
    }

    public void setDefaultDelayTicks(int defaultDelayTicks) {
        this.defaultDelayTicks = Math.max(1, defaultDelayTicks);
    }

    public int getStartDelayTicks() {
        return startDelayTicks;
    }

    public void setStartDelayTicks(int startDelayTicks) {
        this.startDelayTicks = Math.max(0, startDelayTicks);
    }

    public int getEndDelayTicks() {
        return endDelayTicks;
    }

    public void setEndDelayTicks(int endDelayTicks) {
        this.endDelayTicks = Math.max(0, endDelayTicks);
    }

    public int getCloseDelayTicks() {
        return closeDelayTicks;
    }

    public void setCloseDelayTicks(int closeDelayTicks) {
        this.closeDelayTicks = Math.max(0, closeDelayTicks);
    }

    public int getLoopPauseTicks() {
        return loopPauseTicks;
    }

    public void setLoopPauseTicks(int loopPauseTicks) {
        this.loopPauseTicks = Math.max(0, loopPauseTicks);
    }

    public EndAction getEndAction() {
        return endAction;
    }

    public void setEndAction(EndAction endAction) {
        this.endAction = endAction != null ? endAction : EndAction.STAY;
    }

    public boolean isCloseOnConditionLost() {
        return closeOnConditionLost;
    }

    public void setCloseOnConditionLost(boolean closeOnConditionLost) {
        this.closeOnConditionLost = closeOnConditionLost;
    }

    public int getConditionLostDelayTicks() {
        return conditionLostDelayTicks;
    }

    public void setConditionLostDelayTicks(int conditionLostDelayTicks) {
        this.conditionLostDelayTicks = Math.max(0, conditionLostDelayTicks);
    }

    public boolean isApplyPhysics() {
        return applyPhysics;
    }

    public void setApplyPhysics(boolean applyPhysics) {
        this.applyPhysics = applyPhysics;
    }

    public int getViewDistance() {
        return viewDistance;
    }

    public void setViewDistance(int viewDistance) {
        this.viewDistance = Math.max(8, Math.min(256, viewDistance));
    }

    public PlayCondition getPlayCondition() {
        return playCondition;
    }

    public List<CommandAction> getCommands() {
        return Collections.unmodifiableList(commands);
    }

    public void addCommand(CommandAction action) {
        if (action != null) {
            commands.add(action);
        }
    }

    public CommandAction removeCommand(int index) {
        if (index < 0 || index >= commands.size()) return null;
        return commands.remove(index);
    }

    public void clearCommands() {
        commands.clear();
    }

    public void setCommands(List<CommandAction> list) {
        commands.clear();
        if (list != null) {
            for (CommandAction a : list) {
                if (a != null) commands.add(a);
            }
        }
    }

    public List<AnimationFrame> getFrames() {
        return Collections.unmodifiableList(frames);
    }

    public int getFrameCount() {
        return frames.size();
    }

    public AnimationFrame getFrame(int index) {
        if (index < 0 || index >= frames.size()) {
            return null;
        }
        return frames.get(index);
    }

    public void addFrame(AnimationFrame frame) {
        frames.add(frame);
    }

    public void insertFrame(int index, AnimationFrame frame) {
        int clamped = Math.max(0, Math.min(index, frames.size()));
        frames.add(clamped, frame);
    }

    public void setFrame(int index, AnimationFrame frame) {
        if (index >= 0 && index < frames.size()) {
            frames.set(index, frame);
        }
    }

    public AnimationFrame removeFrame(int index) {
        if (index < 0 || index >= frames.size()) {
            return null;
        }
        return frames.remove(index);
    }

    public boolean moveFrame(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= frames.size() || toIndex < 0 || toIndex >= frames.size()) {
            return false;
        }
        AnimationFrame frame = frames.remove(fromIndex);
        frames.add(toIndex, frame);
        return true;
    }

    public int getEffectiveDelayTicks(int frameIndex) {
        AnimationFrame frame = getFrame(frameIndex);
        if (frame != null && frame.getDelayTicks() > 0) {
            return frame.getDelayTicks();
        }
        return defaultDelayTicks;
    }

    public int getEffectiveCloseDelayTicks(int frameIndex) {
        if (closeDelayTicks > 0) {
            return closeDelayTicks;
        }
        return getEffectiveDelayTicks(frameIndex);
    }
}
