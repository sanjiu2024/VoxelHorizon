package com.sanjiu.voxelhorizon.core;

/** A 16^3 section data source: the common input for SectionSnapshot.fromSource. */
public interface SectionSource {

    int getBlockId(int x, int y, int z);

    int getMetadata(int x, int y, int z);

    int getBiomeId(int x, int z);

    int getBlockLight(int x, int y, int z);

    int getSkyLight(int x, int y, int z);
}
