# REQ-001 · VoxelHorizon P0：GL 4.6 能力探针与 C++ mesher 微基准

- **状态**：进行中
- **对应版本**：0.1.0（首个版本）
- **提出**：用户，2026-12-22，GTNH 2.9.3 实例 `D:\mc\.minecraft\versions\GTNH 2.9.3`

---

## 1. 要做什么

用户要在 GTNH 2.9.3（Minecraft 1.7.10）上实现一个 Voxy 级远景 LOD 渲染模组，**渲染效率和效果都要在 Voxy 之上**；原生库用 C++（用户只有 C++ 编译器）；运行在 JDK 21-25；模组名由我取：**VoxelHorizon**；公开 GitHub 仓库。

本轮先做 P0 技术可行性验证，不做完整 LOD 引擎：

- 在 GTNH 2.9.3 的 OpenGL 4.6 环境跑通 **GL 4.6 能力探针**：确认 compute shader、SSBO、间接绘制、稀疏缓冲、subgroup 等 Voxy 依赖特性；
- 用 C++ 写 **section mesher 微基准**（32³ voxel → 64-bit quad），和 Java 参考实现对比并给出耗时；
- 建立可复跑的构建/测试与文档骨架，创建公开 GitHub 仓库 `sanjiu2024/VoxelHorizon`。

## 2. 为什么（不做的后果）

不做 P0 就不知道 GTX 1060 6GB + 当前 GTNH 的 GL 4.6 真实能力，后续 6~12 个月的渲染器可能建在错误假设上；C++ mesher 不先量，也不能判断 native 化是否值得。

## 3. 不做什么

- 不写完整 LOD 引擎；不做区块 ingest、存储、层级遮挡、Celeritas 集成、shader 集成（这些是 P1+）。
- 不修改 GTNH 实例的 mods/config（P0 只读探针和独立微基准）。
- 不直接复制 Voxy 源码（All-Rights-Reserved）；只做独立实现与接口级参考。
- 不做服务器同步、多人、公共发布版。
- 不依赖 JDK 25 专属 API（必须兼容 JDK 21-25；FFM 不用，走 JNI）。

## 4. 验收标准

- [x] `tools/gl_probe` 在本机 GTX 1060 6GB 上退出码 0；输出 `GL_VERSION=4.6.0 NVIDIA 582.78`（同版本可）、`GLSL=4.60`（NVIDIA 字符串，等同 GLSL 4600），且 compute/SSBO/indirect_parameters/multi_draw_indirect/sparse_buffer/int64/subgroup 全 true，NV_mesh_shader=false；compute shader 实测写回校验通过。
- [x] C++17 mesher 微基准可编译运行（MSVC 14.52.37025 / x64），随机 32³ section 的 quads 与 Java 参考实现 **checksum 完全相同**，并输出 Java vs C++ 耗时与加速比。
- [x] `native/CMakeLists.txt` 存在，`cmake --build` 成功；`tools/run_p0_tests.ps1` 退出码 0。
- [x] `docs/requirements/REQ-001-P0-GL46-mesher.md` 在仓库中，§8 填实际命令 + 实际输出。
- [x] 公开 GitHub 仓库 `sanjiu2024/VoxelHorizon` 存在，main 分支有本次提交。
- [x] 反向验证：把 C++ mesher 的一个面剔除条件改坏，对比测试必须变红（记录到 §8）。

## 5. 已知约束（侦察出来的硬事实）

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| GTNH 2.9.3 实际用 JDK 25.0.4.1 启动 | `D:\mc\.minecraft\versions\GTNH 2.9.3\logs\fml-client-latest.log:3`、`:28081`（`Lwjgl3ify preInit - Java version 25`） | P0 跑在 JDK 25；构建 toolchain 也是 25 |
| 实际 GL 4.6.0 NVIDIA 582.78，GLSL 4600，LWJGL 3.4.3+4，GTX 1060 6GB | 同日志 `:9752`、`:9722`、`latest.log:2`、`:9751` | GL 4.6 特性可用；NV_mesh_shader 不可用 |
| 版本 JSON 的 `javaVersion.majorVersion=17` 只是最低要求，不是上限 | `GTNH 2.9.3.json:113-115` | JDK 21-25 都能启动；lwjgl3ify 3.1.0 无上限检查 |
| Voxy dev 分支 1db539c：`#version 460 core`、32³ section、MAX_LOD_LAYER=4、`glMultiDrawElementsIndirectCountARB` | `.research/voxy/src/main/java/me/cortex/voxy/client/core/gl/shader/ShaderLoader.java:18`、`WorldSection.java:15`、`WorldEngine.java:15`、`MDICSectionRenderer.java:208` | 探针要覆盖 GL 4.6 compute/SSBO/indirect |
| Voxy 许可证 All rights reserved | `.research/voxy/LICENSE.md:2` | 不复制 Voxy 源码；只做独立实现 |
| 本机有 MSVC 14.52.37025（`D:\Program Files (x86)\18\VC\Tools\MSVC\14.52.37025\bin\Hostx64\x64\cl.exe`）和 CMake 4.5.0 | `cl.exe` 启动输出 Microsoft C/C++ 19.52.37029；`cmake --version` | C++17 原生库可本地编译 |
| GTNH ExampleMod1.7.10 模板是 MIT，Gradle wrapper 9.7.1，Java 25 daemon | `.research/ExampleMod1.7.10/LICENSE`、`gradle/wrapper/gradle-wrapper.properties`、`gradle/gradle-daemon-jvm.properties` | 用它做 Forge 1.7.10 骨架 |
| 实例目录有 3 份 `hs_err_pid*.log` 原生内存 OOM | `hs_err_pid37572.log` 等 | 之后任何内存相关测试都要设上限 |

## 6. 方案

1. **项目骨架**：复制 `ExampleMod1.7.10` 模板（MIT）为 `VoxelHorizon`，改 `modName=VoxelHorizon`、`modId=voxelhorizon`、`modGroup=com.sanjiu.voxelhorizon`；Java 主类 `VoxelHorizon`。
2. **GL 4.6 探针**：`tools/gl_probe/GlProbe.java`，用 GTNH 实例的 LWJGL 3.4.3 + GLFW 3.4.3 jar 创建 4.6 core 隐藏窗口；打印 `GL_VERSION`/`GL_RENDERER`/`GLSL`；用 `GL.getCapabilities()` 检查扩展；编译 `#version 460 core` compute shader + SSBO，dispatch 后 `glGetBufferSubData` 校验。输出 `build/evidence/p0/gl_probe.txt`。
3. **C++ native**：`native/include/voxelhorizon_native.h` 只导出 `extern "C"` 的 `voxelhorizon_mesh_section(...)`；`native/src/mesher.cpp` 做 32³ 体素的面剔除 → 64-bit quad；`native/tests/mesher_bench.cpp` 读 `bench_data.bin`，计时并输出 count/checksum/ms。CMake `LANGUAGES CXX`，C++17，`-O3`/`/O2`，MSVC `/MT`。
4. **Java 参考**：`bench/java/JavaMesherBench.java`，同算法、同输入、同 64-bit quad 编码、同 FNV-1a checksum；`tools/run_p0_tests.ps1` 调 Java 生成 `bench_data.bin` 并对比。
5. **验证顺序**：编译 → GL 探针 → Java 基准 → C++ 基准 → checksum 对比 → 反向验证（把 `mesher.cpp` 的 `if (neighbor != 0) continue` 改坏，必须 FAIL）→ 填 §8 → 提交 → `gh repo create sanjiu2024/VoxelHorizon --public`。

**计划已审：已审（subagent 043df27e），7 条意见已逐条核实；采纳先探针后 mesher、checksum 用整数同算法、反向验证用 build 副本，无阻塞。**

## 7. 天花板（做完之后仍不支持的）

- P0 只是能力探针和合成分段微基准：不包含游戏内 Forge 加载、Celeritas 集成、真实世界数据。
- 微基准是单线程纯 CPU 面剔除（不含 greedy merge、光照、biome、透明 pass）；不代表最终 mesher 性能。
- 未验证 JDK 21 实机启动（JDK 25 已实测）；JDK 21 只按 lwjgl3ify 3.1.0 的版本要求推断。
- 未验证其他 GPU/平台；只针对 GTX 1060 6GB / Windows x64。

## 8. 验收记录

- [x] GL 4.6 探针 → `pwsh -NoProfile -ExecutionPolicy Bypass -File tools/run_p0_tests.ps1` → `GL_VERSION=4.6.0 NVIDIA 582.78` / `GLSL=4.60 NVIDIA` / `REQUIRED_EXTS_OK=true` / `COMPUTE_DISPATCH_VERIFIED=true` / `GL_PROBE_OK=true`，exit 0；证据 `build/evidence/p0/gl_probe.txt`。
- [x] C++17 mesher 微基准 → 同上 → `JAVA count=26172 checksum=0x145ff42c8ca69fd8 total_ms=37.368 us_per_iter=747.350`、`CPP count=26172 checksum=0x145ff42c8ca69fd8 total_ms=18.233 us_per_iter=364.658`、`speedup=2.05x`（实跑一次，耗时有抖动），exit 0。
- [x] CMake → `cmake -S native -B build\native -G "Visual Studio 18 2026" -A x64` → `Configuring done`；`cmake --build build\native --config Release` → 生成 `voxelhorizon_native.dll` + `voxelhorizon_mesher_bench.exe`，exit 0。
- [x] 本文件在仓库中。
- [x] GitHub 公开仓库 → https://github.com/sanjiu2024/VoxelHorizon （visibility PUBLIC，main 分支 8ce450e + e66ed1d）。
- [x] 反向验证 → `pwsh -NoProfile -File tools/run_reverse_check.ps1` → `REVERSE_CHECK=PASS (broken count=106692 != baseline=26172)`，exit 0。
- [x] Gradle 构建 → `gradlew.bat build --no-daemon` → `BUILD SUCCESSFUL in 25s`，产物 `build/libs/voxelhorizon-0.1.0.jar`。
