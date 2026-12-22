package com.sanjiu.voxelhorizon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMesh;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Debug-only renderer: draws the sampled 32^3 LOD faces with per-block colors. */
public final class ClientLodDebugRenderer {

    private static final float ALPHA = 0.55f;
    private boolean logged;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        LodMesh mesh = ClientWorldProbe.getSampledMesh();
        if (mesh == null || mesh.count == 0) return;
        if (!logged) {
            logged = true;
            VoxelHorizon.LOG.info("VoxelHorizon debug renderer: drawing {} quads", mesh.count);
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;

        double camX = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * event.partialTicks;
        double camY = mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * event.partialTicks;
        double camZ = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * event.partialTicks;
        int bx = ClientWorldProbe.getBaseX();
        int by = ClientWorldProbe.getBaseY();
        int bz = ClientWorldProbe.getBaseZ();

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);

        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int i = 0; i < mesh.count; i++) {
            long q = mesh.quad(i);
            int x = (int) (q & 31);
            int y = (int) ((q >> 5) & 31);
            int z = (int) ((q >> 10) & 31);
            int face = (int) ((q >> 15) & 7);
            int block = (int) ((q >> 18) & 0xFFFF);
            float[] c = colorFor(block);
            tess.setColorRGBA_F(c[0], c[1], c[2], ALPHA);
            double wx = bx + x - camX;
            double wy = by + y - camY;
            double wz = bz + z - camZ;
            switch (face) {
                case 0:
                    tess.addVertex(wx + 1, wy, wz);
                    tess.addVertex(wx + 1, wy, wz + 1);
                    tess.addVertex(wx + 1, wy + 1, wz + 1);
                    tess.addVertex(wx + 1, wy + 1, wz);
                    break;
                case 1:
                    tess.addVertex(wx, wy, wz);
                    tess.addVertex(wx, wy + 1, wz);
                    tess.addVertex(wx, wy + 1, wz + 1);
                    tess.addVertex(wx, wy, wz + 1);
                    break;
                case 2:
                    tess.addVertex(wx, wy + 1, wz);
                    tess.addVertex(wx, wy + 1, wz + 1);
                    tess.addVertex(wx + 1, wy + 1, wz + 1);
                    tess.addVertex(wx + 1, wy + 1, wz);
                    break;
                case 3:
                    tess.addVertex(wx, wy, wz);
                    tess.addVertex(wx + 1, wy, wz);
                    tess.addVertex(wx + 1, wy, wz + 1);
                    tess.addVertex(wx, wy, wz + 1);
                    break;
                case 4:
                    tess.addVertex(wx, wy, wz + 1);
                    tess.addVertex(wx + 1, wy, wz + 1);
                    tess.addVertex(wx + 1, wy + 1, wz + 1);
                    tess.addVertex(wx, wy + 1, wz + 1);
                    break;
                case 5:
                    tess.addVertex(wx, wy, wz);
                    tess.addVertex(wx, wy + 1, wz);
                    tess.addVertex(wx + 1, wy + 1, wz);
                    tess.addVertex(wx + 1, wy, wz);
                    break;
                default:
                    break;
            }
        }
        tess.draw();

        GL11.glDepthMask(true);
        GL11.glPopAttrib();
    }

    private static float[] colorFor(int blockId) {
        int h = blockId * 0x9E3779B9;
        float r = 0.35f + ((h >>> 24) & 0xFF) / 255f * 0.65f;
        float g = 0.35f + ((h >>> 16) & 0xFF) / 255f * 0.65f;
        float b = 0.35f + ((h >>> 8) & 0xFF) / 255f * 0.65f;
        return new float[] { r, g, b };
    }
}
