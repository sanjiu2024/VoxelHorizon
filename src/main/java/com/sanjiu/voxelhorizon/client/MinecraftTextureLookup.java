package com.sanjiu.voxelhorizon.client;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;

import com.sanjiu.voxelhorizon.core.LodTextureLookup;

/** Maps a LOD quad face to the 1.7.10 block icon UV rectangle. */
public final class MinecraftTextureLookup implements LodTextureLookup {

    @Override
    public float[] uv(int blockId, int meta, int face) {
        Block block = Block.getBlockById(blockId);
        IIcon icon = block == null ? null : block.getIcon(sideFor(face), meta);
        if (icon == null) icon = Blocks.stone.getIcon(0, 0);
        return new float[] { icon.getMinU(), icon.getMaxU(), icon.getMinV(), icon.getMaxV() };
    }

    private static int sideFor(int face) {
        switch (face) {
            case 0:
                return 5; // +X east
            case 1:
                return 4; // -X west
            case 2:
                return 1; // +Y up
            case 3:
                return 0; // -Y down
            case 4:
                return 3; // +Z south
            case 5:
                return 2; // -Z north
            default:
                return 0;
        }
    }
}
