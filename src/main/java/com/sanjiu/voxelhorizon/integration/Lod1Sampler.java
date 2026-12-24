package com.sanjiu.voxelhorizon.integration;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.gtnewhorizons.angelica.glsm.backend.RenderBackend;
import com.sanjiu.voxelhorizon.client.GpuMipper;

import com.sanjiu.voxelhorizon.core.LodMesh;
import com.sanjiu.voxelhorizon.core.LodMeshBuilder;
import com.sanjiu.voxelhorizon.core.LodSection;
import com.sanjiu.voxelhorizon.core.Mipper;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;

/** Builds a 64^3 LOD1 section (32^3 coarse mesh rendered at scale 2). */
public final class Lod1Sampler {

    private Lod1Sampler() {}

    public static LodSection sample(World world, int baseX, int baseY, int baseZ) {
        return sample(world, baseX, baseY, baseZ, false);
    }

    public static LodSection sample(World world, int baseX, int baseY, int baseZ, boolean cullSectionBoundary) {
        if (world == null) throw new IllegalArgumentException("null World");
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = sx | (sy << 1) | (sz << 2);
                    sources[idx] = WorldLodSampler.sample(world, baseX + sx * 32, baseY + sy * 32, baseZ + sz * 32);
                }
            }
        }
        return buildFromSources(sources, baseX, baseY, baseZ, cullSectionBoundary);
    }

    public static LodSection sampleNoMesh(World world, int baseX, int baseY, int baseZ) {
        return sampleNoMesh(world, baseX, baseY, baseZ, null);
    }

    public static LodSection sampleNoMesh(World world, int baseX, int baseY, int baseZ, RenderBackend backend) {
        if (world == null) throw new IllegalArgumentException("null World");
        if (isEmptyLayer(world, baseX, baseY, baseZ)) {
            return new LodSection(baseX, baseY, baseZ, new LodMesh(new long[0], 0), 2, new VoxelizedSection());
        }
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = sx | (sy << 1) | (sz << 2);
                    sources[idx] = WorldLodSampler.sample(world, baseX + sx * 32, baseY + sy * 32, baseZ + sz * 32);
                }
            }
        }
        VoxelizedSection coarse = backend == null ? null : GpuMipper.downsample(backend, sources);
        if (coarse == null) coarse = Mipper.downsample(sources);
        return new LodSection(baseX, baseY, baseZ, new LodMesh(new long[0], 0), 2, coarse);
    }

    private static boolean isEmptyLayer(World world, int baseX, int baseY, int baseZ) {
        int max = 0;
        for (int cz = 0; cz < 4; cz++) {
            for (int cx = 0; cx < 4; cx++) {
                Chunk c = world.getChunkFromChunkCoords((baseX >> 4) + cx, (baseZ >> 4) + cz);
                if (c == null || c.isEmpty()) return false;
                int[] hm = c.heightMap;
                if (hm == null) return false;
                for (int h : hm) if (h > max) max = h;
            }
        }
        return max > 0 && baseY > max;
    }

    public static LodSection buildFromSources(VoxelizedSection[] sources, int baseX, int baseY, int baseZ) {
        return buildFromSources(sources, baseX, baseY, baseZ, false);
    }

    public static LodSection buildFromSources(VoxelizedSection[] sources, int baseX, int baseY, int baseZ,
        boolean cullSectionBoundary) {
        VoxelizedSection coarse = Mipper.downsample(sources);
        LodMesh mesh = LodMeshBuilder.build(coarse, cullSectionBoundary);
        return new LodSection(baseX, baseY, baseZ, mesh, 2, coarse);
    }
}
