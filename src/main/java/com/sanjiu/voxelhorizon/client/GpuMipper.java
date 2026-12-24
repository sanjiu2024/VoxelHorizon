package com.sanjiu.voxelhorizon.client;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL43;

import com.gtnewhorizons.angelica.glsm.backend.RenderBackend;
import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;

/** GPU 2x2x2 downsample (8 x 32^3 -> 32^3) for LOD1 coarse data. */
public final class GpuMipper {

    private static RenderBackend cachedBackend;
    private static int program, inBuffer, outBuffer;

    private GpuMipper() {}

    public static VoxelizedSection downsample(RenderBackend backend, VoxelizedSection[] sources) {
        try {
            if (sources == null || sources.length != 8) return null;
            for (VoxelizedSection s : sources) if (s == null) return null;
            if (!ensure(backend)) return null;
            int[] in = new int[8 * 32768 * 2];
            for (int s = 0; s < 8; s++) {
                long[] data = sources[s].data();
                int base = s * 32768 * 2;
                for (int i = 0; i < 32768; i++) {
                    long q = data[i];
                    in[base + i * 2] = (int) q;
                    in[base + i * 2 + 1] = (int) (q >>> 32);
                }
            }
            IntBuffer ib = ByteBuffer.allocateDirect(in.length * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            ib.put(in).flip();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, inBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, ib, GL15.GL_DYNAMIC_DRAW);
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, outBuffer);
            backend.bufferData(GL43.GL_SHADER_STORAGE_BUFFER, 32768 * 2 * 4, GL15.GL_DYNAMIC_DRAW);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 0, inBuffer);
            backend.bindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 1, outBuffer);
            backend.useProgram(program);
            backend.dispatchCompute(512, 1, 1);
            backend.finish();
            IntBuffer out = ByteBuffer.allocateDirect(32768 * 2 * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            backend.bindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, outBuffer);
            backend.getBufferSubData(GL43.GL_SHADER_STORAGE_BUFFER, 0, out);
            out.rewind();
            VoxelizedSection result = new VoxelizedSection();
            for (int y = 0; y < 32; y++) for (int z = 0; z < 32; z++) for (int x = 0; x < 32; x++) {
                int idx = (y << 10) | (z << 5) | x;
                int lo = out.get(idx * 2), hi = out.get(idx * 2 + 1);
                int state = lo & 0xFFFFF;
                int biome = (lo >>> 20) & 0xFFF;
                int bl = hi & 0xF, sky = (hi >>> 4) & 0xF;
                result.set(x, y, z, VoxelizedSection.packVoxel(state & 0xFFFF, (state >>> 16) & 0xF, biome, bl, sky));
            }
            backend.useProgram(0);
            return result;
        } catch (Throwable t) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu mipper: FAIL {}", t.toString());
            return null;
        }
    }

    private static boolean ensure(RenderBackend backend) {
        if (backend == cachedBackend && program != 0) return true;
        cachedBackend = backend;
        String src = "#version 430 core\n"
            + "layout(local_size_x=64) in;\n"
            + "layout(std430,binding=0) readonly buffer I { uint v[]; };\n"
            + "layout(std430,binding=1) writeonly buffer O { uint o[]; };\n"
            + "uint countState(uint va, uint vb, uint vc, uint vd, uint ve, uint vf, uint vg, uint vh, uint x) { uint c=0u; c+=va==x?1u:0u; c+=vb==x?1u:0u; c+=vc==x?1u:0u; c+=vd==x?1u:0u; c+=ve==x?1u:0u; c+=vf==x?1u:0u; c+=vg==x?1u:0u; c+=vh==x?1u:0u; return c; }\n"
            + "uint mode8(uint a, uint b, uint c, uint d, uint e, uint f, uint g, uint h) {\n"
            + "  uint vals[8] = uint[8](a,b,c,d,e,f,g,h); uint best=0xFFFFFFFFu; uint bestC=0u;\n"
            + "  for (int i=0;i<8;i++) { uint x=vals[i]; uint cnt=0u; for(int j=0;j<8;j++) if(vals[j]==x) cnt++; if(cnt>bestC || (cnt==bestC && x<best)) { best=x; bestC=cnt; } }\n"
            + "  return best;\n"
            + "}\n"
            + "void main() {\n"
            + "  uint idx=gl_GlobalInvocationID.x; if(idx>=32768u) return;\n"
            + "  int x=int(idx&31u), z=int((idx>>5)&31u), y=int((idx>>10)&31u);\n"
            + "  uint states[8]; uint biomes[8]; uint bl=0u, sky=0u;\n"
            + "  for(int i=0;i<8;i++) {\n"
            + "    int gx=(x<<1)|(i&1); int gy=(y<<1)|((i>>1)&1); int gz=(z<<1)|((i>>2)&1);\n"
            + "    int si=((gx>>5)&1)|(((gy>>5)&1)<<1)|(((gz>>5)&1)<<2);\n"
            + "    int li=((gy&31)<<10)|((gz&31)<<5)|(gx&31);\n"
            + "    uint lo=v[(si*32768+li)*2]; uint hi=v[(si*32768+li)*2+1];\n"
            + "    states[i]=lo&0xFFFFFu; biomes[i]=(lo>>20)&0xFFFu; bl=max(bl,hi&0xFu); sky=max(sky,(hi>>4)&0xFu);\n"
            + "  }\n"
            + "  uint st=mode8(states[0],states[1],states[2],states[3],states[4],states[5],states[6],states[7]);\n"
            + "  uint bi=mode8(biomes[0],biomes[1],biomes[2],biomes[3],biomes[4],biomes[5],biomes[6],biomes[7]);\n"
            + "  o[idx*2]=st|(bi<<20); o[idx*2+1]=bl|(sky<<4);\n"
            + "}\n";
        int shader = backend.createShader(GL43.GL_COMPUTE_SHADER);
        backend.shaderSource(shader, src);
        backend.compileShader(shader);
        if (backend.getShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu mipper: compile failed {}", backend.getShaderInfoLog(shader));
            return false;
        }
        program = backend.createProgram();
        backend.attachShader(program, shader);
        backend.linkProgram(program);
        if (backend.getProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            VoxelHorizon.LOG.warn("VoxelHorizon gpu mipper: link failed {}", backend.getProgramInfoLog(program));
            return false;
        }
        inBuffer = backend.genBuffers();
        outBuffer = backend.genBuffers();
        return true;
    }
}
