package com.kingleo.ultimateblockanimation.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.BoundingBox;

/**
 * Immutable 3D axis-aligned region representing an animation's block bounds.
 */
public final class BlockRegion {

    private final String worldName;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;

    public BlockRegion(String worldName, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.worldName = worldName;
        this.minX = Math.min(x1, x2);
        this.minY = Math.min(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxY = Math.max(y1, y2);
        this.maxZ = Math.max(z1, z2);
    }

    public static BlockRegion fromLocations(Location pos1, Location pos2) {
        return new BlockRegion(
                pos1.getWorld().getName(),
                pos1.getBlockX(), pos1.getBlockY(), pos1.getBlockZ(),
                pos2.getBlockX(), pos2.getBlockY(), pos2.getBlockZ()
        );
    }

    public String getWorldName() {
        return worldName;
    }

    public World getWorld() {
        return Bukkit.getWorld(worldName);
    }

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public int getWidth() {
        return (maxX - minX) + 1;
    }

    public int getHeight() {
        return (maxY - minY) + 1;
    }

    public int getLength() {
        return (maxZ - minZ) + 1;
    }

    public int getVolume() {
        return getWidth() * getHeight() * getLength();
    }

    public int toIndex(int relX, int relY, int relZ) {
        return (relY * getLength() + relZ) * getWidth() + relX;
    }

    public Location getCenter() {
        World world = getWorld();
        if (world == null) {
            return null;
        }
        return new Location(
                world,
                (minX + maxX + 1) / 2.0,
                (minY + maxY + 1) / 2.0,
                (minZ + maxZ + 1) / 2.0
        );
    }

    public BoundingBox toBoundingBox() {
        return new BoundingBox(minX, minY, minZ, maxX + 1.0, maxY + 1.0, maxZ + 1.0);
    }

    /**
     * Squared distance from a location to the closest point on this region's 3D bounding box.
     * Prevents false distance drops when standing next to wide/tall animations or jumping.
     */
    public double distanceSquaredTo(Location loc) {
        if (loc == null || loc.getWorld() == null || !loc.getWorld().getName().equals(worldName)) {
            return Double.MAX_VALUE;
        }
        double cx = Math.max(minX, Math.min(loc.getX(), maxX + 1.0));
        double cy = Math.max(minY, Math.min(loc.getY(), maxY + 1.0));
        double cz = Math.max(minZ, Math.min(loc.getZ(), maxZ + 1.0));
        double dx = loc.getX() - cx;
        double dy = loc.getY() - cy;
        double dz = loc.getZ() - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Checks whether all chunks overlapping this region are currently loaded.
     */
    public boolean areChunksLoaded() {
        World world = getWorld();
        if (world == null) {
            return false;
        }
        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!world.isChunkLoaded(cx, cz)) {
                    return false;
                }
            }
        }
        return true;
    }

    public String formatBounds() {
        return worldName + " (" + minX + "," + minY + "," + minZ + " -> " + maxX + "," + maxY + "," + maxZ + ")";
    }
}
