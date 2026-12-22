package com.sanjiu.voxelhorizon.core;

/** Compact exposed-face mesh for one 32^3 section. Quad encoding matches the P0 C++ mesher. */
public final class LodMesh {

    public final long[] quads;
    public final int count;

    public LodMesh(long[] quads, int count) {
        this.quads = quads;
        this.count = count;
    }

    public long quad(int index) {
        if (index < 0 || index >= count) throw new IndexOutOfBoundsException("quad " + index);
        return quads[index];
    }
}
