# REQ-023 · VoxelHorizon P23：D3D12 默认 + 自动 1024 区块 4 层 LOD

- **状态**：已完成
- **对应版本**：0.22.0 → 0.23.0
- **提出**：用户，2026-12-23，“用 DX 渲染，自动渲染上千个区块，别骗自己”

## 1. 要做什么

1. `runClient25` 默认强制 SDL GPU D3D12；`-PforceDx=false` 回退 OpenGL；
2. 默认自动走 1024 区块模式（8×8×4 个 64³ LOD1，覆盖 0–256 高度）；
3. 修正可见性/接缝：
   - LOD 使用 2048 远平面，否则原版 `renderDistanceChunks*32` 会裁掉远处 LOD；
   - Mipper 多数投票包含空气，避免 LOD1 地形膨胀；
   - LOD 网格跳过 section 边界外表面，避免相邻 section 重叠巨墙；
   - LOD1 跳过原版渲染距离内的近景；
   - LOD 跳过水/流动水（8/9），避免蓝色大平板；
   - LOD1 用逐 section VBO，避开 D3D12 4MB 单缓冲分配失败。

## 2. 为什么

P22 的 1024 区块 LOD1 只有一层 y=64..128，且 LOD 被原版 far plane 裁掉；`Mipper` 忽略空气导致地形膨胀；相邻 section 边界重复面形成巨墙；合并 VBO 在 D3D12 上分配 4MB 失败。P23 修这些根因。

## 3. 不做什么

- 不做完整 Voxy 级 GPU 流式/多级 LOD 调度；当前是 1024 区块 LOD1 4 层。
- 不做 4096 区块默认；`voxelhorizon-4096lod` 仍为可选重负载模式。
- 不做异步采样；1024 区块 4 层采样约 8.7 秒（256 tick）。

## 4. 验收标准

- [x] `backend=SDL GPU (direct3d12) sdlGpu=true minGlsl=460`。
- [x] 无测试标记时自动 `lod1024 probe: PASS grid=8x8x4 chunks=1024 ...`。
- [x] 4 层 LOD1 覆盖 y=0..256；`uploading` 为逐 section batches。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.23.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p23-devclient-d3d12-auto1024.png`。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 原版 far = renderDistanceChunks×32 | 1.7.10 EntityRenderer | 不扩展远平面远处 LOD 全被裁 |
| Mipper 需空气多数 | 本次修复 | 否则 LOD1 膨胀 |
| section 边界重复面 | 本次修复 | 否则相邻 LOD1 出现巨墙 |
| D3D12 单 4MB buffer 分配失败 | 本次实测 | 改逐 section VBO |
| 1024 区块 4 层 256 次 LOD1 采样 | 本次实测 | 8.7 秒、256 tick |

## 6. 方案

1. `LodMeshBuilder` 增加 `cullSectionBoundary`，网格构建跳过边界外表面；`Lod1Sampler` 透传。
2. `Mipper.modeState` 不再忽略空气。
3. `ClientWorldProbe` 默认 `lod1024Mode`；`Lod256Job` 增加 y 层循环（4 层）。
4. `ClientLodBackendRenderer` 用自定义 2048 远平面投影、逐 section VBO、LOD1 跳过原版视距内近景、跳过水。
5. `build.gradle.kts` 默认 `-Dangelica.sdlgpu.enable=true -Dangelica.sdlgpu.driver=direct3d12`。
6. 版本 0.23.0，测试，D3D12 实机。

**跳过独立调研/审计划：根因均由实机日志/截图定位；直接修复并复测。**

## 7. 天花板

- 1024 区块 = 32×32 chunks（8×8 LOD1×4 层），不是 4096 格半径。
- 1024 区块 4 层采样 8.7 秒；仍同步主线程。
- LOD 是粗网格，不是 Voxy 的完整流式/多级层级。
- 近景原版地形保留，LOD 只补远处。

## 8. 验收记录

- [x] D3D12 自动 1024：`backend=SDL GPU (direct3d12) sdlGpu=true minGlsl=460`；`lod1024 probe: PASS grid=8x8x4 chunks=1024 sampled=256 nonEmpty=74 quads=107721 sampleMs=8708.0412 jobTicks=256`。
- [x] `uploading 74 sections (30486 quads, 182916 vertices, 28 batches)`；FPS 120，drawMs 0.05。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.23.0.jar`。
- [x] 截图 `docs/evidence/p23-devclient-d3d12-auto1024.png`。
- [x] 版本 0.23.0 = CHANGELOG 第一标题；文档更新。
