package com.sanjiu.voxelhorizon.core;

/** One sampled LOD section with its world base coordinates and render scale. */
public final class LodSection {

    public final int baseX;
    public final int baseY;
    public final int baseZ;
    public final LodMesh mesh;
    public final int scale;
    public final VoxelizedSection coarse;
    public final byte[] boundarySolid;

    public LodSection(int baseX, int baseY, int baseZ, LodMesh mesh) {
        this(baseX, baseY, baseZ, mesh, 1);
    }

    public LodSection(int baseX, int baseY, int baseZ, LodMesh mesh, int scale) {
        this(baseX, baseY, baseZ, mesh, scale, null);
    }

    public LodSection(int baseX, int baseY, int baseZ, LodMesh mesh, int scale, VoxelizedSection coarse) {
        this(baseX, baseY, baseZ, mesh, scale, coarse, null);
    }

    public LodSection(int baseX, int baseY, int baseZ, LodMesh mesh, int scale, VoxelizedSection coarse, byte[] boundarySolid) {
        this.baseX = baseX;
        this.baseY = baseY;
        this.baseZ = baseZ;
        this.mesh = mesh;
        this.scale = scale;
        this.coarse = coarse;
        this.boundarySolid = boundarySolid;
    }
}
