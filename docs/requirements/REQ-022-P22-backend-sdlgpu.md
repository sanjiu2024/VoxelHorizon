# REQ-022 · VoxelHorizon P22：Angelica SDL GPU 后端 + 256/1024 区块合并渲染

- **状态**：已完成
- **对应版本**：0.21.0 → 0.22.0
- **提出**：用户，2026-12-23，“真正渲染256个区块，高帧率，适配 Angelica SDL GPU 后端，直到上千个区块不卡顿”

---

## 1. 要做什么

1. 渲染层改走 Angelica `RenderBackend`，兼容 SDL GPU（Vulkan）后端；
2. 所有 LOD section 合并到一个 VBO、一次 `drawArrays(GL_TRIANGLES)`；
3. 256 区块模式（4×4 个 64³ LOD1）与 1024 区块模式（8×8 个 64³ LOD1）；
4. 实测 SDL GPU 后端的 FPS 与单帧 draw 耗时。

## 2. 为什么

P21 的 256 区块模式仍是每 section 一个 VBO/一次 draw，且直接调用 GL11，无法走 SDL GPU 后端。P22 用 Angelica 后端 API + 合并 VBO 解决兼容与 draw call 数量。

## 3. 不做什么

- 不做 4096 区块半径；不做 LOD2/3 的千区块模式。
- 不做异步采样；1024 区块仍需 64 tick 构建。
- 不做视锥剔除；当前合并 VBO 全量绘制。

## 4. 验收标准

- [x] 日志 `backend=SDL GPU (vulkan) sdlGpu=true minGlsl=460`，shader ready。
- [x] 256 区块：`lod256 probe: PASS grid=4x4 chunks=256 ...`，SDL GPU 下 FPS ≥ 100。
- [x] 1024 区块：`lod1024 probe: PASS grid=8x8 chunks=1024 ...`，SDL GPU 下 FPS ≥ 100。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.22.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p22-devclient-sdlgpu-256lod.png`、`docs/evidence/p22-devclient-sdlgpu-1024lod.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| SDL GPU 需要 `lwjgl-shaderc` 与 `lwjgl-spvc` | 启动日志 | dev runtime 已加 3.4.2 |
| SDL GPU 最低 GLSL 460 | 后端日志 | shader 用 `#version 460 core` |
| 1024 区块 = 8×8 LOD1 | chunk=16、LOD1=64 | 512 次 32³ 采样 |
| 单 VBO 合并 | 本实现 | 一次 draw；更新时重建 |

## 6. 方案

1. `ClientLodBackendRenderer`：通过 `BackendManager.RENDER_BACKEND` 创建 shader/VAO/VBO，矩阵用 `GLSMMatrices` + JOML；
2. 把每个 section 的 quad 展开为 6 个三角形顶点，合并进一个 direct FloatBuffer；
3. `voxelhorizon-256lod` / `voxelhorizon-1024lod` 复用 `Lod1Sampler` 分帧任务；
4. `runClient25 -PforceSdlGpu=true` 注入 `-Dangelica.sdlgpu.enable=true`；
5. 版本 0.22.0，测试，SDL GPU 实机。

**跳过独立调研/审计划：后端 API 已由 Angelica 2.2.53 jar 的 javap 核实；实机验证。**

## 7. 天花板

- 1024 区块是 8×8 LOD1（每 LOD1=64³）；不是 4096 格半径。
- 无 frustum culling、无异步采样；1024 区块启动采样约 2.2 秒（64 tick）。
- 单 VBO 全量绘制；真正大范围仍需 LOD2-4/流式/剔除。

## 8. 验收记录

- [x] SDL GPU 后端：`backend=SDL GPU (vulkan) sdlGpu=true minGlsl=460`；`shader ready program=28 uMVP=0 uTex=1`。
- [x] 256 区块 SDL：`lod256 probe: PASS grid=4x4 chunks=256 baseY=64 sampled=16 nonEmpty=16 quads=37196 sampleMs=776.0422 jobTicks=16`；`uploading 16 sections (37196 quads, 223176 vertices, 74392 triangles)`；FPS 113–122，drawMs 0.037–0.074。
- [x] 1024 区块 SDL：`lod1024 probe: PASS grid=8x8 chunks=1024 baseY=64 sampled=64 nonEmpty=30 quads=60504 sampleMs=2184.5415 jobTicks=64`；`uploading 30 sections (60504 quads, 363024 vertices, 121008 triangles)`；FPS 115–120，drawMs 0.028–0.079。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.22.0.jar`。
- [x] 截图 `docs/evidence/p22-devclient-sdlgpu-256lod.png`、`docs/evidence/p22-devclient-sdlgpu-1024lod.png`。
- [x] 版本 0.22.0 = CHANGELOG 第一标题；文档更新。
