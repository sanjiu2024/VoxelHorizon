package com.sanjiu.voxelhorizon.integration;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.sanjiu.voxelhorizon.core.LodSectionBuilder;
import com.sanjiu.voxelhorizon.core.SectionSource;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;

/** Samples a 32^3 LOD section from a live World (8 x 16^3 tiles). */
public final class WorldLodSampler {

    private WorldLodSampler() {}

    public static VoxelizedSection sample(World world, int baseX, int baseY, int baseZ) {
        if (world == null) throw new IllegalArgumentException("null World");
        SectionSource[] sources = new SectionSource[8];
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = sx | (sy << 1) | (sz << 2);
                    int tx = baseX + sx * 16;
                    int ty = baseY + sy * 16;
                    int tz = baseZ + sz * 16;
                    Chunk chunk = null;
                    Chunk loaded = world.getChunkFromChunkCoords(tx >> 4, tz >> 4);
                    if (loaded == null || loaded.isEmpty()) {
                        chunk = ChunkDiskCache.get(world, tx >> 4, tz >> 4);
                    }
                    sources[idx] = chunk == null ? new WorldSectionSource(world, tx, ty, tz)
                        : new ChunkSectionSource(chunk, tx, ty, tz);
                }
            }
        }
        return LodSectionBuilder.fromSections(sources);
    }
}
