package com.sanjiu.voxelhorizon.client;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL43;

import com.gtnewhorizons.angelica.glsm.backend.RenderBackend;
import com.sanjiu.voxelhorizon.VoxelHorizon;

/** GPU compute frustum culling for section AABBs. */
public final class GpuFrustumCuller {

    private static RenderBackend cachedBackend;
    private static int program;
    private static int planeLoc = -1;
    private static int countLoc = -1;
    private static int inputBuffer;
    private static int outputBuffer;

    private GpuFrustumCuller() {}

    /** sections = [cx,cy,cz,radius] * n; returns 0/1 per section. */
    public static int[] test(RenderBackend backend, float[] mvp, float[] sections, int n) {
        try {
            if (!ensure(backend)) return null;
            float[] planes = planes(mvp);
            FloatBuffer fb = ByteBuffer.allocateDirect(n * 16).order(ByteOrder.nativeOrder()).asFloatBuffer();
            fb.put(sections, 0, n * 4).flip();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, inputBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, fb, GL15.GL_DYNAMIC_DRAW);
            IntBuffer ib = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            ib.put(new int[n]).flip();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, outputBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, ib, GL15.GL_DYNAMIC_DRAW);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 0, inputBuffer);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 1, outputBuffer);
            backend.useProgram(program);
            FloatBuffer pb = ByteBuffer.allocateDirect(6 * 16).order(ByteOrder.nativeOrder()).asFloatBuffer();
            pb.put(planes).flip();
            for (int j = 0; j < 6; j++) {
                pb.position(j * 4);
                backend.uniform4(planeLoc + j, pb);
            }
            backend.uniform1i(countLoc, n);
            backend.dispatchCompute((n + 127) / 128, 1, 1);
            backend.finish();
            IntBuffer out = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            backend.getBufferSubData(GL43.GL_SHADER_STORAGE_BUFFER, 0, out);
            int[] result = new int[n];
            for (int i = 0; i < n; i++) result[i] = out.get(i) != 0 ? 1 : 0;
            backend.useProgram(0);
            return result;
        } catch (Throwable t) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu frustum culler: FAIL {}", t.toString());
            return null;
        }
    }

    private static boolean ensure(RenderBackend backend) {
        if (backend == cachedBackend && program != 0) return true;
        cachedBackend = backend;
        String src = "#version 430 core\n"
            + "layout(local_size_x=128) in;\n"
            + "layout(std430, binding=0) buffer S { vec4 s[]; };\n"
            + "layout(std430, binding=1) buffer V { uint v[]; };\n"
            + "uniform vec4 p[6];\n"
            + "uniform int n;\n"
            + "void main() {\n"
            + "  int i = int(gl_GlobalInvocationID.x);\n"
            + "  if (i >= n) return;\n"
            + "  vec4 c = s[i]; bool vis = true;\n"
            + "  for (int j=0; j<6; j++) if (dot(p[j].xyz, c.xyz) + p[j].w < -c.w) vis = false;\n"
            + "  v[i] = vis ? 1u : 0u;\n"
            + "}\n";
        int shader = backend.createShader(GL43.GL_COMPUTE_SHADER);
        backend.shaderSource(shader, src);
        backend.compileShader(shader);
        if (backend.getShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu frustum culler: compile failed {}", backend.getShaderInfoLog(shader));
            return false;
        }
        program = backend.createProgram();
        backend.attachShader(program, shader);
        backend.linkProgram(program);
        if (backend.getProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu frustum culler: link failed {}", backend.getProgramInfoLog(program));
            return false;
        }
        planeLoc = backend.getUniformLocation(program, "p");
        countLoc = backend.getUniformLocation(program, "n");
        inputBuffer = backend.genBuffers();
        outputBuffer = backend.genBuffers();
        return true;
    }

    private static float[] planes(float[] m) {
        // column-major m: row r col c = m[c*4+r]
        float[] p = new float[24];
        float[] r0 = { m[0], m[4], m[8], m[12] };
        float[] r1 = { m[1], m[5], m[9], m[13] };
        float[] r2 = { m[2], m[6], m[10], m[14] };
        float[] r3 = { m[3], m[7], m[11], m[15] };
        int k = 0;
        float[][] arr = { add(r3, r0), sub(r3, r0), add(r3, r1), sub(r3, r1), add(r3, r2), sub(r3, r2) };
        for (float[] q : arr) {
            float len = (float) Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]);
            if (len == 0) len = 1;
            for (int i = 0; i < 4; i++) p[k++] = q[i] / len;
        }
        return p;
    }

    private static float[] add(float[] a, float[] b) { float[] o = new float[4]; for (int i=0;i<4;i++) o[i]=a[i]+b[i]; return o; }
    private static float[] sub(float[] a, float[] b) { float[] o = new float[4]; for (int i=0;i<4;i++) o[i]=a[i]-b[i]; return o; }
}
