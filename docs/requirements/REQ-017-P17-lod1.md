# REQ-017 · VoxelHorizon P17：LOD1 64³ 粗网格

- **状态**：已完成
- **对应版本**：0.16.0 → 0.17.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

实现 LOD1（64³→32³ 粗网格，scale=2）：

- `Lod1Sampler.sample(World, baseX, baseY, baseZ)`：采样 2×2×2 个 32³ section → `Mipper.downsample` → `LodMeshBuilder`；
- `LodSection` 增加 `scale`（LOD0=1，LOD1=2）；
- `LodMeshBuffer.pack(..., scale, lookup)` 把局部坐标乘 scale；
- 测试钩子 `voxelhorizon-lod1`：采样完成后额外构建一个 LOD1 section 并加入渲染列表。

## 2. 为什么

P16 仍全是 32³ LOD0。P17 建立 64³ LOD1 的构建与渲染路径，为后续远距离降级/256 区块半径流式加载提供基础。

## 3. 不做什么

- 不实现 LOD2/3/4；不做 256 区块半径流式加载。
- 不改变 LOD0 采样；LOD1 测试钩子只加一个 section。
- 不做异步/VBO 双缓冲。

## 4. 验收标准

- [x] `Lod1Sampler.buildFromSources` 返回 scale=2 的 `LodSection`，单测通过。
- [x] `LodMeshBuffer.pack(..., scale=2)` 局部坐标乘 2，单测通过。
- [x] dev client 日志 `lod1 probe: PASS base=..., quads=..., scale=2`；`uploading` 数量含 LOD1。
- [x] `./gradlew test` 通过（34 + 2 = 36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.17.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p17-devclient-lod1.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| `Mipper.downsample` 8×32³→32³ | P1 测试 | LOD1 64³ 需要 8 个真实 32³ 采样 |
| LOD1 输出 scale=2 | 本设计 | `LodMeshBuffer` 需支持 scale |
| LOD1 测试钩子同步构建 | 本设计 | 仅测试；主线程会增加 8 次采样 |

## 6. 方案

1. `LodSection` 加 scale 字段/重载构造。
2. `Lod1Sampler`：8 个 `WorldLodSampler.sample` → `Mipper.downsample` → `LodMeshBuilder.build` → scale=2。
3. `LodMeshBuffer` 的坐标计算改为 `base + local * scale`。
4. `ClientWorldProbe` 检测 `voxelhorizon-lod1`，commit 时构建一个 LOD1 并加入 `renderSections`。
5. 版本 0.17.0，单测，dev client 验证。

**跳过独立调研/审计划：Mipper 与 32³ 采样均为已有组件；本步只加 scale 与 LOD1 组合。**

## 7. 天花板

- 只构建一个 LOD1 测试 section，不是完整 LOD 层级选择。
- 未做远距离 LOD1 替代 LOD0；未做 256 区块半径流式加载。
- LOD1 采样在主线程；未做异步。

## 8. 验收记录

- [x] `Lod1Sampler.buildFromSources` 返回 scale=2，`Lod1SamplerTest` 通过。
- [x] `LodMeshBuffer.pack(..., scale=2)` 坐标乘 2，单测通过。
- [x] `lod1 probe: PASS base=0,64,128 quads=2644 scale=2`；`uploading 20 sections (47326 quads, 189304 vertices)`。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.17.0.jar`。
- [x] 截图 `docs/evidence/p17-devclient-lod1.png`。
- [x] 版本 0.17.0 = CHANGELOG 第一标题；文档更新。
