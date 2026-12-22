# REQ-019 · VoxelHorizon P19：LOD2-4 递归构建器与 LOD2 实机测试

- **状态**：已完成
- **对应版本**：0.18.0 → 0.19.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

实现递归 LOD 构建器并实测 LOD2：

- `LodLevelSampler.sample(world, level, baseX, baseY, baseZ)`：level N 覆盖 32×2^N 格，返回 scale=2^N 的 `LodSection`；
- `sampleCoarse` 递归 8 个子节点 → `Mipper.downsample`；
- 测试钩子 `voxelhorizon-lod2`：额外构建 1 个 128³ LOD2（scale=4）并加入渲染列表。

## 2. 为什么

P17/P18 只有 LOD1。P19 把层级链扩展到 LOD2-4（代码），并用真实世界验证 LOD2 构建与渲染，为远距离流式加载提供基础。

## 3. 不做什么

- 不实现 256 区块半径流式加载；LOD3/4 只提供代码路径，不在本机实跑（需 512/4096 次 32³ 采样）。
- 不做异步 LOD 构建；LOD2 测试同步 64 次 32³ 采样。
- 不做 LOD2-4 的默认渲染选择。

## 4. 验收标准

- [x] `LodLevelSampler.sample(level=2)` 返回 scale=4，日志 `lod2 probe: PASS base=..., quads=..., scale=4`。
- [x] `uploading` 数量包含 LOD2。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.19.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p19-devclient-lod2.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| `Mipper.downsample` 8→1 | P1/P17 | 递归层级可行 |
| LOD2 需 64 次 32³ 采样 | 8^2 | 主线程开销明显 |
| LOD3/4 需 512/4096 次 | 8^3/8^4 | 本机不实跑，只保留代码路径 |

## 6. 方案

1. `LodLevelSampler`：level0 = 32³；levelN = 8 个 levelN-1 子节点 → `Mipper.downsample`；scale=1<<level。
2. `ClientWorldProbe` 检测 `voxelhorizon-lod2`，commit 时构建一个 LOD2 并加入 `renderSections`。
3. 版本 0.19.0，测试，dev client 验证。

**跳过独立调研/审计划：递归只是把 P17 的 8 子节点逻辑泛化；LOD2 测试验证真实世界。**

## 7. 天花板

- LOD2 只测试一个 section；LOD3/4 未实跑。
- 未做 256 区块半径流式加载；未做 LOD 层级按距离选择。
- LOD2 同步构建，主线程可能卡顿。

## 8. 验收记录

- [x] `LodLevelSampler.sample(level=2)` 返回 scale=4；`lod2 probe: PASS base=0,0,128 quads=5540 scale=4`。
- [x] `uploading 20 sections (50216 quads, 200864 vertices)`，包含 LOD0 与 LOD2。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.19.0.jar`。
- [x] 截图 `docs/evidence/p19-devclient-lod2.png`。
- [x] 版本 0.19.0 = CHANGELOG 第一标题；文档更新。
