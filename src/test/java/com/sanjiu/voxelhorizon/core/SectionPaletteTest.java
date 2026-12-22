package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SectionPaletteTest {

    private static VoxelizedSection sample() {
        VoxelizedSection s = new VoxelizedSection();
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) {
            s.data()[i] = VoxelizedSection.packVoxel(1 + (i & 3), (i >> 2) & 3, 10 + (i % 7), i & 0xF, (i >> 4) & 0xF);
        }
        return s;
    }

    @Test
    void roundTripAndCounts() {
        VoxelizedSection s = sample();
        SectionPalette.Encoded e = SectionPalette.encode(s);
        assertEquals(s.data().length, e.indices.length);
        assertEquals(e.palette.length, SectionPalette.distinctCount(s));
        VoxelizedSection back = SectionPalette.decode(e);
        assertArrayEquals(s.data(), back.data());
    }

    @Test
    void singleValuePaletteIsOne() {
        VoxelizedSection s = new VoxelizedSection();
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) s.data()[i] = 42L;
        SectionPalette.Encoded e = SectionPalette.encode(s);
        assertEquals(1, e.palette.length);
        assertEquals(42L, e.palette[0]);
        assertEquals(1, SectionPalette.distinctCount(s));
    }
}
