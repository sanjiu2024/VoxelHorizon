package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LodMeshBuilderTest {

    private static VoxelizedSection solidAll() {
        VoxelizedSection s = new VoxelizedSection();
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) s.data()[i] = VoxelizedSection.stateId(1, 0);
        return s;
    }

    @Test
    void emptySectionHasNoQuads() {
        assertEquals(0, LodMeshBuilder.build(new VoxelizedSection()).count);
    }

    @Test
    void singleBlockHasSixFaces() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(10, 11, 12, VoxelizedSection.stateId(7, 0));
        LodMesh mesh = LodMeshBuilder.build(s);
        assertEquals(6, mesh.count);
        assertEquals(10L | (11L << 5) | (12L << 10) | (7L << 18), mesh.quad(0));
    }

    @Test
    void twoAdjacentBlocksShareCulledFace() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(5, 5, 5, VoxelizedSection.stateId(1, 0));
        s.setStateId(6, 5, 5, VoxelizedSection.stateId(1, 0));
        assertEquals(10, LodMeshBuilder.build(s).count);
    }

    @Test
    void fullSectionOnlyHasOuterFaces() {
        LodMesh mesh = LodMeshBuilder.build(solidAll());
        assertEquals(6 * 32 * 32, mesh.count);
        assertThrows(IndexOutOfBoundsException.class, () -> mesh.quad(mesh.count));
    }
}
