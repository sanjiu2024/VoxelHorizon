package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WorldEngineTest {

    private static VoxelizedSection allState(int stateId) {
        VoxelizedSection s = new VoxelizedSection();
        for (int i = 0; i < VoxelizedSection.VOLUME; i++) s.data()[i] = stateId;
        return s;
    }

    private static void insertEight(WorldEngine e, int ox, int oy, int oz) {
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = sx | (sy << 1) | (sz << 2);
                    e.insertLevel0(ox + sx, oy + sy, oz + sz, allState(VoxelizedSection.stateId(10 + idx, 0)));
                }
            }
        }
    }

    @Test
    void oneMissingChildDoesNotBuildParent() {
        WorldEngine e = new WorldEngine();
        e.insertLevel0(0, 0, 0, allState(VoxelizedSection.stateId(1, 0)));
        assertNull(e.get(1, 0, 0, 0));
        assertNull(e.get(2, 0, 0, 0));
    }

    @Test
    void eightLevel0BuildsLevel1WithMipperResult() {
        WorldEngine e = new WorldEngine();
        insertEight(e, 0, 0, 0);
        VoxelizedSection p = e.get(1, 0, 0, 0);
        assertNotNull(p);
        assertEquals(VoxelizedSection.stateId(10, 0), p.getStateId(0, 0, 0));
        assertEquals(VoxelizedSection.stateId(11, 0), p.getStateId(16, 0, 0));
        assertEquals(VoxelizedSection.stateId(17, 0), p.getStateId(16, 16, 16));
    }

    @Test
    void insertOrderDoesNotMatter() {
        WorldEngine e = new WorldEngine();
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = 7 - (sx | (sy << 1) | (sz << 2));
                    e.insertLevel0(sx, sy, sz, allState(VoxelizedSection.stateId(10 + idx, 0)));
                }
            }
        }
        assertEquals(
            VoxelizedSection.stateId(17, 0),
            e.get(1, 0, 0, 0)
                .getStateId(0, 0, 0));
    }

    @Test
    void sixtyFourLevel0BuildsLevel2() {
        WorldEngine e = new WorldEngine();
        VoxelizedSection s = allState(VoxelizedSection.stateId(7, 0));
        for (int y = 0; y < 4; y++) {
            for (int z = 0; z < 4; z++) {
                for (int x = 0; x < 4; x++) e.insertLevel0(x, y, z, s);
            }
        }
        assertNotNull(e.get(2, 0, 0, 0));
        assertEquals(
            VoxelizedSection.stateId(7, 0),
            e.get(2, 0, 0, 0)
                .getStateId(0, 0, 0));
        assertEquals(64 + 8 + 1, e.sectionCount());
    }

    @Test
    void negativeCoordsWork() {
        WorldEngine e = new WorldEngine();
        insertEight(e, -2, -2, -2);
        assertNotNull(e.get(1, -1, -1, -1));
    }

    @Test
    void keyEqualityAndLevelRange() {
        assertEquals(WorldEngine.key(1, -5, 2, 9), WorldEngine.key(1, -5, 2, 9));
        assertThrows(IllegalArgumentException.class, () -> WorldEngine.key(5, 0, 0, 0));
    }
}
