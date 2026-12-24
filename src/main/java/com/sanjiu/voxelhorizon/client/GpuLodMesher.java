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
import com.sanjiu.voxelhorizon.core.VoxelizedSection;
/** GPU compute exposed-face mesher for a 32^3 coarse LOD section. */
public final class GpuLodMesher {
    public static final int MAX_QUADS = 32768 * 4;
    private static final int MAX_VERTS = MAX_QUADS * 4;
    private static RenderBackend cachedBackend;
    private static int program;
    private static int inBuffer, outBuffer, countBuffer, uvBuffer, boundaryBuffer;
    private static int uBase, uScale, uMax;
    private static FloatBuffer uvTable;
    private GpuLodMesher() {}
    public static final class Mesh {
        public final float[] vertices;
        public final int quads;
        public Mesh(float[] vertices, int quads) { this.vertices = vertices; this.quads = quads; }
    }
    public static Mesh mesh(RenderBackend backend, VoxelizedSection section, int baseX, int baseY, int baseZ, int scale, byte[] boundary) {
        try {
            if (!ensure(backend)) return null;
            int[] vox = new int[32768];
            for (int y = 0; y < 32; y++) for (int z = 0; z < 32; z++) for (int x = 0; x < 32; x++) {
                long q = section.get(x, y, z);
                int block = (int) (q & 0xFFFF);
                int meta = (int) ((q >>> 16) & 0xF);
                int texBlock = block > 4095 ? 1 : block;
                vox[(y << 10) | (z << 5) | x] = (texBlock << 4) | meta;
            }
            IntBuffer ib = ByteBuffer.allocateDirect(vox.length * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            ib.put(vox).flip();
            int[] bnd = new int[6 * 1024];
            if (boundary != null) for (int i = 0; i < bnd.length; i++) bnd[i] = boundary[i] & 0xFF;
            IntBuffer bb = ByteBuffer.allocateDirect(bnd.length * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            bb.put(bnd).flip();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, inBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, ib, GL15.GL_DYNAMIC_DRAW);
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, outBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, (long) MAX_VERTS * 9 * 4, GL15.GL_DYNAMIC_DRAW);
            IntBuffer zero = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
            zero.put(0).flip();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, countBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, zero, GL15.GL_DYNAMIC_DRAW);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 0, inBuffer);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 1, outBuffer);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 2, countBuffer);
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, boundaryBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, bb, GL15.GL_DYNAMIC_DRAW);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 3, uvBuffer);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 4, boundaryBuffer);
            backend.useProgram(program);
            backend.uniform3i(uBase, baseX, baseY, baseZ);
            backend.uniform1f(uScale, scale);
            backend.uniform1i(uMax, MAX_QUADS);
            backend.dispatchCompute(512, 1, 1);
            backend.finish();
            IntBuffer cnt = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, countBuffer);
            backend.getBufferSubData(GL43.GL_SHADER_STORAGE_BUFFER, 0, cnt);
            int quads = Math.min(cnt.get(0), MAX_QUADS);
            if (quads <= 0) return new Mesh(new float[0], 0);
            FloatBuffer out = ByteBuffer.allocateDirect(quads * 4 * 9 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, outBuffer);
            backend.getBufferSubData(GL43.GL_SHADER_STORAGE_BUFFER, 0, out);
            float[] vertices = new float[quads * 4 * 9];
            out.rewind();
            out.get(vertices);
            backend.useProgram(0);
            return new Mesh(vertices, quads);
        } catch (Throwable t) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu lod mesher: FAIL {}", t.toString());
            return null;
        }
    }
    private static boolean ensure(RenderBackend backend) {
        if (backend != cachedBackend || program == 0) {
            cachedBackend = backend;
            String src = "#version 430 core\n"
                + "layout(local_size_x=64) in;\n"
                + "layout(std430,binding=0) readonly buffer V { uint v[]; };\n"
                + "layout(std430,binding=1) writeonly buffer O { float o[]; };\n"
                + "layout(std430,binding=2) buffer C { uint c; };\n"
                + "layout(std430,binding=3) readonly buffer U { vec4 uv[]; };\n"
                + "layout(std430,binding=4) readonly buffer B { uint b[]; };\n"
                + "uniform ivec3 uBase; uniform float uScale; uniform int uMax;\n"
                + "void put(uint q, int i, float x, float y, float z, float s, float u, float v) {\n"
                + "  uint p = (q * 4u + uint(i)) * 9u;\n"
                + "  o[p]=x; o[p+1u]=y; o[p+2u]=z; o[p+3u]=s; o[p+4u]=s; o[p+5u]=s; o[p+6u]=1.0; o[p+7u]=u; o[p+8u]=v;\n"
                + "}\n"
                + "void main() {\n"
                + "  uint idx = gl_GlobalInvocationID.x; if (idx >= 32768u) return;\n"
                + "  uint s = v[idx]; uint block = s >> 4; if (block == 0u) return;\n"
                + "  int x = int(idx & 31u), z = int((idx >> 5) & 31u), y = int((idx >> 10) & 31u);\n"
                + "  uint state = s;\n"
                + "  float fx = float(uBase.x + x * int(uScale)); float fy = float(uBase.y + y * int(uScale)); float fz = float(uBase.z + z * int(uScale));\n"
                + "  float sc = uScale;\n"
                + "  for (int f = 0; f < 6; f++) {\n"
                + "    int nx=x, ny=y, nz=z; if (f==0) nx++; else if (f==1) nx--; else if (f==2) ny++; else if (f==3) ny--; else if (f==4) nz++; else nz--;\n"
                + "    if (nx>=0 && nx<32 && ny>=0 && ny<32 && nz>=0 && nz<32) { uint n=v[(uint(ny)<<10)|(uint(nz)<<5)|uint(nx)]; if ((n>>4)!=0u) continue; }\n"
                + "    else { uint bi; if (f<2) bi=uint(y*32+z); else if (f<4) bi=uint(z*32+x); else bi=uint(y*32+x); if (b[uint(f)*1024u+bi]!=0u) continue; }\n"
                + "    uint q = atomicAdd(c, 1u); if (q >= uint(uMax)) return;\n"
                + "    float shade = (f==2)?1.0:((f==3)?0.5:((f==0||f==1)?0.7:0.85));\n"
                + "    float x0=fx, y0=fy, z0=fz, x1=fx+sc, y1=fy+sc, z1=fz+sc;\n"
                + "    vec4 t = uv[state * 6u + uint(f)];\n"
                + "    float u0=t.x, u1=t.y, v0=t.z, v1=t.w;\n"
                + "    if (f==0) { put(q,0,x1,y0,z0,shade,u0,v0); put(q,1,x1,y0,z1,shade,u1,v0); put(q,2,x1,y1,z1,shade,u1,v1); put(q,3,x1,y1,z0,shade,u0,v1); }\n"
                + "    else if (f==1) { put(q,0,x0,y0,z0,shade,u0,v1); put(q,1,x0,y1,z0,shade,u0,v0); put(q,2,x0,y1,z1,shade,u1,v0); put(q,3,x0,y0,z1,shade,u1,v1); }\n"
                + "    else if (f==2) { put(q,0,x0,y1,z0,shade,u0,v0); put(q,1,x0,y1,z1,shade,u0,v1); put(q,2,x1,y1,z1,shade,u1,v1); put(q,3,x1,y1,z0,shade,u1,v0); }\n"
                + "    else if (f==3) { put(q,0,x0,y0,z0,shade,u0,v0); put(q,1,x1,y0,z0,shade,u1,v0); put(q,2,x1,y0,z1,shade,u1,v1); put(q,3,x0,y0,z1,shade,u0,v1); }\n"
                + "    else if (f==4) { put(q,0,x0,y0,z1,shade,u0,v0); put(q,1,x1,y0,z1,shade,u1,v0); put(q,2,x1,y1,z1,shade,u1,v1); put(q,3,x0,y1,z1,shade,u0,v1); }\n"
                + "    else { put(q,0,x0,y0,z0,shade,u0,v1); put(q,1,x0,y1,z0,shade,u0,v0); put(q,2,x1,y1,z0,shade,u1,v0); put(q,3,x1,y0,z0,shade,u1,v1); }\n"
                + "  }\n"
                + "}\n";
            int shader = backend.createShader(GL43.GL_COMPUTE_SHADER);
            backend.shaderSource(shader, src);
            backend.compileShader(shader);
            if (backend.getShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
                VoxelHorizon.LOG.warn("VoxelHorizon gpu lod mesher: compile failed {}", backend.getShaderInfoLog(shader));
                return false;
            }
            program = backend.createProgram();
            backend.attachShader(program, shader);
            backend.linkProgram(program);
            if (backend.getProgrami(program, GL20.GL_LINK_STATUS) == 0) {
                VoxelHorizon.LOG.warn("VoxelHorizon gpu lod mesher: link failed {}", backend.getProgramInfoLog(program));
                return false;
            }
            uBase = backend.getUniformLocation(program, "uBase");
            uScale = backend.getUniformLocation(program, "uScale");
            uMax = backend.getUniformLocation(program, "uMax");
            inBuffer = backend.genBuffers();
            outBuffer = backend.genBuffers();
            countBuffer = backend.genBuffers();
            uvBuffer = backend.genBuffers();
            boundaryBuffer = backend.genBuffers();
            if (uvTable == null) uvTable = buildUvTable();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, uvBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, uvTable, GL15.GL_STATIC_DRAW);
        }
        return true;
    }
    private static FloatBuffer buildUvTable() {
        FloatBuffer buf = ByteBuffer.allocateDirect(65536 * 6 * 4 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        MinecraftTextureLookup lookup = new MinecraftTextureLookup();
        for (int state = 0; state < 65536; state++) {
            int block = state >>> 4;
            int meta = state & 0xF;
            for (int face = 0; face < 6; face++) {
                float[] uv;
                try {
                    uv = lookup.uv(block > 4095 ? 1 : block, meta, face);
                } catch (RuntimeException e) {
                    uv = lookup.uv(1, 0, face);
                }
                buf.put(uv, 0, 4);
            }
        }
        buf.flip();
        return buf;
    }
}