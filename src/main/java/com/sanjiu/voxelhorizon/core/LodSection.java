package com.sanjiu.voxelhorizon.core;

/** One sampled 32^3 LOD section with its world base coordinates. */
public final class LodSection {

    public final int baseX;
    public final int baseY;
    public final int baseZ;
    public final LodMesh mesh;

    public LodSection(int baseX, int baseY, int baseZ, LodMesh mesh) {
        this.baseX = baseX;
        this.baseY = baseY;
        this.baseZ = baseZ;
        this.mesh = mesh;
    }
}
