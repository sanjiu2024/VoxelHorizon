package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LodMeshBufferTest {

    @Test
    void packsFourVerticesPerQuad() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(0, 0, 0, VoxelizedSection.stateId(1, 0));
        LodMesh mesh = LodMeshBuilder.build(s);
        LodMeshBuffer b = LodMeshBuffer.pack(mesh, 0, 0, 0);
        assertEquals(24, b.vertexCount);
    }

    @Test
    void appliesBaseOffsetAndFaceOrientation() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(10, 11, 12, VoxelizedSection.stateId(1, 0));
        LodMesh mesh = LodMeshBuilder.build(s);
        LodMeshBuffer b = LodMeshBuffer.pack(mesh, 100, 200, 300);
        // first quad is +X face at local (11,11,12), base offset +100/200/300
        assertEquals(111.0f, b.vertex(0, 0));
        assertEquals(211.0f, b.vertex(0, 1));
        assertEquals(312.0f, b.vertex(0, 2));
    }

    @Test
    void passesMetaAndPacksUv() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(0, 0, 0, VoxelizedSection.stateId(1, 3));
        LodMeshBuffer b = LodMeshBuffer.pack(LodMeshBuilder.build(s), 0, 0, 0, (blockId, meta, face) -> {
            assertEquals(1, blockId);
            assertEquals(3, meta);
            return new float[] { 0.25f, 0.75f, 0.1f, 0.9f };
        });
        assertEquals(0.25f, b.vertex(0, 7));
        assertEquals(0.1f, b.vertex(0, 8));
    }

    @Test
    void usesNeighborSkyLightForShading() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(0, 0, 0, VoxelizedSection.stateId(1, 0));
        s.setSkyLight(1, 0, 0, 15);
        LodMeshBuffer b = LodMeshBuffer.pack(LodMeshBuilder.build(s), 0, 0, 0);
        // first quad is +X; face shade 0.7, sky light 15 => 0.7
        assertEquals(0.7f, b.vertex(0, 3), 0.001f);
    }

    @Test
    void appliesScaleToLocalCoordinates() {
        VoxelizedSection s = new VoxelizedSection();
        s.setStateId(10, 11, 12, VoxelizedSection.stateId(1, 0));
        LodMeshBuffer b = LodMeshBuffer.pack(LodMeshBuilder.build(s), 100, 200, 300, 2, null);
        assertEquals(122.0f, b.vertex(0, 0));
        assertEquals(222.0f, b.vertex(0, 1));
        assertEquals(324.0f, b.vertex(0, 2));
    }

    @Test
    void fullSectionPacksExpectedVertexCount() {
        VoxelizedSection s = new VoxelizedSection();
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) s.data()[i] = VoxelizedSection.stateId(1, 0);
        LodMeshBuffer b = LodMeshBuffer.pack(LodMeshBuilder.build(s), 0, 0, 0);
        assertEquals(6 * 32 * 32 * 4, b.vertexCount);
        assertThrows(IndexOutOfBoundsException.class, () -> b.vertex(b.vertexCount, 0));
    }
}
