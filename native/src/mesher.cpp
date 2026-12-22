#include "voxelhorizon_native.h"

#include <cstdint>

namespace {

constexpr int kSize = 32;
constexpr int kVolume = kSize * kSize * kSize;
constexpr int kFaceCount = 6;

constexpr int kDx[kFaceCount] = {1, -1, 0, 0, 0, 0};
constexpr int kDy[kFaceCount] = {0, 0, 1, -1, 0, 0};
constexpr int kDz[kFaceCount] = {0, 0, 0, 0, 1, -1};

inline int index_of(int x, int y, int z) { return (y << 10) | (z << 5) | x; }

inline bool in_bounds(int x, int y, int z) {
    return (unsigned)x < (unsigned)kSize && (unsigned)y < (unsigned)kSize && (unsigned)z < (unsigned)kSize;
}

inline uint64_t pack_quad(int x, int y, int z, int face, uint16_t block) {
    return (uint64_t)x | ((uint64_t)y << 5) | ((uint64_t)z << 10) | ((uint64_t)face << 15) |
           ((uint64_t)block << 18);
}

}  // namespace

extern "C" uint32_t voxelhorizon_mesh_section(const uint16_t* voxels, uint64_t* out_quads,
                                               uint32_t max_quads) {
    if (voxels == nullptr || out_quads == nullptr) {
        return UINT32_MAX;
    }

    uint32_t count = 0;
    for (int y = 0; y < kSize; ++y) {
        for (int z = 0; z < kSize; ++z) {
            for (int x = 0; x < kSize; ++x) {
                const uint16_t block = voxels[index_of(x, y, z)];
                if (block == 0) {
                    continue;
                }
                for (int face = 0; face < kFaceCount; ++face) {
                    const int nx = x + kDx[face];
                    const int ny = y + kDy[face];
                    const int nz = z + kDz[face];
                    if (in_bounds(nx, ny, nz) && voxels[index_of(nx, ny, nz)] != 0) {
                        continue;
                    }
                    if (count == max_quads) {
                        return UINT32_MAX;
                    }
                    out_quads[count++] = pack_quad(x, y, z, face, block);
                }
            }
        }
    }
    return count;
}

extern "C" uint64_t voxelhorizon_checksum64(const uint64_t* quads, uint32_t count) {
    uint64_t hash = 14695981039346656037ull;
    for (uint32_t i = 0; i < count; ++i) {
        hash ^= quads[i];
        hash *= 1099511628211ull;
    }
    return hash;
}

extern "C" uint32_t voxelhorizon_native_abi_version(void) { return 1; }
