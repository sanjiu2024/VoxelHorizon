#pragma once

#include <cstdint>

#if defined(_WIN32)
#if defined(VOXELHORIZON_NATIVE_BUILD)
#define VH_API __declspec(dllexport)
#else
#define VH_API __declspec(dllimport)
#endif
#else
#define VH_API __attribute__((visibility("default")))
#endif

extern "C" {

// ABI v1. 32 x 32 x 32 voxels, index = (y << 10) | (z << 5) | x; 0 = air, otherwise block id.
// Quad bits: x[0..4] y[5..9] z[10..14] face[15..17] blockId[18..33].
// face: 0=+X, 1=-X, 2=+Y, 3=-Y, 4=+Z, 5=-Z.
// Returns quad count, or UINT32_MAX on invalid input / output overflow.
VH_API uint32_t voxelhorizon_mesh_section(const uint16_t* voxels,
                                          uint64_t* out_quads,
                                          uint32_t max_quads);

// FNV-1a 64 over the quad array.
VH_API uint64_t voxelhorizon_checksum64(const uint64_t* quads, uint32_t count);

VH_API uint32_t voxelhorizon_native_abi_version(void);

}  // extern "C"
