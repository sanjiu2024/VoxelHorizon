package com.sanjiu.voxelhorizon;

import com.sanjiu.voxelhorizon.core.LodSectionBuilder;
import com.sanjiu.voxelhorizon.core.SectionSnapshot;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;
import com.sanjiu.voxelhorizon.core.WorldEngine;

/** Runs a tiny pure-Java data-layer check inside the dev client's JVM. */
public final class DevSelfTest {

    private DevSelfTest() {}

    public static String run() {
        SectionSnapshot[] snapshots = new SectionSnapshot[8];
        for (int i = 0; i < 8; i++) {
            SectionSnapshot s = new SectionSnapshot();
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        s.setBlock(x, y, z, 1, 0);
                        s.setBlockLight(x, y, z, 0);
                        s.setSkyLight(x, y, z, 15);
                    }
                    for (int x = 0; x < 16; x++) s.setBiomeId(x, z, 1);
                }
            }
            snapshots[i] = s;
        }

        VoxelizedSection section = LodSectionBuilder.fromSections(snapshots);
        WorldEngine engine = new WorldEngine();
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    engine.insertLevel0(sx, sy, sz, section);
                }
            }
        }
        VoxelizedSection level1 = engine.get(1, 0, 0, 0);
        if (level1 == null) throw new IllegalStateException("level1 not built");
        if (level1.getBlockId(0, 0, 0) != 1) throw new IllegalStateException("unexpected block id");
        return "PASS volume=" + VoxelizedSection.VOLUME
            + " nonAir="
            + section.nonAirCount()
            + " sections="
            + engine.sectionCount();
    }
}
