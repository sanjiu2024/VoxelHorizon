package com.sanjiu.voxelhorizon.core;

/** A 32 x 32 x 32 LOD voxel section. One long per voxel (same order as Voxy's WorldSection). */
public final class VoxelizedSection {

    public static final int SIZE = 32;
    public static final int VOLUME = SIZE * SIZE * SIZE;

    public static final int STATE_BITS = 20;
    public static final int STATE_MASK = (1 << STATE_BITS) - 1;
    public static final int BIOME_BITS = 12;
    public static final int BIOME_MASK = (1 << BIOME_BITS) - 1;
    public static final int LIGHT_MASK = 0xF;

    private final long[] data;

    public VoxelizedSection() {
        this(new long[VOLUME]);
    }

    public VoxelizedSection(long[] data) {
        if (data == null || data.length != VOLUME) {
            throw new IllegalArgumentException("data must have " + VOLUME + " longs");
        }
        this.data = data;
    }

    public static int index(int x, int y, int z) {
        checkCoord(x, y, z);
        return (y << 10) | (z << 5) | x;
    }

    private static void checkCoord(int x, int y, int z) {
        if ((x | y | z) < 0 || x >= SIZE || y >= SIZE || z >= SIZE) {
            throw new IndexOutOfBoundsException("out of 32^3 bounds: " + x + "," + y + "," + z);
        }
    }

    /** blockId: 16 bits, meta: 4 bits -> stateId: 20 bits. */
    public static int stateId(int blockId, int meta) {
        if (blockId < 0 || blockId > 0xFFFF) throw new IllegalArgumentException("blockId out of 16-bit range");
        if (meta < 0 || meta > 0xF) throw new IllegalArgumentException("meta out of 4-bit range");
        return (blockId & 0xFFFF) | ((meta & 0xF) << 16);
    }

    public static long packVoxel(int blockId, int meta, int biomeId, int blockLight, int skyLight) {
        if (biomeId < 0 || biomeId > BIOME_MASK) throw new IllegalArgumentException("biomeId out of 12-bit range");
        if (blockLight < 0 || blockLight > 0xF) throw new IllegalArgumentException("blockLight out of 0..15");
        if (skyLight < 0 || skyLight > 0xF) throw new IllegalArgumentException("skyLight out of 0..15");
        return (long) stateId(blockId, meta) | ((long) biomeId << 20)
            | ((long) blockLight << 32)
            | ((long) skyLight << 36);
    }

    public long get(int x, int y, int z) {
        return data[index(x, y, z)];
    }

    public void set(int x, int y, int z, long value) {
        data[index(x, y, z)] = value;
    }

    public int getStateId(int x, int y, int z) {
        return (int) (get(x, y, z) & STATE_MASK);
    }

    public int getBlockId(int x, int y, int z) {
        return getStateId(x, y, z) & 0xFFFF;
    }

    public int getMeta(int x, int y, int z) {
        return (getStateId(x, y, z) >>> 16) & 0xF;
    }

    public int getBiomeId(int x, int y, int z) {
        return (int) ((get(x, y, z) >>> 20) & BIOME_MASK);
    }

    public int getBlockLight(int x, int y, int z) {
        return (int) ((get(x, y, z) >>> 32) & LIGHT_MASK);
    }

    public int getSkyLight(int x, int y, int z) {
        return (int) ((get(x, y, z) >>> 36) & LIGHT_MASK);
    }

    public void setStateId(int x, int y, int z, int stateId) {
        if (stateId < 0 || stateId > STATE_MASK) throw new IllegalArgumentException("stateId out of 20-bit range");
        int i = index(x, y, z);
        data[i] = (data[i] & ~STATE_MASK) | (stateId & STATE_MASK);
    }

    public void setBiomeId(int x, int y, int z, int biomeId) {
        if (biomeId < 0 || biomeId > BIOME_MASK) throw new IllegalArgumentException("biomeId out of 12-bit range");
        int i = index(x, y, z);
        data[i] = (data[i] & ~((long) BIOME_MASK << 20)) | ((long) biomeId << 20);
    }

    public void setBlockLight(int x, int y, int z, int value) {
        checkLight(value, "blockLight");
        int i = index(x, y, z);
        data[i] = (data[i] & ~(0xFL << 32)) | ((long) value << 32);
    }

    public void setSkyLight(int x, int y, int z, int value) {
        checkLight(value, "skyLight");
        int i = index(x, y, z);
        data[i] = (data[i] & ~(0xFL << 36)) | ((long) value << 36);
    }

    private static void checkLight(int value, String name) {
        if (value < 0 || value > 0xF) throw new IllegalArgumentException(name + " out of 0..15");
    }

    public long[] data() {
        return data;
    }

    public int nonAirCount() {
        int count = 0;
        for (long v : data) {
            if ((v & STATE_MASK) != 0) count++;
        }
        return count;
    }
}
