package com.sanjiu.voxelhorizon.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMeshBuffer;
import com.sanjiu.voxelhorizon.core.LodSection;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Draws every sampled LOD section with its own VBO. */
public final class ClientLodGlRenderer {

    private static final class UploadedSection {

        final int vbo;
        final int vertexCount;

        UploadedSection(int vbo, int vertexCount) {
            this.vbo = vbo;
            this.vertexCount = vertexCount;
        }
    }

    private final List<UploadedSection> uploaded = new ArrayList<UploadedSection>();
    private final MinecraftTextureLookup lookup = new MinecraftTextureLookup();
    private int textureId;
    private List<LodSection> uploadedSource;
    private boolean logged;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        List<LodSection> sections = ClientWorldProbe.getSampledSections();
        if (sections == null || sections.isEmpty()) return;

        if (sections != uploadedSource) {
            for (UploadedSection old : uploaded) GL15.glDeleteBuffers(old.vbo);
            uploaded.clear();
            int totalQuads = 0;
            int totalVertices = 0;
            for (LodSection section : sections) {
                LodMeshBuffer packed = LodMeshBuffer
                    .pack(section.mesh, section.baseX, section.baseY, section.baseZ, lookup);
                int vbo = GL15.glGenBuffers();
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
                GL15.glBufferData(GL15.GL_ARRAY_BUFFER, packed.asFloatBuffer(), GL15.GL_STATIC_DRAW);
                uploaded.add(new UploadedSection(vbo, packed.vertexCount));
                totalQuads += section.mesh.count;
                totalVertices += packed.vertexCount;
            }
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            uploadedSource = sections;
            if (!logged) {
                logged = true;
                VoxelHorizon.LOG.info(
                    "VoxelHorizon lod gl renderer: uploading {} sections ({} quads, {} vertices)",
                    uploaded.size(),
                    totalQuads,
                    totalVertices);
            }
        }

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
        TextureMap textureMap = Minecraft.getMinecraft()
            .getTextureMapBlocks();
        int blockTexture = textureMap == null ? 0 : textureMap.getGlTextureId();
        if (blockTexture != 0) textureId = blockTexture;
        if (textureId == 0) VoxelHorizon.LOG.error("VoxelHorizon lod gl renderer: missing block texture id");
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1.0F, -1.0F);

        for (UploadedSection section : uploaded) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, section.vbo);
            GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
            GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
            GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
            GL11.glVertexPointer(3, GL11.GL_FLOAT, 36, 0L);
            GL11.glColorPointer(4, GL11.GL_FLOAT, 36, 12L);
            GL11.glTexCoordPointer(2, GL11.GL_FLOAT, 36, 28L);
            GL11.glDrawArrays(GL11.GL_QUADS, 0, section.vertexCount);
            GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
            GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
            GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);

        GL11.glDepthMask(true);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
