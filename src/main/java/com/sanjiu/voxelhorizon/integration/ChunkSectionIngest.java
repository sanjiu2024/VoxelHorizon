package com.sanjiu.voxelhorizon.integration;

import com.gtnewhorizons.angelica.rendering.celeritas.world.cloned.ClonedChunkSectionCache;

import com.sanjiu.voxelhorizon.core.WorldEngine;

/** Connects a 32^3 section coordinate to ClonedChunkSectionBatch and WorldEngine.insertLevel0. */
public final class ChunkSectionIngest {

    private final ClonedChunkSectionCache cache;
    private final WorldEngine engine;

    public ChunkSectionIngest(ClonedChunkSectionCache cache, WorldEngine engine) {
        if (cache == null || engine == null) throw new IllegalArgumentException("null arguments");
        this.cache = cache;
        this.engine = engine;
    }

    public void ingest(int px, int py, int pz) {
        try (ClonedChunkSectionBatch batch = new ClonedChunkSectionBatch(cache, px, py, pz)) {
            engine.insertLevel0(px, py, pz, batch.buildSection());
        }
    }
}
