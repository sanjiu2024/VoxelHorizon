package com.sanjiu.voxelhorizon.integration;

import net.minecraft.world.World;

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
                    sources[idx] = new WorldSectionSource(world, baseX + sx * 16, baseY + sy * 16, baseZ + sz * 16);
                }
            }
        }
        return LodSectionBuilder.fromSections(sources);
    }
}
