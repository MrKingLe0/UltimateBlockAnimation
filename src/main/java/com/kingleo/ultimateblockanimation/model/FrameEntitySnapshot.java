package com.kingleo.ultimateblockanimation.model;

/**
 * Stores a serialized entity snapshot relative to an animation region's minimum corner.
 */
public final class FrameEntitySnapshot {

    private final double relX;
    private final double relY;
    private final double relZ;
    private final float yaw;
    private final float pitch;
    private final String nbtData;

    public FrameEntitySnapshot(double relX, double relY, double relZ, float yaw, float pitch, String nbtData) {
        this.relX = relX;
        this.relY = relY;
        this.relZ = relZ;
        this.yaw = yaw;
        this.pitch = pitch;
        this.nbtData = nbtData;
    }

    public double getRelX() {
        return relX;
    }

    public double getRelY() {
        return relY;
    }

    public double getRelZ() {
        return relZ;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public String getNbtData() {
        return nbtData;
    }
}
