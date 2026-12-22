package com.sanjiu.voxelhorizon.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Minimal in-memory LOD section store + 0..4 level propagation skeleton. */
public final class WorldEngine {

    public static final int MAX_LOD_LAYER = 4;

    public static final class SectionKey {

        public final int level;
        public final int x;
        public final int y;
        public final int z;

        private SectionKey(int level, int x, int y, int z) {
            this.level = level;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof SectionKey)) return false;
            SectionKey k = (SectionKey) o;
            return level == k.level && x == k.x && y == k.y && z == k.z;
        }

        @Override
        public int hashCode() {
            return Objects.hash(level, x, y, z);
        }
    }

    private final Map<SectionKey, VoxelizedSection> sections = new HashMap<>();

    public static SectionKey key(int level, int x, int y, int z) {
        if (level < 0 || level > MAX_LOD_LAYER) throw new IllegalArgumentException("bad level: " + level);
        return new SectionKey(level, x, y, z);
    }

    public void put(int level, int x, int y, int z, VoxelizedSection section) {
        if (section == null) throw new IllegalArgumentException("null section");
        sections.put(key(level, x, y, z), section);
    }

    public VoxelizedSection get(int level, int x, int y, int z) {
        return sections.get(key(level, x, y, z));
    }

    public int sectionCount() {
        return sections.size();
    }

    public void clear() {
        sections.clear();
    }

    /** Stores a level-0 section and creates any level-1..4 parents that now have all 8 children. */
    public void insertLevel0(int x, int y, int z, VoxelizedSection section) {
        put(0, x, y, z, section);
        int cx = x, cy = y, cz = z;
        for (int level = 1; level <= MAX_LOD_LAYER; level++) {
            int px = cx >> 1, py = cy >> 1, pz = cz >> 1;
            VoxelizedSection parent = buildParent(level, px, py, pz);
            if (parent == null) return;
            put(level, px, py, pz, parent);
            cx = px;
            cy = py;
            cz = pz;
        }
    }

    private VoxelizedSection buildParent(int level, int px, int py, int pz) {
        VoxelizedSection[] children = new VoxelizedSection[8];
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    VoxelizedSection child = get(level - 1, (px << 1) | sx, (py << 1) | sy, (pz << 1) | sz);
                    if (child == null) return null;
                    children[sx | (sy << 1) | (sz << 2)] = child;
                }
            }
        }
        return Mipper.downsample(children);
    }
}
