package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VoxelizedSectionTest {

    @Test
    void packUnpackRoundTrip() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(3, 4, 5, VoxelizedSection.stateId(0x1234, 0xA));
        s.setBiomeId(3, 4, 5, 0xABC);
        s.setBlockLight(3, 4, 5, 0xC);
        s.setSkyLight(3, 4, 5, 0x9);

        assertEquals(0x1234, s.getBlockId(3, 4, 5));
        assertEquals(0xA, s.getMeta(3, 4, 5));
        assertEquals(0xABC, s.getBiomeId(3, 4, 5));
        assertEquals(0xC, s.getBlockLight(3, 4, 5));
        assertEquals(0x9, s.getSkyLight(3, 4, 5));
    }

    @Test
    void packVoxelMaxValues() {
        long v = VoxelizedSection.packVoxel(0xFFFF, 0xF, 0xFFF, 0xF, 0xF);
        VoxelizedSection s = new VoxelizedSection();
        s.set(0, 0, 0, v);
        assertEquals(0xFFFF, s.getBlockId(0, 0, 0));
        assertEquals(0xF, s.getMeta(0, 0, 0));
        assertEquals(0xFFF, s.getBiomeId(0, 0, 0));
        assertEquals(0xF, s.getBlockLight(0, 0, 0));
        assertEquals(0xF, s.getSkyLight(0, 0, 0));
    }

    @Test
    void outOfBoundsThrows() {
        VoxelizedSection s = new VoxelizedSection();
        assertThrows(IndexOutOfBoundsException.class, () -> s.get(32, 0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> s.get(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> VoxelizedSection.stateId(0x10000, 0));
        assertThrows(IllegalArgumentException.class, () -> s.setBiomeId(0, 0, 0, 4096));
    }

    @Test
    void nonAirCountCountsOnlyNonZeroState() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(0, 0, 0, VoxelizedSection.stateId(1, 0));
        s.setStateId(31, 31, 31, VoxelizedSection.stateId(2, 0));
        assertEquals(2, s.nonAirCount());
        s.setStateId(0, 0, 0, 0);
        assertEquals(1, s.nonAirCount());
    }
}
