package com.sanjiu.voxelhorizon.integration;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.sanjiu.voxelhorizon.core.SectionSource;

/** 16^3 SectionSource backed by a live 1.7.10 World (local coordinates 0..15). */
public final class WorldSectionSource implements SectionSource {

    private final World world;
    private final ExtendedBlockStorage storage;
    private final int baseX, baseY, baseZ;

    public WorldSectionSource(World world, int baseX, int baseY, int baseZ) {
        if (world == null) throw new IllegalArgumentException("null World");
        this.world = world;
        this.baseX = baseX;
        this.baseY = baseY;
        this.baseZ = baseZ;
        Chunk c = world.getChunkFromChunkCoords(baseX >> 4, baseZ >> 4);
        ExtendedBlockStorage s = null;
        if (c != null && !c.isEmpty()) {
            int sy = baseY >> 4;
            ExtendedBlockStorage[] arr = c.getBlockStorageArray();
            if (sy >= 0 && sy < arr.length) s = arr[sy];
        }
        this.storage = s;
    }

    @Override
    public int getBlockId(int x, int y, int z) {
        if (storage == null) return 0;
        int lx = (baseX + x) & 15, ly = (baseY + y) & 15, lz = (baseZ + z) & 15;
        byte[] lsb = storage.getBlockLSBArray();
        if (lsb == null) return 0;
        int id = lsb[(ly << 8) | (lz << 4) | lx] & 255;
        NibbleArray msb = storage.getBlockMSBArray();
        if (msb != null) id |= msb.get(lx, ly, lz) << 8;
        return id & 0xFFFF;
    }

    @Override
    public int getMetadata(int x, int y, int z) {
        if (storage == null) return 0;
        int lx = (baseX + x) & 15, ly = (baseY + y) & 15, lz = (baseZ + z) & 15;
        NibbleArray meta = storage.getMetadataArray();
        return meta == null ? 0 : meta.get(lx, ly, lz) & 0xF;
    }

    @Override
    public int getBiomeId(int x, int z) {
        return 0; // LOD rendering does not use biome ids
    }

    @Override
    public int getBlockLight(int x, int y, int z) {
        return 0; // LOD shading is face-direction only; lights are not used by the renderer
    }

    @Override
    public int getSkyLight(int x, int y, int z) {
        return 0; // LOD shading is face-direction only; lights are not used by the renderer
    }
}
