package com.sanjiu.voxelhorizon.core;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/** Packed vertex geometry for one LOD mesh, ready for a GL ARRAY_BUFFER upload. */
public final class LodMeshBuffer {

    private static final int FLOATS_PER_VERTEX = 9;

    public final float[] vertices;
    public final int vertexCount;

    public LodMeshBuffer(float[] vertices, int vertexCount) {
        this.vertices = vertices;
        this.vertexCount = vertexCount;
    }

    public static LodMeshBuffer pack(LodMesh mesh, int baseX, int baseY, int baseZ) {
        return pack(mesh, baseX, baseY, baseZ, null);
    }

    public static LodMeshBuffer pack(LodMesh mesh, int baseX, int baseY, int baseZ, LodTextureLookup lookup) {
        int count = mesh.count * 4;
        float[] v = new float[count * FLOATS_PER_VERTEX];
        int pos = 0;
        for (int i = 0; i < mesh.count; i++) {
            long q = mesh.quad(i);
            int x = (int) (q & 31);
            int y = (int) ((q >> 5) & 31);
            int z = (int) ((q >> 10) & 31);
            int face = (int) ((q >> 15) & 7);
            int block = (int) ((q >> 18) & 0xFFFF);
            int meta = (int) ((q >> 34) & 0xF);
            int sky = (int) ((q >> 38) & 0xF);
            int blockLight = (int) ((q >> 42) & 0xF);
            float[] c = shadeFor(face, sky, blockLight);
            float[] uv = lookup == null ? new float[] { 0, 0, 0, 0 } : lookup.uv(block, meta, face);
            float u0 = uv[0], u1 = uv[1], v0 = uv[2], v1 = uv[3];
            switch (face) {
                case 0:
                    put(v, pos, baseX + x + 1, baseY + y, baseZ + z, c, u0, v0);
                    put(v, pos + 9, baseX + x + 1, baseY + y, baseZ + z + 1, c, u1, v0);
                    put(v, pos + 18, baseX + x + 1, baseY + y + 1, baseZ + z + 1, c, u1, v1);
                    put(v, pos + 27, baseX + x + 1, baseY + y + 1, baseZ + z, c, u0, v1);
                    break;
                case 1:
                    put(v, pos, baseX + x, baseY + y, baseZ + z, c, u0, v1);
                    put(v, pos + 9, baseX + x, baseY + y + 1, baseZ + z, c, u0, v0);
                    put(v, pos + 18, baseX + x, baseY + y + 1, baseZ + z + 1, c, u1, v0);
                    put(v, pos + 27, baseX + x, baseY + y, baseZ + z + 1, c, u1, v1);
                    break;
                case 2:
                    put(v, pos, baseX + x, baseY + y + 1, baseZ + z, c, u0, v0);
                    put(v, pos + 9, baseX + x, baseY + y + 1, baseZ + z + 1, c, u0, v1);
                    put(v, pos + 18, baseX + x + 1, baseY + y + 1, baseZ + z + 1, c, u1, v1);
                    put(v, pos + 27, baseX + x + 1, baseY + y + 1, baseZ + z, c, u1, v0);
                    break;
                case 3:
                    put(v, pos, baseX + x, baseY + y, baseZ + z, c, u0, v0);
                    put(v, pos + 9, baseX + x + 1, baseY + y, baseZ + z, c, u1, v0);
                    put(v, pos + 18, baseX + x + 1, baseY + y, baseZ + z + 1, c, u1, v1);
                    put(v, pos + 27, baseX + x, baseY + y, baseZ + z + 1, c, u0, v1);
                    break;
                case 4:
                    put(v, pos, baseX + x, baseY + y, baseZ + z + 1, c, u0, v0);
                    put(v, pos + 9, baseX + x + 1, baseY + y, baseZ + z + 1, c, u1, v0);
                    put(v, pos + 18, baseX + x + 1, baseY + y + 1, baseZ + z + 1, c, u1, v1);
                    put(v, pos + 27, baseX + x, baseY + y + 1, baseZ + z + 1, c, u0, v1);
                    break;
                case 5:
                    put(v, pos, baseX + x, baseY + y, baseZ + z, c, u0, v1);
                    put(v, pos + 9, baseX + x, baseY + y + 1, baseZ + z, c, u0, v0);
                    put(v, pos + 18, baseX + x + 1, baseY + y + 1, baseZ + z, c, u1, v0);
                    put(v, pos + 27, baseX + x + 1, baseY + y, baseZ + z, c, u1, v1);
                    break;
                default:
                    break;
            }
            pos += 36;
        }
        return new LodMeshBuffer(v, count);
    }

    public FloatBuffer asFloatBuffer() {
        FloatBuffer buf = ByteBuffer.allocateDirect(vertices.length * 4)
            .asFloatBuffer();
        buf.put(vertices)
            .flip();
        return buf;
    }

    public float vertex(int index, int component) {
        if (index < 0 || index >= vertexCount || component < 0 || component >= FLOATS_PER_VERTEX) {
            throw new IndexOutOfBoundsException("vertex " + index + " component " + component);
        }
        return vertices[index * FLOATS_PER_VERTEX + component];
    }

    private static void put(float[] out, int pos, double x, double y, double z, float[] c, float u, float v) {
        out[pos] = (float) x;
        out[pos + 1] = (float) y;
        out[pos + 2] = (float) z;
        out[pos + 3] = c[0];
        out[pos + 4] = c[1];
        out[pos + 5] = c[2];
        out[pos + 6] = c[3];
        out[pos + 7] = u;
        out[pos + 8] = v;
    }

    private static float[] shadeFor(int face, int sky, int blockLight) {
        float s;
        switch (face) {
            case 2:
                s = 1.0f;
                break;
            case 3:
                s = 0.5f;
                break;
            case 0:
            case 1:
                s = 0.7f;
                break;
            default:
                s = 0.85f;
                break;
        }
        return new float[] { s, s, s, 1.0f };
    }
}
