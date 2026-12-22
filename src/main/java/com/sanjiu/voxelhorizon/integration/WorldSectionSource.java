package com.sanjiu.voxelhorizon.integration;

import net.minecraft.block.Block;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.sanjiu.voxelhorizon.core.SectionSource;

/** 16^3 SectionSource backed by a live 1.7.10 World (local coordinates 0..15). */
public final class WorldSectionSource implements SectionSource {

    private final World world;
    private final int baseX, baseY, baseZ;

    public WorldSectionSource(World world, int baseX, int baseY, int baseZ) {
        if (world == null) throw new IllegalArgumentException("null World");
        this.world = world;
        this.baseX = baseX;
        this.baseY = baseY;
        this.baseZ = baseZ;
    }

    @Override
    public int getBlockId(int x, int y, int z) {
        Block block = world.getBlock(baseX + x, baseY + y, baseZ + z);
        return block == null ? 0 : Block.getIdFromBlock(block) & 0xFFFF;
    }

    @Override
    public int getMetadata(int x, int y, int z) {
        return world.getBlockMetadata(baseX + x, baseY + y, baseZ + z) & 0xF;
    }

    @Override
    public int getBiomeId(int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(baseX + x, baseZ + z);
        return biome == null ? 0 : biome.biomeID & 0xFFF;
    }

    @Override
    public int getBlockLight(int x, int y, int z) {
        return world.getSavedLightValue(EnumSkyBlock.Block, baseX + x, baseY + y, baseZ + z) & 0xF;
    }

    @Override
    public int getSkyLight(int x, int y, int z) {
        return world.getSavedLightValue(EnumSkyBlock.Sky, baseX + x, baseY + y, baseZ + z) & 0xF;
    }
}
