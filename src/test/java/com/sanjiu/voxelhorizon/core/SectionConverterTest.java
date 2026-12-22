package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SectionConverterTest {

    private static SectionSnapshot filled(int index) {
        SectionSnapshot s = new SectionSnapshot();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    s.setBlock(x, y, z, 100 + index, index & 0xF);
                    s.setBlockLight(x, y, z, (index + x) & 0xF);
                    s.setSkyLight(x, y, z, (index + y) & 0xF);
                }
                for (int x = 0; x < 16; x++) s.setBiomeId(x, z, 200 + index);
            }
        }
        return s;
    }

    @Test
    void mapsAllEightQuadrantsExactly() {
        SectionSnapshot[] snapshots = new SectionSnapshot[8];
        for (int i = 0; i < 8; i++) snapshots[i] = filled(i);

        VoxelizedSection out = SectionConverter.fromSnapshots(snapshots);
        for (int y = 0; y < 32; y++) {
            for (int z = 0; z < 32; z++) {
                for (int x = 0; x < 32; x++) {
                    int i = SectionConverter.snapshotIndex(x >> 4, y >> 4, z >> 4);
                    assertEquals(100 + i, out.getBlockId(x, y, z), "block at " + x + "," + y + "," + z);
                    assertEquals(i & 0xF, out.getMeta(x, y, z));
                    assertEquals(200 + i, out.getBiomeId(x, y, z));
                    assertEquals((i + (x & 15)) & 0xF, out.getBlockLight(x, y, z));
                    assertEquals((i + (y & 15)) & 0xF, out.getSkyLight(x, y, z));
                }
            }
        }
    }

    @Test
    void emptySnapshotsProduceNoAir() {
        SectionSnapshot[] snapshots = new SectionSnapshot[8];
        for (int i = 0; i < 8; i++) snapshots[i] = new SectionSnapshot();
        assertEquals(
            0,
            SectionConverter.fromSnapshots(snapshots)
                .nonAirCount());
    }

    @Test
    void rejectsWrongSnapshotCount() {
        assertThrows(IllegalArgumentException.class, () -> SectionConverter.fromSnapshots(new SectionSnapshot[7]));
    }
}
