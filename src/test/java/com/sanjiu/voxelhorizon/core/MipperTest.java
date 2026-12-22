package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MipperTest {

    private static VoxelizedSection allState(int stateId) {
        VoxelizedSection s = new VoxelizedSection();
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) s.data()[i] = stateId;
        return s;
    }

    @Test
    void allSameStateStaysSame() {
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int i = 0; i < 8; i++) sources[i] = allState(VoxelizedSection.stateId(7, 1));
        VoxelizedSection out = Mipper.downsample(sources);
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) assertEquals(sources[0].data()[i], out.data()[i]);
        assertEquals(4, Mipper.MAX_LEVEL);
    }

    @Test
    void majorityWinsAndTieGoesToSmallest() {
        VoxelizedSection source = new VoxelizedSection();
        int i = 0;
        for (int dy = 0; dy < 2; dy++) {
            for (int dz = 0; dz < 2; dz++) {
                for (int dx = 0; dx < 2; dx++) {
                    source.setStateId(dx, dy, dz, VoxelizedSection.stateId(i++ < 5 ? 5 : 9, 0));
                }
            }
        }
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int j = 0; j < 8; j++) sources[j] = source;
        assertEquals(
            VoxelizedSection.stateId(5, 0),
            Mipper.downsample(sources)
                .getStateId(0, 0, 0));

        i = 0;
        for (int dy = 0; dy < 2; dy++) {
            for (int dz = 0; dz < 2; dz++) {
                for (int dx = 0; dx < 2; dx++) {
                    source.setStateId(dx, dy, dz, VoxelizedSection.stateId(i++ < 4 ? 9 : 5, 0));
                }
            }
        }
        assertEquals(
            VoxelizedSection.stateId(5, 0),
            Mipper.downsample(sources)
                .getStateId(0, 0, 0));
    }

    @Test
    void differentSourceQuadrantsAreIndependent() {
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int i = 0; i < 8; i++) sources[i] = allState(VoxelizedSection.stateId(10 + i, 0));
        VoxelizedSection out = Mipper.downsample(sources);
        assertEquals(VoxelizedSection.stateId(10, 0), out.getStateId(0, 0, 0));
        assertEquals(VoxelizedSection.stateId(11, 0), out.getStateId(16, 0, 0));
        assertEquals(VoxelizedSection.stateId(17, 0), out.getStateId(16, 16, 16));
    }

    @Test
    void lightTakesMaxAndBiomeTakesMajority() {
        VoxelizedSection source = new VoxelizedSection();
        int i = 0;
        for (int dy = 0; dy < 2; dy++) {
            for (int dz = 0; dz < 2; dz++) {
                for (int dx = 0; dx < 2; dx++) {
                    source.data()[VoxelizedSection.index(dx, dy, dz)] = VoxelizedSection.packVoxel(1, 0, 10, i, i * 2);
                    i++;
                }
            }
        }
        VoxelizedSection[] sources = new VoxelizedSection[8];
        for (int j = 0; j < 8; j++) sources[j] = source;
        VoxelizedSection out = Mipper.downsample(sources);
        assertEquals(10, out.getBiomeId(0, 0, 0));
        assertEquals(7, out.getBlockLight(0, 0, 0));
        assertEquals(14, out.getSkyLight(0, 0, 0));
    }
}
