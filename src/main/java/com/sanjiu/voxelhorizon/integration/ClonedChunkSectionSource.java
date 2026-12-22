package com.sanjiu.voxelhorizon.integration;

import net.minecraft.block.Block;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.NibbleArray;

import com.gtnewhorizons.angelica.rendering.celeritas.world.cloned.ClonedChunkSection;
import com.sanjiu.voxelhorizon.core.SectionSource;

/** Adapts Angelica's ClonedChunkSection (16^3) to the VoxelHorizon SectionSource interface. */
public final class ClonedChunkSectionSource implements SectionSource {

    private final ClonedChunkSection section;
    private final NibbleArray blockLight;
    private final NibbleArray skyLight;

    public ClonedChunkSectionSource(ClonedChunkSection section) {
        if (section == null) throw new IllegalArgumentException("null ClonedChunkSection");
        this.section = section;
        this.blockLight = section.getLightArray(EnumSkyBlock.Block);
        this.skyLight = section.getLightArray(EnumSkyBlock.Sky);
    }

    @Override
    public int getBlockId(int x, int y, int z) {
        Block block = section.getBlock(x, y, z);
        return block == null ? 0 : Block.getIdFromBlock(block) & 0xFFFF;
    }

    @Override
    public int getMetadata(int x, int y, int z) {
        return section.getBlockMetadata(x, y, z) & 0xF;
    }

    @Override
    public int getBiomeId(int x, int z) {
        BiomeGenBase biome = section.getBiomeForNoiseGen(x, z);
        return biome == null ? 0 : biome.biomeID & 0xFFF;
    }

    @Override
    public int getBlockLight(int x, int y, int z) {
        return blockLight == null ? 0 : blockLight.get(x, y, z) & 0xF;
    }

    @Override
    public int getSkyLight(int x, int y, int z) {
        return skyLight == null ? 0 : skyLight.get(x, y, z) & 0xF;
    }
}
