# VoxelHorizon

仓库：https://github.com/sanjiu2024/VoxelHorizon

GTNH 2.9.3（Minecraft 1.7.10）的 Voxy 级远景 LOD 渲染引擎。**当前是 P0 阶段**：可编译的 GL 4.6 能力探针 + C++17 mesher 微基准 + 文档骨架，还不是可玩模组。

- 版本：`0.1.0`（见 [CHANGELOG.md](CHANGELOG.md)）
- 状态：见 [docs/状态.md](docs/状态.md)
- 需求：见 [docs/requirements/REQ-001-P0-GL46-mesher.md](docs/requirements/REQ-001-P0-GL46-mesher.md)

## 环境

- GTNH 2.9.3 实例：`D:\mc\.minecraft\versions\GTNH 2.9.3`（Java 21-25，lwjgl3ify 3.1.0，OpenGL 4.6）
- 开发机 GPU：NVIDIA GeForce GTX 1060 6GB（NVIDIA 582.78，GL 4.6 / GLSL 4.60）
- C++：MSVC 14.52.37025（`D:\Program Files (x86)\18\...`），CMake 4.5.0
- Java 构建：Gradle wrapper 9.7.1，daemon JVM 25

## 构建

Java（GTNH Forge 1.7.10 模组骨架）：

```bat
.\gradlew.bat build
```

原生库（C++17）：

```bat
cmake -S native -B build\native -G "Visual Studio 18 2026" -A x64
cmake --build build\native --config Release
```

P0 验收：

```powershell
pwsh -NoProfile -File tools\run_p0_tests.ps1
pwsh -NoProfile -File tools\run_reverse_check.ps1
```

## 第一个例子

```powershell
pwsh -NoProfile -File tools\run_p0_tests.ps1
```

它会在 `build\evidence\p0\` 生成 `gl_probe.txt`、`java_mesher_bench.txt`、`cpp_mesher_bench.txt` 和 `summary.txt`，并比对 Java/C++ 的 quad count 与 checksum。

## 文档

- [docs/设计.md](docs/设计.md) — 架构、否决的方案、边界
- [docs/工程.md](docs/工程.md) — 构建/测试流程、目录结构、模块
- [docs/状态.md](docs/状态.md) — 现在做到哪、什么能用
- [docs/接口.md](docs/接口.md) — C ABI 契约
- [docs/requirements/REQ-001-P0-GL46-mesher.md](docs/requirements/REQ-001-P0-GL46-mesher.md) — P0 需求与验收
- [docs/requirements/REQ-002-P1-LOD-data-pipeline.md](docs/requirements/REQ-002-P1-LOD-data-pipeline.md) — P1 需求与验收
- [docs/requirements/REQ-003-P2-ClonedChunkSection-WorldEngine.md](docs/requirements/REQ-003-P2-ClonedChunkSection-WorldEngine.md) — P2 需求与验收
- [docs/requirements/REQ-004-P3-chunk-ingest.md](docs/requirements/REQ-004-P3-chunk-ingest.md) — P3 需求与验收
- [docs/requirements/REQ-005-P5-real-world-probe.md](docs/requirements/REQ-005-P5-real-world-probe.md) — P5 需求与验收
- [docs/requirements/REQ-006-P6-debug-renderer.md](docs/requirements/REQ-006-P6-debug-renderer.md) — P6 需求与验收
- [docs/requirements/REQ-007-P7-gl-renderer.md](docs/requirements/REQ-007-P7-gl-renderer.md) — P7 需求与验收
- [docs/requirements/REQ-008-P8-multi-section.md](docs/requirements/REQ-008-P8-multi-section.md) — P8 需求与验收
- [docs/requirements/REQ-009-P9-render-all-sections.md](docs/requirements/REQ-009-P9-render-all-sections.md) — P9 需求与验收
- [docs/requirements/REQ-010-P10-texture.md](docs/requirements/REQ-010-P10-texture.md) — P10 需求与验收
- [docs/requirements/REQ-011-P11-lighting.md](docs/requirements/REQ-011-P11-lighting.md) — P11 需求与验收
- [docs/requirements/REQ-012-P12-continuous-update.md](docs/requirements/REQ-012-P12-continuous-update.md) — P12 需求与验收
- [docs/requirements/REQ-013-P13-distance-culling.md](docs/requirements/REQ-013-P13-distance-culling.md) — P13 需求与验收
- [docs/requirements/REQ-014-P14-probe-perf.md](docs/requirements/REQ-014-P14-probe-perf.md) — P14 需求与验收
- [docs/requirements/REQ-015-P15-256-chunks.md](docs/requirements/REQ-015-P15-256-chunks.md) — P15 需求与验收
- [docs/requirements/REQ-016-P16-incremental-sampling.md](docs/requirements/REQ-016-P16-incremental-sampling.md) — P16 需求与验收
- [docs/requirements/REQ-017-P17-lod1.md](docs/requirements/REQ-017-P17-lod1.md) — P17 需求与验收
- [docs/requirements/REQ-018-P18-lod-ring.md](docs/requirements/REQ-018-P18-lod-ring.md) — P18 需求与验收
- [docs/requirements/REQ-019-P19-lod2.md](docs/requirements/REQ-019-P19-lod2.md) — P19 需求与验收
- [docs/requirements/REQ-020-P20-lod3.md](docs/requirements/REQ-020-P20-lod3.md) — P20 需求与验收
- [docs/requirements/REQ-021-P21-256-lod-render.md](docs/requirements/REQ-021-P21-256-lod-render.md) — P21 需求与验收
- [docs/requirements/REQ-022-P22-backend-sdlgpu.md](docs/requirements/REQ-022-P22-backend-sdlgpu.md) — P22 需求与验收
- [docs/requirements/REQ-023-P23-d3d12-auto-lod.md](docs/requirements/REQ-023-P23-d3d12-auto-lod.md) — P23 需求与验收
- [docs/requirements/REQ-024-P24-neighbor-mesh.md](docs/requirements/REQ-024-P24-neighbor-mesh.md) — P24 需求与验收
