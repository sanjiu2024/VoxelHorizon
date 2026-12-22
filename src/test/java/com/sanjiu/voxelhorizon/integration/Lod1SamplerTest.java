package com.sanjiu.voxelhorizon.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.sanjiu.voxelhorizon.core.LodSection;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;

class Lod1SamplerTest {

    @Test
    void buildsScaledLod1FromEightSources() {
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int i = 0; i < 8; i++) {
            sources[i] = new VoxelizedSection();
            sources[i].setStateId(0, 0, 0, VoxelizedSection.stateId(1, 0));
        }
        LodSection section = Lod1Sampler.buildFromSources(sources, 64, 64, 64);
        assertEquals(2, section.scale);
        assertEquals(64, section.baseX);
        assertTrue(section.mesh.count > 0);
    }
}
