package com.sanjiu.voxelhorizon.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Section-local 16-bit palette for VoxelizedSection values. */
public final class SectionPalette {

    public static final int MAX_PALETTE_SIZE = 65536;

    public static final class Encoded {

        public final long[] palette;
        public final char[] indices;

        Encoded(long[] palette, char[] indices) {
            this.palette = palette;
            this.indices = indices;
        }
    }

    private SectionPalette() {}

    public static int distinctCount(VoxelizedSection section) {
        return encode(section).palette.length;
    }

    public static Encoded encode(VoxelizedSection section) {
        long[] data = section.data();
        Map<Long, Integer> ids = new HashMap<>();
        List<Long> palette = new ArrayList<>();
        char[] indices = new char[VoxelizedSection.VOLUME];
        for (int i = 0; i < data.length; i++) {
            long v = data[i];
            Integer id = ids.get(v);
            if (id == null) {
                if (palette.size() == MAX_PALETTE_SIZE) {
                    throw new IllegalArgumentException("palette overflow: " + MAX_PALETTE_SIZE);
                }
                id = palette.size();
                ids.put(v, id);
                palette.add(v);
            }
            indices[i] = (char) (int) id;
        }
        long[] pal = new long[palette.size()];
        for (int i = 0; i < pal.length; i++) pal[i] = palette.get(i);
        return new Encoded(pal, indices);
    }

    public static VoxelizedSection decode(Encoded encoded) {
        if (encoded == null || encoded.indices == null || encoded.indices.length != VoxelizedSection.VOLUME) {
            throw new IllegalArgumentException("bad encoded section");
        }
        long[] data = new long[VoxelizedSection.VOLUME];
        for (int i = 0; i < data.length; i++) {
            int id = encoded.indices[i] & 0xFFFF;
            if (id >= encoded.palette.length) throw new IllegalArgumentException("palette index out of range: " + id);
            data[i] = encoded.palette[id];
        }
        return new VoxelizedSection(data);
    }
}
