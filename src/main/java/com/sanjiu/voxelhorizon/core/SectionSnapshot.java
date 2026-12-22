package com.sanjiu.voxelhorizon.core;

/** A 16 x 16 x 16 source snapshot (one 1.7.10 chunk section before 32^3 conversion). */
public final class SectionSnapshot implements SectionSource {

    public static final int SIZE = 16;
    public static final int VOLUME = SIZE * SIZE * SIZE;
    public static final int BIOME_COUNT = SIZE * SIZE;

    public final short[] blockIds = new short[VOLUME];
    public final byte[] metadata = new byte[VOLUME];
    public final short[] biomeIds = new short[BIOME_COUNT];
    public final byte[] blockLight = new byte[VOLUME];
    public final byte[] skyLight = new byte[VOLUME];

    public static int index(int x, int y, int z) {
        if ((x | y | z) < 0 || x >= SIZE || y >= SIZE || z >= SIZE) {
            throw new IndexOutOfBoundsException("out of 16^3 bounds: " + x + "," + y + "," + z);
        }
        return (y << 8) | (z << 4) | x;
    }

    public static int biomeIndex(int x, int z) {
        if ((x | z) < 0 || x >= SIZE || z >= SIZE) {
            throw new IndexOutOfBoundsException("out of 16x16 biome bounds: " + x + "," + z);
        }
        return (z << 4) | x;
    }

    public int getBlockId(int x, int y, int z) {
        return blockIds[index(x, y, z)] & 0xFFFF;
    }

    public int getMetadata(int x, int y, int z) {
        return metadata[index(x, y, z)] & 0xF;
    }

    public int getBiomeId(int x, int z) {
        return biomeIds[biomeIndex(x, z)] & 0xFFF;
    }

    public int getBlockLight(int x, int y, int z) {
        return blockLight[index(x, y, z)] & 0xF;
    }

    public int getSkyLight(int x, int y, int z) {
        return skyLight[index(x, y, z)] & 0xF;
    }

    public void setBlock(int x, int y, int z, int blockId, int meta) {
        int i = index(x, y, z);
        blockIds[i] = (short) blockId;
        metadata[i] = (byte) meta;
    }

    public void setBiomeId(int x, int z, int biomeId) {
        biomeIds[biomeIndex(x, z)] = (short) biomeId;
    }

    public void setBlockLight(int x, int y, int z, int value) {
        blockLight[index(x, y, z)] = (byte) value;
    }

    public void setSkyLight(int x, int y, int z, int value) {
        skyLight[index(x, y, z)] = (byte) value;
    }

    public static SectionSnapshot fromSource(SectionSource source) {
        if (source == null) throw new IllegalArgumentException("null source");
        SectionSnapshot s = new SectionSnapshot();
        for (int y = 0; y < SIZE; y++) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    s.setBlock(x, y, z, source.getBlockId(x, y, z), source.getMetadata(x, y, z));
                    s.setBlockLight(x, y, z, source.getBlockLight(x, y, z));
                    s.setSkyLight(x, y, z, source.getSkyLight(x, y, z));
                    s.setBiomeId(x, z, source.getBiomeId(x, z));
                }
            }
        }
        return s;
    }
}
