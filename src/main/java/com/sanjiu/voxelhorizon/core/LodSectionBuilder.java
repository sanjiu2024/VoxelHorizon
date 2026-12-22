package com.sanjiu.voxelhorizon.core;

/** Builds a 32^3 VoxelizedSection from eight 16^3 SectionSource tiles. */
public final class LodSectionBuilder {

    private LodSectionBuilder() {}

    public static VoxelizedSection fromSections(SectionSource[] sources) {
        if (sources == null || sources.length != 8) {
            throw new IllegalArgumentException("need exactly 8 SectionSource");
        }
        SectionSnapshot[] snapshots = new SectionSnapshot[8];
        for (int i = 0; i < 8; i++) {
            if (sources[i] == null) throw new IllegalArgumentException("null SectionSource at " + i);
            snapshots[i] = SectionSnapshot.fromSource(sources[i]);
        }
        return SectionConverter.fromSnapshots(snapshots);
    }
}
