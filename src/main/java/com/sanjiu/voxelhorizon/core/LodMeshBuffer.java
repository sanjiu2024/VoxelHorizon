package com.sanjiu.voxelhorizon.core;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/** Packed vertex geometry for one LOD mesh, ready for a GL ARRAY_BUFFER upload. */
public final class LodMeshBuffer {

    public final float[] vertices;
    public final int vertexCount;

    public LodMeshBuffer(float[] vertices, int vertexCount) {
        this.vertices = vertices;
        this.vertexCount = vertexCount;
    }

    public static LodMeshBuffer pack(LodMesh mesh, int baseX, int baseY, int baseZ) {
        int count = mesh.count * 4;
        float[] v = new float[count * 7];
        int pos = 0;
        for (int i = 0; i < mesh.count; i++) {
            long q = mesh.quad(i);
            int x = (int) (q & 31);
            int y = (int) ((q >> 5) & 31);
            int z = (int) ((q >> 10) & 31);
            int face = (int) ((q >> 15) & 7);
            int block = (int) ((q >> 18) & 0xFFFF);
            float[] c = colorFor(block);
            switch (face) {
                case 0:
                    put(v, pos, baseX + x + 1, baseY + y, baseZ + z, c);
                    put(v, pos + 4, baseX + x + 1, baseY + y, baseZ + z + 1, c);
                    put(v, pos + 8, baseX + x + 1, baseY + y + 1, baseZ + z + 1, c);
                    put(v, pos + 12, baseX + x + 1, baseY + y + 1, baseZ + z, c);
                    break;
                case 1:
                    put(v, pos, baseX + x, baseY + y, baseZ + z, c);
                    put(v, pos + 4, baseX + x, baseY + y + 1, baseZ + z, c);
                    put(v, pos + 8, baseX + x, baseY + y + 1, baseZ + z + 1, c);
                    put(v, pos + 12, baseX + x, baseY + y, baseZ + z + 1, c);
                    break;
                case 2:
                    put(v, pos, baseX + x, baseY + y + 1, baseZ + z, c);
                    put(v, pos + 4, baseX + x, baseY + y + 1, baseZ + z + 1, c);
                    put(v, pos + 8, baseX + x + 1, baseY + y + 1, baseZ + z + 1, c);
                    put(v, pos + 12, baseX + x + 1, baseY + y + 1, baseZ + z, c);
                    break;
                case 3:
                    put(v, pos, baseX + x, baseY + y, baseZ + z, c);
                    put(v, pos + 4, baseX + x + 1, baseY + y, baseZ + z, c);
                    put(v, pos + 8, baseX + x + 1, baseY + y, baseZ + z + 1, c);
                    put(v, pos + 12, baseX + x, baseY + y, baseZ + z + 1, c);
                    break;
                case 4:
                    put(v, pos, baseX + x, baseY + y, baseZ + z + 1, c);
                    put(v, pos + 4, baseX + x + 1, baseY + y, baseZ + z + 1, c);
                    put(v, pos + 8, baseX + x + 1, baseY + y + 1, baseZ + z + 1, c);
                    put(v, pos + 12, baseX + x, baseY + y + 1, baseZ + z + 1, c);
                    break;
                case 5:
                    put(v, pos, baseX + x, baseY + y, baseZ + z, c);
                    put(v, pos + 4, baseX + x, baseY + y + 1, baseZ + z, c);
                    put(v, pos + 8, baseX + x + 1, baseY + y + 1, baseZ + z, c);
                    put(v, pos + 12, baseX + x + 1, baseY + y, baseZ + z, c);
                    break;
                default:
                    break;
            }
            pos += 28;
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
        if (index < 0 || index >= vertexCount || component < 0 || component >= 7) {
            throw new IndexOutOfBoundsException("vertex " + index + " component " + component);
        }
        return vertices[index * 7 + component];
    }

    private static void put(float[] out, int pos, double x, double y, double z, float[] c) {
        out[pos] = (float) x;
        out[pos + 1] = (float) y;
        out[pos + 2] = (float) z;
        out[pos + 3] = c[0];
        out[pos + 4] = c[1];
        out[pos + 5] = c[2];
        out[pos + 6] = c[3];
    }

    static float[] colorFor(int blockId) {
        int h = blockId * 0x9E3779B9;
        float r = 0.35f + ((h >>> 24) & 0xFF) / 255f * 0.65f;
        float g = 0.35f + ((h >>> 16) & 0xFF) / 255f * 0.65f;
        float b = 0.35f + ((h >>> 8) & 0xFF) / 255f * 0.65f;
        return new float[] { r, g, b, 0.80f };
    }
}
