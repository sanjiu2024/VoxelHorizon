#include "voxelhorizon_native.h"

#include <chrono>
#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <iostream>
#include <vector>

static bool read_voxels(const char* path, std::vector<uint16_t>& out) {
    std::ifstream in(path, std::ios::binary);
    if (!in) {
        std::cerr << "cannot open " << path << "\n";
        return false;
    }
    out.assign(32 * 32 * 32, 0);
    for (size_t i = 0; i < out.size(); ++i) {
        unsigned char lo = 0, hi = 0;
        if (!in.read(reinterpret_cast<char*>(&lo), 1) || !in.read(reinterpret_cast<char*>(&hi), 1)) {
            return false;
        }
        out[i] = (uint16_t)(lo | ((uint16_t)hi << 8));
    }
    return true;
}

int main(int argc, char** argv) {
    if (argc < 2) {
        std::cerr << "usage: voxelhorizon_mesher_bench <bench_data.bin> [iterations]\n";
        return 2;
    }
    int iterations = argc > 2 ? std::atoi(argv[2]) : 50;
    if (iterations <= 0) iterations = 50;

    std::vector<uint16_t> voxels;
    if (!read_voxels(argv[1], voxels)) return 2;

    std::vector<uint64_t> quads(300000);
    uint32_t count = voxelhorizon_mesh_section(voxels.data(), quads.data(), (uint32_t)quads.size());
    if (count == UINT32_MAX) {
        std::cerr << "mesh failed (overflow or invalid)\n";
        return 2;
    }
    const uint64_t checksum = voxelhorizon_checksum64(quads.data(), count);

    // warmup
    for (int i = 0; i < 5; ++i) {
        voxelhorizon_mesh_section(voxels.data(), quads.data(), (uint32_t)quads.size());
    }
    const auto start = std::chrono::steady_clock::now();
    for (int i = 0; i < iterations; ++i) {
        voxelhorizon_mesh_section(voxels.data(), quads.data(), (uint32_t)quads.size());
    }
    const auto end = std::chrono::steady_clock::now();
    const double totalMs = std::chrono::duration<double, std::milli>(end - start).count();

    std::printf("CPP count=%u checksum=0x%016llx total_ms=%.3f us_per_iter=%.3f iterations=%d\n", count,
                (unsigned long long)checksum, totalMs, totalMs * 1000.0 / iterations, iterations);
    return 0;
}
