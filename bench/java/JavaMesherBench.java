import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;

/** Java reference implementation for the P0 32^3 section mesher microbenchmark. */
public final class JavaMesherBench {
    static final int SIZE = 32;
    static final int VOLUME = SIZE * SIZE * SIZE;
    static final int FACE_COUNT = 6;
    static final int[] DX = {1, -1, 0, 0, 0, 0};
    static final int[] DY = {0, 0, 1, -1, 0, 0};
    static final int[] DZ = {0, 0, 0, 0, 1, -1};

    private JavaMesherBench() {}

    static int indexOf(int x, int y, int z) {
        return (y << 10) | (z << 5) | x;
    }

    static int mesh(short[] voxels, long[] outQuads) {
        int count = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    int block = voxels[indexOf(x, y, z)] & 0xFFFF;
                    if (block == 0) continue;
                    for (int face = 0; face < FACE_COUNT; face++) {
                        int nx = x + DX[face];
                        int ny = y + DY[face];
                        int nz = z + DZ[face];
                        if (nx >= 0 && nx < SIZE && ny >= 0 && ny < SIZE && nz >= 0 && nz < SIZE
                                && (voxels[indexOf(nx, ny, nz)] & 0xFFFF) != 0) {
                            continue;
                        }
                        outQuads[count++] = (long) x
                                | ((long) y << 5)
                                | ((long) z << 10)
                                | ((long) face << 15)
                                | ((long) block << 18);
                    }
                }
            }
        }
        return count;
    }

    static long checksum64(long[] quads, int count) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < count; i++) {
            hash ^= quads[i];
            hash *= 0x100000001b3L;
        }
        return hash;
    }

    static void generate(String path) throws IOException {
        short[] voxels = new short[VOLUME];
        Random r = new Random(0x5EEDC0DEL);
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int height = 4 + r.nextInt(24);
                for (int y = 0; y < height; y++) {
                    int block = (y == height - 1) ? 3 : 1;
                    if (r.nextInt(8) == 0) block = 2;
                    voxels[indexOf(x, y, z)] = (short) block;
                }
            }
        }
        for (int i = 0; i < 4096; i++) {
            int x = r.nextInt(SIZE), y = r.nextInt(SIZE), z = r.nextInt(SIZE);
            voxels[indexOf(x, y, z)] = (short) (1 + r.nextInt(3));
        }
        byte[] bytes = new byte[VOLUME * 2];
        for (int i = 0; i < VOLUME; i++) {
            int v = voxels[i] & 0xFFFF;
            bytes[i * 2] = (byte) (v & 0xFF);
            bytes[i * 2 + 1] = (byte) ((v >>> 8) & 0xFF);
        }
        Files.write(Path.of(path), bytes);
        System.out.printf(Locale.ROOT, "GENERATED path=%s volume=%d%n", path, VOLUME);
    }

    static short[] readVoxels(String path) throws IOException {
        byte[] bytes = Files.readAllBytes(Path.of(path));
        if (bytes.length != VOLUME * 2) throw new IOException("bad data length " + bytes.length);
        short[] voxels = new short[VOLUME];
        for (int i = 0; i < VOLUME; i++) {
            voxels[i] = (short) ((bytes[i * 2] & 0xFF) | ((bytes[i * 2 + 1] & 0xFF) << 8));
        }
        return voxels;
    }

    public static void main(String[] args) throws Exception {
        if (args.length >= 2 && args[0].equals("--generate")) {
            generate(args[1]);
            return;
        }
        if (args.length < 1) {
            System.err.println("usage: java JavaMesherBench <bench_data.bin> [iterations] | --generate <path>");
            System.exit(2);
        }
        int iterations = args.length > 1 ? Integer.parseInt(args[1]) : 50;
        short[] voxels = readVoxels(args[0]);
        long[] quads = new long[300000];
        int count = mesh(voxels, quads);
        long checksum = checksum64(quads, count);

        for (int i = 0; i < 5; i++) mesh(voxels, quads);
        long t0 = System.nanoTime();
        for (int i = 0; i < iterations; i++) mesh(voxels, quads);
        long t1 = System.nanoTime();
        double totalMs = (t1 - t0) / 1_000_000.0;
        System.out.printf(Locale.ROOT,
                "JAVA count=%d checksum=0x%016x total_ms=%.3f us_per_iter=%.3f iterations=%d%n",
                count, checksum, totalMs, totalMs * 1000.0 / iterations, iterations);
    }
}
