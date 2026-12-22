package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LodSectionBuilderTest {

    private static SectionSnapshot sample(int index) {
        SectionSnapshot s = new SectionSnapshot();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    s.setBlock(x, y, z, (index + x + y + z) & 0xFFFF, (x + z) & 0xF);
                    s.setBlockLight(x, y, z, (x + y) & 0xF);
                    s.setSkyLight(x, y, z, (y + z) & 0xF);
                }
                for (int x = 0; x < 16; x++) s.setBiomeId(x, z, (index + x + z) & 0xFFF);
            }
        }
        return s;
    }

    @Test
    void matchesDirectConverter() {
        SectionSnapshot[] snapshots = new SectionSnapshot[8];
        for (int i = 0; i < 8; i++) snapshots[i] = sample(i);
        VoxelizedSection expected = SectionConverter.fromSnapshots(snapshots);
        VoxelizedSection actual = LodSectionBuilder.fromSections(snapshots);
        assertArrayEquals(expected.data(), actual.data());
    }

    @Test
    void rejectsWrongLength() {
        assertThrows(IllegalArgumentException.class, () -> LodSectionBuilder.fromSections(new SectionSource[7]));
        assertThrows(IllegalArgumentException.class, () -> LodSectionBuilder.fromSections(null));
    }

    @Test
    void rejectsNullElement() {
        SectionSource[] sources = new SectionSource[8];
        for (int i = 0; i < 8; i++) sources[i] = new SectionSnapshot();
        sources[3] = null;
        assertThrows(IllegalArgumentException.class, () -> LodSectionBuilder.fromSections(sources));
    }
}
