package com.sanjiu.voxelhorizon.client;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMesh;
import com.sanjiu.voxelhorizon.core.LodMeshBuffer;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Uploads the sampled LOD mesh to a GL ARRAY_BUFFER and draws it. */
public final class ClientLodGlRenderer {

    private int vbo;
    private LodMesh uploadedMesh;
    private int vertexCount;
    private boolean logged;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        LodMesh mesh = ClientWorldProbe.getSampledMesh();
        if (mesh == null || mesh.count == 0) return;

        if (mesh != uploadedMesh) {
            LodMeshBuffer packed = LodMeshBuffer
                .pack(mesh, ClientWorldProbe.getBaseX(), ClientWorldProbe.getBaseY(), ClientWorldProbe.getBaseZ());
            if (vbo == 0) vbo = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, packed.asFloatBuffer(), GL15.GL_STATIC_DRAW);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            uploadedMesh = mesh;
            vertexCount = packed.vertexCount;
            if (!logged) {
                logged = true;
                VoxelHorizon.LOG
                    .info("VoxelHorizon lod gl renderer: uploading {} quads ({} vertices)", mesh.count, vertexCount);
            }
        }

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
        GL11.glVertexPointer(3, GL11.GL_FLOAT, 28, 0L);
        GL11.glColorPointer(4, GL11.GL_FLOAT, 28, 12L);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, vertexCount);
        GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

        GL11.glDepthMask(true);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
