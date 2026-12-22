package com.sanjiu.voxelhorizon.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import com.github.luben.zstd.Zstd;

/** Zstd-compressed section serialization (VXHS v1). */
public final class SectionCodec {

    public static final int MAGIC = 0x56584853; // "VXHS"
    public static final int VERSION = 1;
    public static final int HEADER_BYTES = 12;
    public static final int RAW_BYTES = HEADER_BYTES + VoxelizedSection.VOLUME * 8;

    private SectionCodec() {}

    public static byte[] encode(VoxelizedSection section) {
        ByteBuffer bb = ByteBuffer.allocate(RAW_BYTES)
            .order(ByteOrder.LITTLE_ENDIAN);
        bb.putInt(MAGIC)
            .putInt(VERSION)
            .putInt(VoxelizedSection.VOLUME);
        for (long v : section.data()) bb.putLong(v);
        return Zstd.compress(bb.array(), 3);
    }

    public static VoxelizedSection decode(byte[] compressed) {
        if (compressed == null) throw new IllegalArgumentException("null compressed data");
        byte[] raw = Zstd.decompress(compressed, RAW_BYTES);
        if (raw == null || raw.length != RAW_BYTES) {
            throw new IllegalArgumentException("bad decompressed length: " + (raw == null ? -1 : raw.length));
        }
        ByteBuffer bb = ByteBuffer.wrap(raw)
            .order(ByteOrder.LITTLE_ENDIAN);
        if (bb.getInt() != MAGIC) throw new IllegalArgumentException("bad magic");
        if (bb.getInt() != VERSION) throw new IllegalArgumentException("unsupported version");
        if (bb.getInt() != VoxelizedSection.VOLUME) throw new IllegalArgumentException("bad volume");
        long[] data = new long[VoxelizedSection.VOLUME];
        for (int i = 0; i < data.length; i++) data[i] = bb.getLong();
        return new VoxelizedSection(data);
    }
}
