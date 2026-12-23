package com.sanjiu.voxelhorizon.core;

import java.util.Arrays;

/** CPU exposed-face mesher for VoxelizedSection. No greedy merge yet. */
public final class LodMeshBuilder {

    private static final int[] DX = { 1, -1, 0, 0, 0, 0 };
    private static final int[] DY = { 0, 0, 1, -1, 0, 0 };
    private static final int[] DZ = { 0, 0, 0, 0, 1, -1 };

    private LodMeshBuilder() {}

    public static LodMesh build(VoxelizedSection section) {
        return build(section, false);
    }

    public static LodMesh build(VoxelizedSection section, boolean cullSectionBoundary) {
        long[] out = new long[1024];
        int count = 0;
        for (int y = 0; y < VoxelizedSection.SIZE; y++) {
            for (int z = 0; z < VoxelizedSection.SIZE; z++) {
                for (int x = 0; x < VoxelizedSection.SIZE; x++) {
                    int state = section.getStateId(x, y, z);
                    if (state == 0) continue;
                    int blockId = state & 0xFFFF;
                    int meta = (state >>> 16) & 0xF;
                    if (blockId == 8 || blockId == 9) continue;
                    for (int face = 0; face < 6; face++) {
                        int nx = x + DX[face];
                        int ny = y + DY[face];
                        int nz = z + DZ[face];
                        boolean outside = nx < 0 || nx >= VoxelizedSection.SIZE
                            || ny < 0
                            || ny >= VoxelizedSection.SIZE
                            || nz < 0
                            || nz >= VoxelizedSection.SIZE;
                        if (outside) {
                            if (cullSectionBoundary) continue;
                        } else if (section.getStateId(nx, ny, nz) != 0) {
                            continue;
                        }
                        int sky = section.getSkyLight(x, y, z);
                        int blockLight = section.getBlockLight(x, y, z);
                        if (nx >= 0 && nx < VoxelizedSection.SIZE
                            && ny >= 0
                            && ny < VoxelizedSection.SIZE
                            && nz >= 0
                            && nz < VoxelizedSection.SIZE) {
                            sky = section.getSkyLight(nx, ny, nz);
                            blockLight = section.getBlockLight(nx, ny, nz);
                        }
                        if (count == out.length) out = Arrays.copyOf(out, out.length * 2);
                        out[count++] = (long) x | ((long) y << 5)
                            | ((long) z << 10)
                            | ((long) face << 15)
                            | ((long) blockId << 18)
                            | ((long) meta << 34)
                            | ((long) sky << 38)
                            | ((long) blockLight << 42);
                    }
                }
            }
        }
        return new LodMesh(out, count);
    }
}
