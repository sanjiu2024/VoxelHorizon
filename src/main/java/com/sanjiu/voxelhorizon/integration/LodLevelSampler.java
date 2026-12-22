package com.sanjiu.voxelhorizon.integration;

import net.minecraft.world.World;

import com.sanjiu.voxelhorizon.core.LodMesh;
import com.sanjiu.voxelhorizon.core.LodMeshBuilder;
import com.sanjiu.voxelhorizon.core.LodSection;
import com.sanjiu.voxelhorizon.core.Mipper;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;

/** Recursive LOD builder: level N covers 32*2^N blocks with a 32^3 coarse mesh at scale 2^N. */
public final class LodLevelSampler {

    private LodLevelSampler() {}

    public static LodSection sample(World world, int level, int baseX, int baseY, int baseZ) {
        if (level < 0 || level > Mipper.MAX_LEVEL) {
            throw new IllegalArgumentException("level out of range: " + level);
        }
        VoxelizedSection coarse = sampleCoarse(world, level, baseX, baseY, baseZ);
        LodMesh mesh = LodMeshBuilder.build(coarse);
        return new LodSection(baseX, baseY, baseZ, mesh, 1 << level);
    }

    public static VoxelizedSection sampleCoarse(World world, int level, int baseX, int baseY, int baseZ) {
        if (world == null) throw new IllegalArgumentException("null World");
        if (level < 0 || level > Mipper.MAX_LEVEL) {
            throw new IllegalArgumentException("level out of range: " + level);
        }
        if (level == 0) return WorldLodSampler.sample(world, baseX, baseY, baseZ);
        int childSize = 32 << (level - 1);
        VoxelizedSection[] children = new VoxelizedSection[8];
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = sx | (sy << 1) | (sz << 2);
                    children[idx] = sampleCoarse(
                        world,
                        level - 1,
                        baseX + sx * childSize,
                        baseY + sy * childSize,
                        baseZ + sz * childSize);
                }
            }
        }
        return Mipper.downsample(children);
    }
}
