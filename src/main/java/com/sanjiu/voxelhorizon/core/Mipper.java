package com.sanjiu.voxelhorizon.core;

/** Down-samples a 2x2x2 block of 32^3 sections (a 64^3 block volume) to one 32^3 LOD section. */
public final class Mipper {

    public static final int MAX_LEVEL = 4;

    private Mipper() {}

    public static VoxelizedSection downsample(VoxelizedSection[] sources) {
        if (sources == null || sources.length != 8) {
            throw new IllegalArgumentException("need exactly 8 VoxelizedSection");
        }
        VoxelizedSection out = new VoxelizedSection();
        int[] states = new int[8];
        int[] biomes = new int[8];

        for (int y = 0; y < VoxelizedSection.SIZE; y++) {
            for (int z = 0; z < VoxelizedSection.SIZE; z++) {
                for (int x = 0; x < VoxelizedSection.SIZE; x++) {
                    int blockLight = 0;
                    int skyLight = 0;
                    for (int i = 0; i < 8; i++) {
                        int gx = (x << 1) | (i & 1);
                        int gy = (y << 1) | ((i >> 1) & 1);
                        int gz = (z << 1) | ((i >> 2) & 1);
                        int si = ((gx >> 5) & 1) | (((gy >> 5) & 1) << 1) | (((gz >> 5) & 1) << 2);
                        VoxelizedSection s = sources[si];
                        if (s == null) throw new IllegalArgumentException("null source at " + si);
                        int lx = gx & 31;
                        int ly = gy & 31;
                        int lz = gz & 31;
                        states[i] = s.getStateId(lx, ly, lz);
                        biomes[i] = s.getBiomeId(lx, ly, lz);
                        blockLight = Math.max(blockLight, s.getBlockLight(lx, ly, lz));
                        skyLight = Math.max(skyLight, s.getSkyLight(lx, ly, lz));
                    }
                    int state = modeState(states);
                    int biome = modeBiome(biomes);
                    out.set(
                        x,
                        y,
                        z,
                        VoxelizedSection.packVoxel(state & 0xFFFF, (state >>> 16) & 0xF, biome, blockLight, skyLight));
                }
            }
        }
        return out;
    }

    private static int modeState(int[] values) {
        int best = 0;
        int bestCount = 0;
        for (int i = 0; i < values.length; i++) {
            int v = values[i];
            if (v == 0) continue;
            int count = 0;
            for (int value : values) if (value == v) count++;
            if (count > bestCount || (count == bestCount && v < best)) {
                best = v;
                bestCount = count;
            }
        }
        return best;
    }

    private static int modeBiome(int[] values) {
        int best = values[0];
        int bestCount = 0;
        for (int value : values) {
            int count = 0;
            for (int v : values) if (v == value) count++;
            if (count > bestCount || (count == bestCount && value < best)) {
                best = value;
                bestCount = count;
            }
        }
        return best;
    }
}
