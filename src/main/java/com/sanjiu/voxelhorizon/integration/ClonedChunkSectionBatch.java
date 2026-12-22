package com.sanjiu.voxelhorizon.integration;

import java.util.ArrayList;
import java.util.List;

import com.gtnewhorizons.angelica.rendering.celeritas.world.cloned.ClonedChunkSection;
import com.gtnewhorizons.angelica.rendering.celeritas.world.cloned.ClonedChunkSectionCache;
import com.sanjiu.voxelhorizon.core.LodSectionBuilder;
import com.sanjiu.voxelhorizon.core.SectionSource;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;

/** Acquires the 8 ClonedChunkSection tiles of a 32^3 section and releases them on close(). */
public final class ClonedChunkSectionBatch implements AutoCloseable {

    private final ClonedChunkSectionCache cache;
    private final int px, py, pz;
    private final List<ClonedChunkSection> acquired = new ArrayList<>();
    private boolean closed;

    public ClonedChunkSectionBatch(ClonedChunkSectionCache cache, int px, int py, int pz) {
        if (cache == null) throw new IllegalArgumentException("null ClonedChunkSectionCache");
        this.cache = cache;
        this.px = px;
        this.py = py;
        this.pz = pz;
    }

    public VoxelizedSection buildSection() {
        if (closed) throw new IllegalStateException("batch already closed");
        SectionSource[] sources = new SectionSource[8];
        for (int sy = 0; sy < 2; sy++) {
            for (int sz = 0; sz < 2; sz++) {
                for (int sx = 0; sx < 2; sx++) {
                    int idx = sx | (sy << 1) | (sz << 2);
                    ClonedChunkSection section = cache.acquire((px << 1) | sx, (py << 1) | sy, (pz << 1) | sz);
                    if (section == null) {
                        throw new IllegalStateException(
                            "missing ClonedChunkSection at " + (px * 2 + sx)
                                + ","
                                + (py * 2 + sy)
                                + ","
                                + (pz * 2 + sz));
                    }
                    acquired.add(section);
                    sources[idx] = new ClonedChunkSectionSource(section);
                }
            }
        }
        return LodSectionBuilder.fromSections(sources);
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        if (!acquired.isEmpty()) {
            cache.release(acquired.toArray(new ClonedChunkSection[0]));
            acquired.clear();
        }
    }
}
