package com.sanjiu.voxelhorizon.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SectionCodecTest {

    private static VoxelizedSection sample() {
        VoxelizedSection s = new VoxelizedSection();
        for (int y = 0; y < 32; y++) {
            for (int z = 0; z < 32; z++) {
                for (int x = 0; x < 32; x++) {
                    int state = ((x + y + z) & 7);
                    s.set(
                        x,
                        y,
                        z,
                        VoxelizedSection.packVoxel(1 + state, state & 3, 10 + (state * 3), x & 0xF, y & 0xF));
                }
            }
        }
        return s;
    }

    @Test
    void zstdRoundTrip() {
        VoxelizedSection s = sample();
        byte[] encoded = SectionCodec.encode(s);
        assertTrue(encoded.length < SectionCodec.RAW_BYTES, "expected compression, got " + encoded.length);
        VoxelizedSection decoded = SectionCodec.decode(encoded);
        assertArrayEquals(s.data(), decoded.data());
    }
}
