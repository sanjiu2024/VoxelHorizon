package com.sanjiu.voxelhorizon.client;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL43;

import com.gtnewhorizons.angelica.glsm.backend.RenderBackend;
import com.sanjiu.voxelhorizon.VoxelHorizon;

/** Runs a tiny compute shader on Angelica's RenderBackend to prove the GPU compute path. */
public final class GpuComputeProbe {

    private GpuComputeProbe() {}

    public static boolean run(RenderBackend backend) {
        int shader = 0;
        int program = 0;
        int buffer = 0;
        try {
            String src = "#version 430 core\n"
                + "layout(local_size_x=1) in;\n"
                + "layout(std430, binding=0) buffer B { uint v; } b;\n"
                + "void main() { b.v = b.v + 1u; }\n";
            shader = backend.createShader(GL43.GL_COMPUTE_SHADER);
            backend.shaderSource(shader, src);
            backend.compileShader(shader);
            if (backend.getShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
                VoxelHorizon.LOG.warn("VoxelHorizon gpu compute probe: compile failed: {}", backend.getShaderInfoLog(shader));
                return false;
            }
            program = backend.createProgram();
            backend.attachShader(program, shader);
            backend.linkProgram(program);
            if (backend.getProgrami(program, GL20.GL_LINK_STATUS) == 0) {
                VoxelHorizon.LOG.warn("VoxelHorizon gpu compute probe: link failed: {}", backend.getProgramInfoLog(program));
                return false;
            }
            IntBuffer data = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
            data.put(0).flip();
            buffer = backend.genBuffers();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, buffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, data, GL15.GL_DYNAMIC_DRAW);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 0, buffer);
            backend.useProgram(program);
            backend.dispatchCompute(1, 1, 1);
            backend.finish();
            IntBuffer out = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
            backend.getBufferSubData(GL43.GL_SHADER_STORAGE_BUFFER, 0, out);
            final int value = out.get(0);
            backend.useProgram(0);
            VoxelHorizon.LOG.info("VoxelHorizon gpu compute probe: PASS value={} (expected 1)", value);
            return value == 1;
        } catch (Throwable t) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu compute probe: FAIL {}", t.toString());
            return false;
        } finally {
            try {
                if (program != 0) backend.deleteProgram(program);
                if (shader != 0) backend.deleteShader(shader);
                if (buffer != 0) backend.deleteBuffers(buffer);
            } catch (Throwable ignored) {}
        }
    }
}
