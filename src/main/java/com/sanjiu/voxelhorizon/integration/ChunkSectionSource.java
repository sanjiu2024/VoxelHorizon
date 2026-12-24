package com.sanjiu.voxelhorizon.integration;

import net.minecraft.block.Block;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.chunk.Chunk;

import com.sanjiu.voxelhorizon.core.SectionSource;

/** 16^3 SectionSource backed by a disk-loaded chunk (local coordinates 0..15). */
public final class ChunkSectionSource implements SectionSource {

    private final Chunk chunk;
    private final int baseX, baseY, baseZ;

    public ChunkSectionSource(Chunk chunk, int baseX, int baseY, int baseZ) {
        if (chunk == null) throw new IllegalArgumentException("null Chunk");
        this.chunk = chunk;
        this.baseX = baseX;
        this.baseY = baseY;
        this.baseZ = baseZ;
    }

    @Override
    public int getBlockId(int x, int y, int z) {
        Block block = chunk.getBlock((baseX + x) & 15, baseY + y, (baseZ + z) & 15);
        return block == null ? 0 : Block.getIdFromBlock(block) & 0xFFFF;
    }

    @Override
    public int getMetadata(int x, int y, int z) {
        return chunk.getBlockMetadata((baseX + x) & 15, baseY + y, (baseZ + z) & 15) & 0xF;
    }

    @Override
    public int getBiomeId(int x, int z) {
        byte[] biomes = chunk.getBiomeArray();
        int index = ((baseZ + z) & 15) << 4 | ((baseX + x) & 15);
        return biomes == null || index < 0 || index >= biomes.length ? 0 : biomes[index] & 0xFFF;
    }

    @Override
    public int getBlockLight(int x, int y, int z) {
        return chunk.getSavedLightValue(EnumSkyBlock.Block, (baseX + x) & 15, baseY + y, (baseZ + z) & 15) & 0xF;
    }

    @Override
    public int getSkyLight(int x, int y, int z) {
        return chunk.getSavedLightValue(EnumSkyBlock.Sky, (baseX + x) & 15, baseY + y, (baseZ + z) & 15) & 0xF;
    }
}
