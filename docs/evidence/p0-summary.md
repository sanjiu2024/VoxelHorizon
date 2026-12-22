# P0 验收证据摘要

日期：2026-12-22 · 机器：GTX 1060 6GB / Windows x64 / Temurin 25.0.4.1

完整日志在 `build/evidence/p0/`（不入库，可重跑 `tools/run_p0_tests.ps1` 生成）。

## GL 4.6 探针

```
GL_VERSION=4.6.0 NVIDIA 582.78
GL_RENDERER=NVIDIA GeForce GTX 1060 6GB/PCIe/SSE2
GL_VENDOR=NVIDIA Corporation
GLSL=4.60 NVIDIA
GLFW_CONTEXT_VERSION=4.6
GLFW_OPENGL_PROFILE=204801 (core)
GLFW_VISIBLE=0
EXT_ARB_compute_shader=true
EXT_ARB_shader_storage_buffer_object=true
EXT_ARB_indirect_parameters=true
EXT_ARB_multi_draw_indirect=true
EXT_ARB_sparse_buffer=true
EXT_ARB_gpu_shader_int64=true
EXT_KHR_shader_subgroup=true
EXT_NVX_gpu_memory_info=true
EXT_ARB_direct_state_access=true
EXT_NV_mesh_shader=false
EXT_NV_fragment_shader_barycentric=false
REQUIRED_EXTS_OK=true
COMPUTE_SHADER_COMPILED=true
COMPUTE_PROGRAM_LINKED=true
COMPUTE_DISPATCH_VERIFIED=true
GL_PROBE_OK=true
```

## Mesher 微基准（一次实跑）

```
JAVA count=26172 checksum=0x145ff42c8ca69fd8 total_ms=50.438 us_per_iter=1008.758 iterations=50
CPP  count=26172 checksum=0x145ff42c8ca69fd8 total_ms=19.449 us_per_iter=388.986 iterations=50
speedup=2.59x
```

## 反向验证

```
REVERSE_CHECK=PASS (broken count=106692 != baseline=26172)
```

## Gradle 构建

```
> Task :build
BUILD SUCCESSFUL in 25s
build/libs/voxelhorizon-0.1.0.jar
```
