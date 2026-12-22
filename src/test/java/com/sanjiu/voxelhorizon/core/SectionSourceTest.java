package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SectionSourceTest {

    private static final class FakeSource implements SectionSource {

        @Override
        public int getBlockId(int x, int y, int z) {
            return (x + y * 16 + z * 256) & 0xFFFF;
        }

        @Override
        public int getMetadata(int x, int y, int z) {
            return (x + y + z) & 0xF;
        }

        @Override
        public int getBiomeId(int x, int z) {
            return (x + z * 16) & 0xFFF;
        }

        @Override
        public int getBlockLight(int x, int y, int z) {
            return (x + y) & 0xF;
        }

        @Override
        public int getSkyLight(int x, int y, int z) {
            return (y + z) & 0xF;
        }
    }

    @Test
    void fromSourceCopiesEveryField() {
        SectionSource src = new FakeSource();
        SectionSnapshot s = SectionSnapshot.fromSource(src);
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    assertEquals(src.getBlockId(x, y, z), s.getBlockId(x, y, z));
                    assertEquals(src.getMetadata(x, y, z), s.getMetadata(x, y, z));
                    assertEquals(src.getBlockLight(x, y, z), s.getBlockLight(x, y, z));
                    assertEquals(src.getSkyLight(x, y, z), s.getSkyLight(x, y, z));
                }
                for (int x = 0; x < 16; x++) assertEquals(src.getBiomeId(x, z), s.getBiomeId(x, z));
            }
        }
    }

    @Test
    void sectionSnapshotIsASource() {
        SectionSource s = new SectionSnapshot();
        assertEquals(0, s.getBlockId(0, 0, 0));
    }
}
