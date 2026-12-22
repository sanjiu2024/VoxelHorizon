package com.sanjiu.voxelhorizon.core;

/** Combines eight 16^3 snapshots into one 32^3 section. */
public final class SectionConverter {

    private SectionConverter() {}

    /** snapshot array index = sx | (sy << 1) | (sz << 2), sx/sy/sz in {0,1}. */
    public static int snapshotIndex(int sx, int sy, int sz) {
        return sx | (sy << 1) | (sz << 2);
    }

    public static VoxelizedSection fromSnapshots(SectionSnapshot[] snapshots) {
        if (snapshots == null || snapshots.length != 8) {
            throw new IllegalArgumentException("need exactly 8 SectionSnapshot");
        }
        VoxelizedSection out = new VoxelizedSection();
        for (int y = 0; y < VoxelizedSection.SIZE; y++) {
            for (int z = 0; z < VoxelizedSection.SIZE; z++) {
                for (int x = 0; x < VoxelizedSection.SIZE; x++) {
                    int sx = x >> 4;
                    int sy = y >> 4;
                    int sz = z >> 4;
                    SectionSnapshot s = snapshots[snapshotIndex(sx, sy, sz)];
                    if (s == null)
                        throw new IllegalArgumentException("null snapshot at index " + snapshotIndex(sx, sy, sz));
                    int lx = x & 15;
                    int ly = y & 15;
                    int lz = z & 15;
                    out.set(
                        x,
                        y,
                        z,
                        VoxelizedSection.packVoxel(
                            s.getBlockId(lx, ly, lz),
                            s.getMetadata(lx, ly, lz),
                            s.getBiomeId(lx, lz),
                            s.getBlockLight(lx, ly, lz),
                            s.getSkyLight(lx, ly, lz)));
                }
            }
        }
        return out;
    }
}
