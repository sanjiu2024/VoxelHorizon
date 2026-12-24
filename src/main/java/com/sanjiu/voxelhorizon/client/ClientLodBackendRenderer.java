package com.sanjiu.voxelhorizon.client;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizons.angelica.glsm.GLSMMatrices;
import com.gtnewhorizons.angelica.glsm.backend.BackendManager;
import com.gtnewhorizons.angelica.glsm.backend.RenderBackend;
import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMeshBuffer;
import com.sanjiu.voxelhorizon.core.LodSection;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** LOD renderer routed through Angelica's RenderBackend (OpenGL or SDL GPU). */
public final class ClientLodBackendRenderer {

    private static final int FLOATS_PER_VERTEX = 9;
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;
    private static final int ATTRIB_POS = 0;
    private static final int ATTRIB_COLOR = 1;
    private static final int ATTRIB_UV = 2;
    private static final double MIN_LOD1_SKIP_RADIUS = 64.0;

    private final MinecraftTextureLookup lookup = new MinecraftTextureLookup();
    private final boolean disabled = new File("voxelhorizon-nolod").isFile();

    private int program;
    private final List<Batch> batches = new ArrayList<Batch>();
    private int vertexCount;
    private int textureId;
    private int uMVP = -1;
    private int uTex = -1;
    private boolean shaderFailed;
    private boolean backendLogged;
    private boolean gpuComputeProbed;
    private boolean lod1Mode;
    private List<LodSection> uploadedSource;

    private long fpsWindowStart;
    private int fpsFrames;
    private long lastDrawNanos;
    private long lastCullLogNanos;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (disabled) return;
        RenderBackend backend = BackendManager.RENDER_BACKEND;
        if (backend == null || !backend.isAvailable()) return;
        if (!backendLogged) {
            backendLogged = true;
            VoxelHorizon.LOG.info(
                "VoxelHorizon lod backend renderer: backend={} sdlGpu={} minGlsl={}",
                backend.getName(),
                backend.isSDLGPU(),
                backend.getMinGLSLVersion());
        }
        if (!gpuComputeProbed) {
            gpuComputeProbed = true;
            GpuComputeProbe.run(backend);
        }

        List<LodSection> sections = ClientWorldProbe.getRenderSections();
        if (sections == null || sections.isEmpty()) {
            if (uploadedSource != null) clearUpload();
            return;
        }
        if (sections != uploadedSource) {
            upload(backend, sections);
            uploadedSource = sections;
        }
        if (program == 0 || batches.isEmpty() || vertexCount == 0) return;

        long drawStart = System.nanoTime();
        draw(backend);
        lastDrawNanos = System.nanoTime() - drawStart;
        fpsFrames++;
        long now = System.nanoTime();
        if (fpsWindowStart == 0) fpsWindowStart = now;
        if (now - fpsWindowStart >= 1_000_000_000L) {
            double seconds = (now - fpsWindowStart) / 1_000_000_000.0;
            VoxelHorizon.LOG.info(
                "VoxelHorizon lod backend renderer: fps={} sections={} vertices={} drawMs={}",
                String.format("%.1f", fpsFrames / seconds),
                uploadedSource == null ? 0 : uploadedSource.size(),
                vertexCount,
                String.format("%.3f", lastDrawNanos / 1_000_000.0));
            fpsFrames = 0;
            fpsWindowStart = now;
        }
    }

    private void upload(RenderBackend backend, List<LodSection> sections) {
        if (!ensureProgram(backend)) return;
        clearUpload();
        lod1Mode = false;
        int totalQuads = 0;
        double camX = RenderManager.renderPosX;
        double camZ = RenderManager.renderPosZ;
        double vanillaBlocks = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16.0;
        double skipRadius = (ClientWorldProbe.isLod4096Active() || ClientWorldProbe.isLod1024Active())
            ? Math.max(MIN_LOD1_SKIP_RADIUS, vanillaBlocks - 16.0)
            : MIN_LOD1_SKIP_RADIUS;
        double vanillaFarBlocks = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 32.0;
        for (LodSection section : sections) {
            double cx = section.baseX + 16.0 * section.scale;
            double cz = section.baseZ + 16.0 * section.scale;
            double dx = cx - camX;
            double dz = cz - camZ;
            if (section.scale > 1) {
                lod1Mode = true;
                if (dx * dx + dz * dz < skipRadius * skipRadius) continue;
            }
            boolean far = dx * dx + dz * dz > vanillaFarBlocks * vanillaFarBlocks;
            int quads;
            float[] src;
            GpuLodMesher.Mesh gm = section.coarse == null ? null
                : GpuLodMesher.mesh(backend, section.coarse, section.baseX, section.baseY, section.baseZ, section.scale, section.boundarySolid);
            if (gm != null && gm.quads > 0) {
                quads = gm.quads;
                src = gm.vertices;
            } else {
                LodMeshBuffer buffer = LodMeshBuffer
                    .pack(section.mesh, section.baseX, section.baseY, section.baseZ, section.scale, lookup);
                quads = section.mesh.count;
                src = buffer.vertices;
            }
            if (quads <= 0) continue;
            int quadVertices = quads * 6;
            int indexCount = 0;
            FloatBuffer vertices = ByteBuffer.allocateDirect(quadVertices * FLOATS_PER_VERTEX * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
            for (int q = 0; q < quads; q++) {
                int b = q * 4 * FLOATS_PER_VERTEX;
                vertices.put(src, b, FLOATS_PER_VERTEX);
                vertices.put(src, b + 9, FLOATS_PER_VERTEX);
                vertices.put(src, b + 18, FLOATS_PER_VERTEX);
                vertices.put(src, b, FLOATS_PER_VERTEX);
                vertices.put(src, b + 18, FLOATS_PER_VERTEX);
                vertices.put(src, b + 27, FLOATS_PER_VERTEX);
            }
            vertices.flip();

            int vao = backend.genVertexArrays();
            int vbo = backend.genBuffers();
            backend.bindVertexArray(vao);
            backend.bindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            backend.bufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
            backend.enableVertexAttribArray(ATTRIB_POS);
            backend.vertexAttribPointer(ATTRIB_POS, 3, GL11.GL_FLOAT, false, STRIDE_BYTES, 0L);
            backend.enableVertexAttribArray(ATTRIB_COLOR);
            backend.vertexAttribPointer(ATTRIB_COLOR, 4, GL11.GL_FLOAT, false, STRIDE_BYTES, 12L);
            backend.enableVertexAttribArray(ATTRIB_UV);
            backend.vertexAttribPointer(ATTRIB_UV, 2, GL11.GL_FLOAT, false, STRIDE_BYTES, 28L);
            backend.bindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            backend.bindVertexArray(0);
            float centerX = (float) (section.baseX + 16.0 * section.scale);
            float centerY = (float) (section.baseY + 16.0 * section.scale);
            float centerZ = (float) (section.baseZ + 16.0 * section.scale);
            float radius = (float) (16.0 * section.scale * 1.7320508);
            batches.add(new Batch(vao, vbo, quadVertices, indexCount, far, centerX, centerY, centerZ, radius));
            totalQuads += quads;
            vertexCount += quadVertices;
        }
        VoxelHorizon.LOG.info(
            "VoxelHorizon lod backend renderer: uploading {} sections ({} quads, {} vertices, {} batches, {} far)",
            sections.size(),
            totalQuads,
            vertexCount,
            batches.size(),
            batches.stream().filter(b -> b.far).count());
    }

    private boolean ensureProgram(RenderBackend backend) {
        if (program != 0) return true;
        if (shaderFailed) return false;
        String version = backend.getMinGLSLVersion() >= 460 ? "#version 460 core\n" : "#version 330 core\n";
        String vertexSource = version + "in vec3 aPos;\n"
            + "in vec4 aColor;\n"
            + "in vec2 aUV;\n"
            + "uniform mat4 uMVP;\n"
            + "out vec4 vColor;\n"
            + "out vec2 vUV;\n"
            + "void main() {\n"
            + "  vColor = aColor;\n"
            + "  vUV = aUV;\n"
            + "  gl_Position = uMVP * vec4(aPos, 1.0);\n"
            + "}\n";
        String fragmentSource = version + "in vec4 vColor;\n"
            + "in vec2 vUV;\n"
            + "uniform sampler2D uTex;\n"
            + "out vec4 fragColor;\n"
            + "void main() {\n"
            + "  fragColor = texture(uTex, vUV) * vColor;\n"
            + "}\n";
        int vs = backend.createShader(GL20.GL_VERTEX_SHADER);
        backend.shaderSource(vs, vertexSource);
        backend.compileShader(vs);
        if (backend.getShaderi(vs, GL20.GL_COMPILE_STATUS) == 0) {
            shaderFailed = true;
            VoxelHorizon.LOG.error(
                "VoxelHorizon lod backend renderer: vertex shader failed: {}",
                backend.getShaderInfoLog(vs, 4096));
            backend.deleteShader(vs);
            return false;
        }
        int fs = backend.createShader(GL20.GL_FRAGMENT_SHADER);
        backend.shaderSource(fs, fragmentSource);
        backend.compileShader(fs);
        if (backend.getShaderi(fs, GL20.GL_COMPILE_STATUS) == 0) {
            shaderFailed = true;
            VoxelHorizon.LOG.error(
                "VoxelHorizon lod backend renderer: fragment shader failed: {}",
                backend.getShaderInfoLog(fs, 4096));
            backend.deleteShader(vs);
            backend.deleteShader(fs);
            return false;
        }
        program = backend.createProgram();
        backend.attachShader(program, vs);
        backend.attachShader(program, fs);
        backend.bindAttribLocation(program, ATTRIB_POS, "aPos");
        backend.bindAttribLocation(program, ATTRIB_COLOR, "aColor");
        backend.bindAttribLocation(program, ATTRIB_UV, "aUV");
        backend.linkProgram(program);
        backend.deleteShader(vs);
        backend.deleteShader(fs);
        if (backend.getProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            shaderFailed = true;
            VoxelHorizon.LOG
                .error("VoxelHorizon lod backend renderer: link failed: {}", backend.getProgramInfoLog(program, 4096));
            backend.deleteProgram(program);
            program = 0;
            return false;
        }
        uMVP = backend.getUniformLocation(program, "uMVP");
        uTex = backend.getUniformLocation(program, "uTex");
        VoxelHorizon.LOG
            .info("VoxelHorizon lod backend renderer: shader ready program={} uMVP={} uTex={}", program, uMVP, uTex);
        return true;
    }

    private void draw(RenderBackend backend) {
        TextureMap textureMap = Minecraft.getMinecraft()
            .getTextureMapBlocks();
        if (textureMap != null) {
            int id = textureMap.getGlTextureId();
            if (id != 0) textureId = id;
        }
        if (textureId == 0) {
            VoxelHorizon.LOG.error("VoxelHorizon lod backend renderer: missing block texture id");
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        float fov = mc.gameSettings.fovSetting;
        float aspect = (float) mc.displayWidth / (float) mc.displayHeight;
        Matrix4f projection = new Matrix4f().perspective((float) Math.toRadians(fov), aspect, 0.05F, 2048.0F);
        Matrix4f mvp = projection.mul(GLSMMatrices.getModelViewMatrix());
        mvp.translate(
            (float) -RenderManager.renderPosX,
            (float) -RenderManager.renderPosY,
            (float) -RenderManager.renderPosZ);
        float[] matrix = new float[16];
        mvp.get(matrix);
        int[] visible = null;
        if (new File("voxelhorizon-gpucull").isFile()) {
            int n = batches.size();
            float[] sec = new float[n * 4];
            for (int i = 0; i < n; i++) {
                Batch b = batches.get(i);
                sec[i * 4] = b.centerX; sec[i * 4 + 1] = b.centerY; sec[i * 4 + 2] = b.centerZ; sec[i * 4 + 3] = b.radius;
            }
            visible = GpuFrustumCuller.test(backend, matrix, sec, n);
            if (visible != null) {
                int vc = 0; for (int v : visible) vc += v;
                long now = System.nanoTime();
                if (now - lastCullLogNanos > 1_000_000_000L) {
                    lastCullLogNanos = now;
                    VoxelHorizon.LOG.info("VoxelHorizon gpu frustum culler: visible {}/{}", vc, n);
                }
            }
        }
        FloatBuffer matrixBuffer = ByteBuffer.allocateDirect(64)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer();
        matrixBuffer.put(matrix)
            .flip();

        backend.useProgram(program);
        backend.uniformMatrix4(uMVP, false, matrixBuffer);
        backend.uniform1i(uTex, 0);
        backend.activeTexture(GL13.GL_TEXTURE0);
        backend.bindTexture(GL11.GL_TEXTURE_2D, textureId);
        if (new File("voxelhorizon-lodoverlay").isFile()) {
            backend.disable(GL11.GL_DEPTH_TEST);
        } else {
            backend.enable(GL11.GL_DEPTH_TEST);
            backend.depthFunc(GL11.GL_LEQUAL);
        }
        backend.depthMask(false);
        backend.enable(GL11.GL_BLEND);
        backend.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        backend.disable(GL11.GL_CULL_FACE);
        backend.disable(GL11.GL_DEPTH_TEST);
        for (int bi = 0; bi < batches.size(); bi++) {
            Batch batch = batches.get(bi);
            if (!batch.far) continue;
            if (visible != null && visible[bi] == 0) continue;
            backend.bindVertexArray(batch.vao);
            backend.drawArrays(GL11.GL_TRIANGLES, 0, batch.vertexCount);
        }
        backend.enable(GL11.GL_DEPTH_TEST);
        backend.depthFunc(GL11.GL_LEQUAL);
        for (int bi = 0; bi < batches.size(); bi++) {
            Batch batch = batches.get(bi);
            if (batch.far) continue;
            if (visible != null && visible[bi] == 0) continue;
            backend.bindVertexArray(batch.vao);
            backend.drawArrays(GL11.GL_TRIANGLES, 0, batch.vertexCount);
        }
        backend.bindVertexArray(0);
        backend.disable(GL11.GL_POLYGON_OFFSET_FILL);
        backend.disable(GL11.GL_BLEND);
        backend.enable(GL11.GL_CULL_FACE);
        backend.bindTexture(GL11.GL_TEXTURE_2D, 0);
        backend.useProgram(0);
    }

    private void clearUpload() {
        RenderBackend backend = BackendManager.RENDER_BACKEND;
        if (backend != null) {
            for (Batch batch : batches) {
                backend.deleteBuffers(batch.vbo);
                backend.deleteVertexArrays(batch.vao);
            }
        }
        batches.clear();
        vertexCount = 0;
        uploadedSource = null;
    }

    private static final class Batch {

        final int vao;
        final int vbo;
        final int vertexCount;
        final boolean far;
        final int indexCount;
        final float centerX, centerY, centerZ, radius;

        Batch(int vao, int vbo, int vertexCount, int indexCount, boolean far, float centerX, float centerY, float centerZ, float radius) {
            this.vao = vao;
            this.vbo = vbo;
            this.vertexCount = vertexCount;
            this.indexCount = indexCount;
            this.far = far;
            this.centerX = centerX;
            this.centerY = centerY;
            this.centerZ = centerZ;
            this.radius = radius;
        }
    }
}
