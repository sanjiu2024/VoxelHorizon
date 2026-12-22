package com.sanjiu.voxelhorizon.core;

/** Returns {minU, maxU, minV, maxV} for one face of a block. */
public interface LodTextureLookup {

    float[] uv(int blockId, int meta, int face);
}
